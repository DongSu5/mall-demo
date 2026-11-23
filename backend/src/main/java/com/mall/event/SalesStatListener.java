package com.mall.event;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.mall.entity.OrderItem;
import com.mall.entity.Product;
import com.mall.mapper.OrderItemMapper;
import com.mall.mapper.ProductMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.List;

/**
 * 支付成功后的旁路任务监听器。
 *
 * <p>通过 {@link TransactionalEventListener#phase()} = AFTER_COMMIT 保证事件只在
 * 支付主事务提交后才触发，避免「事务未提交就异步处理」或「主事务回滚却已累加销量」。
 * {@link Async} 让累计销量脱离支付请求线程执行，不拖慢支付响应。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SalesStatListener {

    private final OrderItemMapper orderItemMapper;
    private final ProductMapper productMapper;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onOrderPaid(OrderPaidEvent event) {
        List<OrderItem> items = orderItemMapper.selectList(new LambdaQueryWrapper<OrderItem>()
                .eq(OrderItem::getOrderId, event.orderId()));
        for (OrderItem item : items) {
            productMapper.update(null, new LambdaUpdateWrapper<Product>()
                    .setSql("sales = sales + " + item.getQuantity())
                    .eq(Product::getId, item.getProductId()));
        }
        log.info("订单 {} 支付成功，已异步累计销量（{} 条明细）", event.orderId(), items.size());
    }
}
