package com.mall.service;

import com.mall.common.BusinessException;
import com.mall.common.ResultCode;
import com.mall.constants.OrderStatus;
import com.mall.service.support.OrderStatusMachine;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OrderStatusMachineTest {

    @Test
    void pendingPaymentCanTransitionToPaidOrCancelled() {
        assertTrue(OrderStatusMachine.canTransit(OrderStatus.PENDING_PAYMENT, OrderStatus.PENDING_SHIPMENT));
        assertTrue(OrderStatusMachine.canTransit(OrderStatus.PENDING_PAYMENT, OrderStatus.CANCELLED));
    }

    @Test
    void pendingPaymentCannotJumpToPendingReceipt() {
        assertFalse(OrderStatusMachine.canTransit(OrderStatus.PENDING_PAYMENT, OrderStatus.PENDING_RECEIPT));
    }

    @Test
    void pendingShipmentCanOnlyBeShipped() {
        assertTrue(OrderStatusMachine.canTransit(OrderStatus.PENDING_SHIPMENT, OrderStatus.PENDING_RECEIPT));
        assertFalse(OrderStatusMachine.canTransit(OrderStatus.PENDING_SHIPMENT, OrderStatus.COMPLETED));
        assertFalse(OrderStatusMachine.canTransit(OrderStatus.PENDING_SHIPMENT, OrderStatus.CANCELLED));
    }

    @Test
    void pendingReceiptCanOnlyBeCompleted() {
        assertTrue(OrderStatusMachine.canTransit(OrderStatus.PENDING_RECEIPT, OrderStatus.COMPLETED));
        assertFalse(OrderStatusMachine.canTransit(OrderStatus.PENDING_RECEIPT, OrderStatus.CANCELLED));
    }

    @Test
    void completedAndCancelledAreTerminal() {
        assertTrue(OrderStatusMachine.canTransit(OrderStatus.COMPLETED, OrderStatus.CANCELLED) == false);
        assertTrue(OrderStatusMachine.canTransit(OrderStatus.CANCELLED, OrderStatus.PENDING_SHIPMENT) == false);
    }

    @Test
    void ensurePassesForLegalTransition() {
        assertDoesNotThrow(() -> OrderStatusMachine.ensure(OrderStatus.PENDING_PAYMENT, OrderStatus.CANCELLED));
    }

    @Test
    void ensureThrowsBusinessExceptionForIllegalTransition() {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> OrderStatusMachine.ensure(OrderStatus.PENDING_SHIPMENT, OrderStatus.CANCELLED));

        assertEquals(ResultCode.ORDER_STATUS_ILLEGAL.getCode(), ex.getCode());
    }
}
