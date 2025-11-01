package com.comp5348.bank.entity;

import com.comp5348.bank.model.TransactionStatus;
import com.comp5348.bank.model.TransactionType;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Entity
@Table(
    name = "bank_transactions",
    indexes = {
        @Index(name = "idx_bank_txn_order", columnList = "orderId"),
        @Index(name = "idx_bank_txn_idem", columnList = "idempotencyKey", unique = true)
    }
)
public class BankTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long orderId;
    private String customerAccount;
    private String storeAccount;

    @Column(precision = 12, scale = 2, nullable = false)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TransactionType type;       // TRANSFER or REFUND

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TransactionStatus status;   // SUCCESS, FAILED, REFUNDED

    @Column(unique = true)
    private String idempotencyKey;

    private String externalRef;         // TXN-... or RF-...

    @Column(nullable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    public BankTransaction() {}

    // ---------- getters / setters ----------

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getOrderId() { return orderId; }
    public void setOrderId(Long orderId) { this.orderId = orderId; }

    public String getCustomerAccount() { return customerAccount; }
    public void setCustomerAccount(String customerAccount) { this.customerAccount = customerAccount; }

    public String getStoreAccount() { return storeAccount; }
    public void setStoreAccount(String storeAccount) { this.storeAccount = storeAccount; }

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }

    public TransactionType getType() { return type; }
    public void setType(TransactionType type) { this.type = type; }

    public TransactionStatus getStatus() { return status; }
    public void setStatus(TransactionStatus status) { this.status = status; }

    public String getIdempotencyKey() { return idempotencyKey; }
    public void setIdempotencyKey(String idempotencyKey) { this.idempotencyKey = idempotencyKey; }

    public String getExternalRef() { return externalRef; }
    public void setExternalRef(String externalRef) { this.externalRef = externalRef; }

    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
}
