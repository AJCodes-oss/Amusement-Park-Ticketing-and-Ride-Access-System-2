package model;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * ENCAPSULATION: an immutable audit record. There are no setters, so a recorded
 * transaction can never be altered after the fact.
 */
public class Transaction implements Serializable {
    private static final long serialVersionUID = 1L;

    public enum Type { TOP_UP, TICKET_PURCHASE, REFUND, WRISTBAND_LOAD, WRISTBAND_CHARGE, WRISTBAND_RETURN }

    private final String transactionId;
    private final String visitorId;
    private final Type type;
    private final double amount;
    private final String reference;
    private final LocalDateTime timestamp;

    public Transaction(String transactionId, String visitorId, Type type,
                       double amount, String reference, LocalDateTime timestamp) {
        this.transactionId = transactionId;
        this.visitorId = visitorId;
        this.type = type;
        this.amount = amount;
        this.reference = reference;
        this.timestamp = timestamp;
    }

    public String getTransactionId() {
        return transactionId;
    }

    public String getVisitorId() {
        return visitorId;
    }

    public Type getType() {
        return type;
    }

    public double getAmount() {
        return amount;
    }

    public String getReference() {
        return reference;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    @Override
    public String toString() {
        return String.format("%s | %s | %s | %.2f | %s", transactionId, visitorId, type, amount, reference);
    }
}
