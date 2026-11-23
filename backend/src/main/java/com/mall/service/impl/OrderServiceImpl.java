package com.mall.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.common.BusinessException;
import com.mall.common.PageResult;
import com.mall.common.ResultCode;
import com.mall.constants.OrderStatus;
import com.mall.constants.PaymentStatus;
import com.mall.constants.ProductStatus;
import com.mall.constants.StoreStatus;
import com.mall.dto.order.CreateOrderRequest;
import com.mall.entity.CartItem;
import com.mall.entity.Order;
import com.mall.entity.OrderItem;
import com.mall.entity.Payment;
import com.mall.entity.Product;
import com.mall.entity.ProductSku;
import com.mall.entity.Store;
import com.mall.entity.User;
import com.mall.event.OrderPaidEvent;
import com.mall.mapper.CartItemMapper;
import com.mall.mapper.OrderItemMapper;
import com.mall.mapper.OrderMapper;
import com.mall.mapper.PaymentMapper;
import com.mall.mapper.ProductMapper;
import com.mall.mapper.ProductSkuMapper;
import com.mall.mapper.StoreMapper;
import com.mall.mapper.UserMapper;
import com.mall.service.OrderService;
import com.mall.service.support.OrderNoGenerator;
import com.mall.service.support.OrderStatusMachine;
import com.mall.vo.OrderItemVO;
import com.mall.vo.OrderVO;
import com.mall.vo.PayResultVO;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final PaymentMapper paymentMapper;
    private final CartItemMapper cartItemMapper;
    private final ProductMapper productMapper;
    private final ProductSkuMapper skuMapper;
    private final StoreMapper storeMapper;
    private final UserMapper userMapper;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    @Transactional
    public List<OrderVO> create(Long userId, CreateOrderRequest request) {
        List<CartItem> cartItems = loadCartItems(userId, request.cartItemIds());
        if (cartItems.isEmpty()) {
            throw new BusinessException(ResultCode.CART_EMPTY);
        }

        Map<Long, Store> stores = batchMap(storeMapper.selectBatchIds(
                cartItems.stream().map(CartItem::getStoreId).distinct().toList()), Store::getId);
        Map<Long, Product> products = batchMap(productMapper.selectBatchIds(
                cartItems.stream().map(CartItem::getProductId).distinct().toList()), Product::getId);
        Map<Long, ProductSku> skus = batchMap(skuMapper.selectBatchIds(
                cartItems.stream().map(CartItem::getSkuId).distinct().toList()), ProductSku::getId);

        // 按商家分组 —— 多商家拆单的核心
        Map<Long, List<CartItem>> byStore = cartItems.stream()
                .collect(Collectors.groupingBy(CartItem::getStoreId, LinkedHashMap::new, Collectors.toList()));

        List<OrderVO> result = new ArrayList<>();
        for (Map.Entry<Long, List<CartItem>> entry : byStore.entrySet()) {
            Long storeId = entry.getKey();
            Store store = stores.get(storeId);
            if (store == null || !StoreStatus.ACTIVE.equals(store.getStatus())) {
                throw new BusinessException(ResultCode.STORE_NOT_APPROVED);
            }
            result.add(createOneOrder(userId, store, entry.getValue(), products, skus, request));
        }

        cartItemMapper.physicalDeleteBatch(cartItems.stream().map(CartItem::getId).toList());
        return result;
    }

    private OrderVO createOneOrder(Long userId, Store store, List<CartItem> items,
                                   Map<Long, Product> products, Map<Long, ProductSku> skus,
                                   CreateOrderRequest request) {
        List<OrderItem> orderItems = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;

        for (CartItem cartItem : items) {
            Product product = products.get(cartItem.getProductId());
            ProductSku sku = skus.get(cartItem.getSkuId());
            if (product == null || sku == null
                    || !ProductStatus.ON_SALE.equals(product.getStatus())
                    || !Objects.equals(sku.getProductId(), product.getId())) {
                throw new BusinessException(ResultCode.PRODUCT_NOT_ON_SALE);
            }
            // 原子扣减库存：stock >= quantity 才更新，避免超卖
            int updated = skuMapper.update(null, new LambdaUpdateWrapper<ProductSku>()
                    .setSql("stock = stock - " + cartItem.getQuantity())
                    .eq(ProductSku::getId, sku.getId())
                    .ge(ProductSku::getStock, cartItem.getQuantity()));
            if (updated == 0) {
                throw new BusinessException(ResultCode.STOCK_NOT_ENOUGH, product.getName() + " 库存不足");
            }

            BigDecimal subtotal = sku.getPrice().multiply(BigDecimal.valueOf(cartItem.getQuantity()));
            total = total.add(subtotal);

            OrderItem orderItem = new OrderItem();
            orderItem.setProductId(product.getId());
            orderItem.setSkuId(sku.getId());
            orderItem.setStoreId(store.getId());
            orderItem.setProductName(product.getName());
            orderItem.setProductImage(sku.getImage() != null ? sku.getImage() : product.getMainImage());
            orderItem.setSpecs(sku.getSpecs());
            orderItem.setPrice(sku.getPrice());
            orderItem.setQuantity(cartItem.getQuantity());
            orderItem.setSubtotal(subtotal);
            orderItems.add(orderItem);
        }

        Order order = new Order();
        order.setOrderNo(OrderNoGenerator.next());
        order.setUserId(userId);
        order.setStoreId(store.getId());
        order.setTotalAmount(total);
        order.setStatus(OrderStatus.PENDING_PAYMENT);
        order.setReceiverName(request.receiverName());
        order.setReceiverPhone(request.receiverPhone());
        order.setReceiverAddress(request.receiverAddress());
        order.setRemark(request.remark());
        orderMapper.insert(order);

        for (OrderItem orderItem : orderItems) {
            orderItem.setOrderId(order.getId());
            orderItemMapper.insert(orderItem);
        }

        OrderVO vo = OrderVO.from(order);
        vo.setStoreName(store.getName());
        applyItems(vo, orderItems);
        return vo;
    }

    @Override
    @Transactional
    public PayResultVO pay(Long userId, Long orderId, boolean mockSuccess) {
        Order order = requireOwnedOrder(userId, orderId);
        OrderStatusMachine.ensure(order.getStatus(), OrderStatus.PENDING_SHIPMENT);

        if (!mockSuccess) {
            // 模拟失败：仅记录失败流水，订单保持待支付，可再次发起支付
            paymentMapper.insert(buildPayment(order, PaymentStatus.FAILED, null));
            return new PayResultVO(false, "模拟支付失败，订单仍为待支付", buildDetail(order));
        }

        // 成功：先条件更新订单状态（乐观锁），只有抢到「待支付 → 待发货」的请求才落成功流水，
        // 并发下其余请求 updated == 0，避免重复支付流水
        LocalDateTime payTime = LocalDateTime.now();
        int updated = orderMapper.update(null, new LambdaUpdateWrapper<Order>()
                .set(Order::getStatus, OrderStatus.PENDING_SHIPMENT)
                .set(Order::getPayTime, payTime)
                .eq(Order::getId, order.getId())
                .eq(Order::getUserId, userId)
                .eq(Order::getStatus, OrderStatus.PENDING_PAYMENT));
        if (updated == 0) {
            throw new BusinessException(ResultCode.ORDER_STATUS_ILLEGAL);
        }
        order.setStatus(OrderStatus.PENDING_SHIPMENT);
        order.setPayTime(payTime);

        paymentMapper.insert(buildPayment(order, PaymentStatus.SUCCESS, payTime));

        // 发布支付成功事件：事务提交后由异步监听器累计销量，不阻塞支付主链路
        eventPublisher.publishEvent(new OrderPaidEvent(order.getId()));

        return new PayResultVO(true, "支付成功", buildDetail(order));
    }

    @Override
    @Transactional
    public void cancel(Long userId, Long orderId) {
        Order order = requireOwnedOrder(userId, orderId);
        OrderStatusMachine.ensure(order.getStatus(), OrderStatus.CANCELLED);

        // 先条件更新状态（乐观锁），抢到「待支付 → 已取消」的请求才回滚库存，
        // 避免与支付并发时重复回滚 / 取消已支付订单
        int updated = orderMapper.update(null, new LambdaUpdateWrapper<Order>()
                .set(Order::getStatus, OrderStatus.CANCELLED)
                .set(Order::getCancelTime, LocalDateTime.now())
                .eq(Order::getId, order.getId())
                .eq(Order::getUserId, userId)
                .eq(Order::getStatus, OrderStatus.PENDING_PAYMENT));
        if (updated == 0) {
            throw new BusinessException(ResultCode.ORDER_STATUS_ILLEGAL);
        }

        for (OrderItem item : listOrderItems(orderId)) {
            skuMapper.update(null, new LambdaUpdateWrapper<ProductSku>()
                    .setSql("stock = stock + " + item.getQuantity())
                    .eq(ProductSku::getId, item.getSkuId()));
        }
    }

    @Override
    public void confirm(Long userId, Long orderId) {
        Order order = requireOwnedOrder(userId, orderId);
        OrderStatusMachine.ensure(order.getStatus(), OrderStatus.COMPLETED);

        int updated = orderMapper.update(null, new LambdaUpdateWrapper<Order>()
                .set(Order::getStatus, OrderStatus.COMPLETED)
                .set(Order::getReceiveTime, LocalDateTime.now())
                .eq(Order::getId, orderId)
                .eq(Order::getUserId, userId)
                .eq(Order::getStatus, OrderStatus.PENDING_RECEIPT));
        if (updated == 0) {
            throw new BusinessException(ResultCode.ORDER_STATUS_ILLEGAL);
        }
    }

    @Override
    public PageResult<OrderVO> buyerList(Long userId, String status, long current, long size) {
        Page<Order> page = orderMapper.selectPage(new Page<>(current, size),
                new LambdaQueryWrapper<Order>()
                        .eq(Order::getUserId, userId)
                        .eq(StringUtils.hasText(status), Order::getStatus, status)
                        .orderByDesc(Order::getId));
        return toPageResult(page, true, false);
    }

    @Override
    public OrderVO buyerDetail(Long userId, Long orderId) {
        Order order = requireOwnedOrder(userId, orderId);
        return buildDetail(order);
    }

    @Override
    public PageResult<OrderVO> merchantList(Long storeId, String status, long current, long size) {
        Page<Order> page = orderMapper.selectPage(new Page<>(current, size),
                new LambdaQueryWrapper<Order>()
                        .eq(Order::getStoreId, storeId)
                        .eq(StringUtils.hasText(status), Order::getStatus, status)
                        .orderByDesc(Order::getId));
        return toPageResult(page, false, true);
    }

    @Override
    public void ship(Long storeId, Long orderId) {
        Order order = orderMapper.selectById(orderId);
        if (order == null || !Objects.equals(order.getStoreId(), storeId)) {
            throw new BusinessException(ResultCode.ORDER_NOT_FOUND);
        }
        OrderStatusMachine.ensure(order.getStatus(), OrderStatus.PENDING_RECEIPT);

        int updated = orderMapper.update(null, new LambdaUpdateWrapper<Order>()
                .set(Order::getStatus, OrderStatus.PENDING_RECEIPT)
                .set(Order::getShipTime, LocalDateTime.now())
                .eq(Order::getId, orderId)
                .eq(Order::getStoreId, storeId)
                .eq(Order::getStatus, OrderStatus.PENDING_SHIPMENT));
        if (updated == 0) {
            throw new BusinessException(ResultCode.ORDER_STATUS_ILLEGAL);
        }
    }

    @Override
    public PageResult<OrderVO> adminList(String status, long current, long size) {
        Page<Order> page = orderMapper.selectPage(new Page<>(current, size),
                new LambdaQueryWrapper<Order>()
                        .eq(StringUtils.hasText(status), Order::getStatus, status)
                        .orderByDesc(Order::getId));
        return toPageResult(page, true, true);
    }

    private List<CartItem> loadCartItems(Long userId, List<Long> cartItemIds) {
        LambdaQueryWrapper<CartItem> wrapper = new LambdaQueryWrapper<CartItem>()
                .eq(CartItem::getUserId, userId);
        if (cartItemIds != null && !cartItemIds.isEmpty()) {
            wrapper.in(CartItem::getId, cartItemIds);
        } else {
            wrapper.eq(CartItem::getChecked, 1);
        }
        List<CartItem> items = cartItemMapper.selectList(wrapper);
        if (cartItemIds != null && !cartItemIds.isEmpty() && items.size() != cartItemIds.size()) {
            throw new BusinessException(ResultCode.CART_ITEM_NOT_FOUND);
        }
        return items;
    }

    private Order requireOwnedOrder(Long userId, Long orderId) {
        Order order = orderMapper.selectById(orderId);
        if (order == null || !Objects.equals(order.getUserId(), userId)) {
            throw new BusinessException(ResultCode.ORDER_NOT_FOUND);
        }
        return order;
    }

    private Payment buildPayment(Order order, String status, LocalDateTime payTime) {
        Payment payment = new Payment();
        payment.setOrderId(order.getId());
        payment.setOrderNo(order.getOrderNo());
        payment.setUserId(order.getUserId());
        payment.setAmount(order.getTotalAmount());
        payment.setChannel("MOCK");
        payment.setStatus(status);
        payment.setPayTime(payTime);
        return payment;
    }

    private List<OrderItem> listOrderItems(Long orderId) {
        return orderItemMapper.selectList(new LambdaQueryWrapper<OrderItem>()
                .eq(OrderItem::getOrderId, orderId)
                .orderByAsc(OrderItem::getId));
    }

    private OrderVO buildDetail(Order order) {
        OrderVO vo = OrderVO.from(order);
        Store store = storeMapper.selectById(order.getStoreId());
        vo.setStoreName(store == null ? null : store.getName());
        applyItems(vo, listOrderItems(order.getId()));
        return vo;
    }

    private void applyItems(OrderVO vo, List<OrderItem> items) {
        vo.setItems(items.stream().map(OrderItemVO::from).toList());
        vo.setItemCount(items.stream().mapToInt(item -> item.getQuantity() == null ? 0 : item.getQuantity()).sum());
    }

    private PageResult<OrderVO> toPageResult(Page<Order> page, boolean withStoreName, boolean withBuyer) {
        List<OrderVO> records = page.getRecords().stream().map(OrderVO::from).toList();
        enrich(records, withStoreName, withBuyer);
        return new PageResult<>(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    private void enrich(List<OrderVO> records, boolean withStoreName, boolean withBuyer) {
        if (records.isEmpty()) {
            return;
        }
        List<Long> orderIds = records.stream().map(OrderVO::getId).toList();
        Map<Long, List<OrderItem>> itemMap = orderItemMapper.selectList(
                        new LambdaQueryWrapper<OrderItem>().in(OrderItem::getOrderId, orderIds))
                .stream().collect(Collectors.groupingBy(OrderItem::getOrderId));
        for (OrderVO vo : records) {
            applyItems(vo, itemMap.getOrDefault(vo.getId(), List.of()));
        }

        if (withStoreName) {
            List<Long> storeIds = records.stream().map(OrderVO::getStoreId).distinct().toList();
            Map<Long, Store> stores = batchMap(storeMapper.selectBatchIds(storeIds), Store::getId);
            records.forEach(vo -> {
                Store store = stores.get(vo.getStoreId());
                vo.setStoreName(store == null ? null : store.getName());
            });
        }
        if (withBuyer) {
            List<Long> userIds = records.stream().map(OrderVO::getUserId).distinct().toList();
            Map<Long, User> users = batchMap(userMapper.selectBatchIds(userIds), User::getId);
            records.forEach(vo -> {
                User user = users.get(vo.getUserId());
                vo.setBuyerUsername(user == null ? null : user.getUsername());
            });
        }
    }

    private static <T> Map<Long, T> batchMap(List<T> list, Function<T, Long> idGetter) {
        return list.stream().collect(Collectors.toMap(idGetter, Function.identity()));
    }
}
