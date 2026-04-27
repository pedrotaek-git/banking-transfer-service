package com.renner.banking.core.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;

@Entity
@Table(name = "transfer_events")
public class TransferEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column
    private Long transferId;

    @Column
    private Long fromAccountId;

    @Column
    private Long toAccountId;

    @Column(precision = 19, scale = 2)
    private java.math.BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TransferEventType eventType;

    @Column(nullable = false, length = 120)
    private String eventCode;

    @Column(nullable = false)
    private OffsetDateTime createdAt;

    protected TransferEvent() {
    }

    public TransferEvent(
        Long transferId,
        Long fromAccountId,
        Long toAccountId,
        java.math.BigDecimal amount,
        TransferEventType eventType,
        String eventCode
    ) {
        this.transferId = transferId;
        this.fromAccountId = fromAccountId;
        this.toAccountId = toAccountId;
        this.amount = amount;
        this.eventType = eventType;
        this.eventCode = eventCode;
        this.createdAt = OffsetDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public Long getTransferId() {
        return transferId;
    }

    public Long getFromAccountId() {
        return fromAccountId;
    }

    public Long getToAccountId() {
        return toAccountId;
    }

    public java.math.BigDecimal getAmount() {
        return amount;
    }

    public TransferEventType getEventType() {
        return eventType;
    }

    public String getEventCode() {
        return eventCode;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }
}
