package model;

import java.time.LocalDate;

/** INHERITANCE + POLYMORPHISM: a one-day ticket with VIP rides and the priority lane. */
public class VIPTicket extends Ticket {
    private static final long serialVersionUID = 1L;

    public static final String TYPE_NAME = "VIP";
    public static final double VIP_PREMIUM = 1500.00;
    public static final double PRICE = StandardTicket.PRICE + VIP_PREMIUM;

    public VIPTicket(String ticketId, Visitor owner, LocalDate purchaseDate) {
        super(ticketId, owner, purchaseDate);
    }

    public VIPTicket(String ticketId, Visitor owner, LocalDate purchaseDate, LocalDate admissionDate) {
        super(ticketId, owner, purchaseDate, admissionDate);
    }

    @Override
    public double calculatePrice() {
        return StandardTicket.PRICE + VIP_PREMIUM;
    }

    @Override
    public boolean isValidOn(LocalDate date) {
        return date.equals(getAdmissionDate());
    }

    @Override
    public boolean validateAccess(Ride ride) {
        String problem = ticketProblem();
        if (problem != null) {
            return deny(problem);
        }
        // VIP holders may enter VIP-only rides, so there is no VIP check here.
        problem = ride.checkRestrictions(getOwner());
        if (problem != null) {
            return deny(problem);
        }
        return grant();
    }

    @Override
    public boolean hasPriorityAccess() {
        return true;
    }

    @Override
    public String getTypeName() {
        return TYPE_NAME;
    }

    @Override
    public String getValidityDescription() {
        return "valid on " + getAdmissionDate() + ", VIP rides + priority lane";
    }
}
