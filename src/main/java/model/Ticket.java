package model;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * ABSTRACTION: defines what every ticket must be able to do, without saying how.
 * Subclasses supply the pricing and access rules (POLYMORPHISM).
 */
public abstract class Ticket implements Scanable, Serializable {
    private static final long serialVersionUID = 1L;

    private final String ticketId;
    private final Visitor owner;
    private final LocalDate purchaseDate;
    private final LocalDate admissionDate;
    private boolean cancelled;
    private String lastDenialReason = "";

    protected Ticket(String ticketId, Visitor owner, LocalDate purchaseDate) {
        this(ticketId, owner, purchaseDate, purchaseDate);
    }

    protected Ticket(String ticketId, Visitor owner, LocalDate purchaseDate, LocalDate admissionDate) {
        if (ticketId == null || ticketId.trim().isEmpty()) {
            throw new IllegalArgumentException("Ticket ID cannot be empty.");
        }
        if (owner == null || purchaseDate == null) {
            throw new IllegalArgumentException("Ticket needs an owner and a purchase date.");
        }
        this.ticketId = ticketId;
        this.owner = owner;
        this.purchaseDate = purchaseDate;
        this.admissionDate = java.util.Objects.requireNonNull(admissionDate);
    }

    // ---- getters ----

    public String getTicketId() {
        return ticketId;
    }

    public Visitor getOwner() {
        return owner;
    }

    public LocalDate getPurchaseDate() {
        return purchaseDate;
    }

    public LocalDate getAdmissionDate() {
        return admissionDate == null ? purchaseDate : admissionDate;
    }

    public boolean isCancelled() {
        return cancelled;
    }

    public void cancel() {
        this.cancelled = true;
    }

    /** Reason given by the most recent denied validateAccess() call. */
    public String getLastDenialReason() {
        return lastDenialReason;
    }

    // ---- abstract behaviour: each ticket type decides ----

    /** Price of this ticket. */
    public abstract double calculatePrice();

    /** Can the owner ride the given ride with this ticket? Sets the denial reason when false. */
    public abstract boolean validateAccess(Ride ride);

    /** Is the ticket valid on the given date? */
    public abstract boolean isValidOn(LocalDate date);

    public abstract String getTypeName();

    public abstract String getValidityDescription();

    /** VIP tickets override this to use the priority lane. */
    public boolean hasPriorityAccess() {
        return false;
    }

    // ---- Scanable ----

    @Override
    public boolean scan() {
        return !cancelled && isValidOn(LocalDate.now());
    }

    @Override
    public String getScanCode() {
        return ticketId;
    }

    // ---- helpers for subclasses ----

    /** @return null if the ticket itself is usable today, otherwise the reason it is not. */
    protected String ticketProblem() {
        if (cancelled) {
            return "Ticket has been cancelled.";
        }
        if (!isValidOn(LocalDate.now())) {
            return "Ticket is not valid today (" + getValidityDescription() + ").";
        }
        return null;
    }

    protected boolean deny(String reason) {
        this.lastDenialReason = reason;
        return false;
    }

    protected boolean grant() {
        this.lastDenialReason = "";
        return true;
    }

    @Override
    public String toString() {
        return String.format("%s [%s] %s - %s%s", ticketId, getTypeName(), owner.getName(),
                getValidityDescription(), cancelled ? " (CANCELLED)" : "");
    }
}
