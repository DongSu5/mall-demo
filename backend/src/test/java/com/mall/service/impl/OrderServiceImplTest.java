package com.mall.service.impl;

import com.mall.common.BusinessException;
import com.mall.common.ResultCode;
import com.mall.constants.OrderStatus;
import com.mall.constants.PaymentStatus;
import com.mall.entity.Order;
import com.mall.entity.Payment;
import com.mall.event.OrderPaidEvent;
import com.mall.mapper.CartItemMapper;
import com.mall.mapper.OrderItemMapper;
import com.mall.mapper.OrderMapper;
import com.mall.mapper.PaymentMapper;
import com.mall.mapper.ProductMapper;
import com.mall.mapper.ProductSkuMapper;
import com.mall.mapper.StoreMapper;
import com.mall.mapper.UserMapper;
import com.mall.vo.PayResultVO;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.MybatisMapperBuilderAssistant;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 订单状态流转的条件更新（乐观锁）单测：验证并发下抢不到状态转移的请求
 * 会被拒绝，且不会产生重复支付流水 / 重复回滚库存。
 */
@ExtendWith(MockitoExtension.class)
class OrderServiceImplTest {

    @Mock
    private OrderMapper orderMapper;
    @Mock
    private OrderItemMapper orderItemMapper;
    @Mock
    private PaymentMapper paymentMapper;
    @Mock
    private CartItemMapper cartItemMapper;
    @Mock
    private ProductMapper productMapper;
    @Mock
    private ProductSkuMapper skuMapper;
    @Mock
    private StoreMapper storeMapper;
    @Mock
    private UserMapper userMapper;
    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private OrderServiceImpl orderService;

    @BeforeAll
    static void initMybatisPlusTableInfo() {
        // LambdaUpdateWrapper 依赖实体元数据缓存，纯 Mockito 环境需手动初始化 Order 的 TableInfo
        MybatisMapperBuilderAssistant assistant = new MybatisMapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, Order.class);
    }

    private Order pendingPaymentOrder() {
        Order order = new Order();
        order.setId(100L);
        order.setUserId(1L);
        order.setStoreId(10L);
        order.setOrderNo("SNOWFLAKE_ORDER_NO");
        order.setTotalAmount(new BigDecimal("99.00"));
        order.setStatus(OrderStatus.PENDING_PAYMENT);
        return order;
    }

    @Test
    void paySuccessInsertsSingleSuccessPayment() {
        Order order = pendingPaymentOrder();
        when(orderMapper.selectById(100L)).thenReturn(order);
        when(orderMapper.update(isNull(), any())).thenReturn(1);
        when(orderItemMapper.selectList(any())).thenReturn(List.of());
        when(storeMapper.selectById(10L)).thenReturn(null);

        PayResultVO result = orderService.pay(1L, 100L, true);

        assertThat(result.success()).isTrue();
        ArgumentCaptor<Payment> captor = ArgumentCaptor.forClass(Payment.class);
        verify(paymentMapper).insert(captor.capture());
        assertThat(captor.getValue().getStatus()).isEqualTo(PaymentStatus.SUCCESS);
        verify(eventPublisher).publishEvent(any(OrderPaidEvent.class));
    }

    @Test
    void payRejectsWhenConditionalUpdateLostAndSkipsPayment() {
        Order order = pendingPaymentOrder();
        when(orderMapper.selectById(100L)).thenReturn(order);
        when(orderMapper.update(isNull(), any())).thenReturn(0);

        assertThatThrownBy(() -> orderService.pay(1L, 100L, true))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getCode())
                .isEqualTo(ResultCode.ORDER_STATUS_ILLEGAL.getCode());

        verify(paymentMapper, never()).insert(any(Payment.class));
    }

    @Test
    void cancelRejectsWhenConditionalUpdateLostAndSkipsStockRestore() {
        Order order = pendingPaymentOrder();
        when(orderMapper.selectById(100L)).thenReturn(order);
        when(orderMapper.update(isNull(), any())).thenReturn(0);

        assertThatThrownBy(() -> orderService.cancel(1L, 100L))
                .isInstanceOf(BusinessException.class);

        verify(skuMapper, never()).update(any(), any());
    }
}
