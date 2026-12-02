package com.waterpump.api.domain.enums;

public class Enums {
    public enum DeviceType { WINDOWS, ANDROID, SERVER }
    public enum OrderStatus { DRAFT, CONFIRMED, IN_PREPARATION, OUT_FOR_DELIVERY, DELIVERED, CANCELLED }
    public enum OrderSource { COUNTER, WINDOWS, WHATSAPP, ANDROID }
    public enum PaymentMethod { CASH, BANK_TRANSFER, MULTICAIXA, MULTICAIXA_EXPRESS }
    public enum PaymentStatus { PENDING, CONFIRMED, FAILED, REFUNDED }
    public enum CashSessionStatus { OPEN, CLOSED }
    public enum CashMovementType { OPENING_FUND, CASH_SALE, CASH_DEBT_PAYMENT, CASH_IN, CASH_EXPENSE, REINFORCEMENT_IN, WITHDRAWAL_OUT, TRANSFER_OUT, TRANSFER_IN }
    public enum CashCountType { OPEN, CLOSE }
    public enum DeliveryStatus { PLANNED, ASSIGNED, OUT_FOR_DELIVERY, DELIVERED, FAILED, CANCELLED }
    public enum ProductionBatchStatus { PLANNED, IN_PROGRESS, QUALITY_PENDING, APPROVED, REJECTED }
    public enum InventoryMovementType { IN, OUT, ADJUSTMENT, TRANSFER }
    public enum ContainerStatus { AVAILABLE, OUT, DAMAGED, LOST }
    public enum SyncStatus { PENDING, SENDING, CONFIRMED, REJECTED, CONFLICT }
    public enum WhatsAppDirection { INBOUND, OUTBOUND }
}
