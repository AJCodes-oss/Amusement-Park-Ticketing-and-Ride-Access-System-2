package model;

import java.time.LocalDate;

/** INHERITANCE + POLYMORPHISM: a one-day ticket for regular rides only. */
public class StandardTicket extends Ticket {
    private static final long serialVersionUID = 1L;

    public static final String TYPE_NAME = "Standard";
    public static final double PRICE = 1000.00;

    public StandardTicket(String ticketId, Visitor owner, LocalDate purchaseDate) {
        super(ticketId, owner, purchaseDate);
    }

    public StandardTicket(String ticketId, Visitor owner, LocalDate purchaseDate, LocalDate admissionDate) {
        super(ticketId, owner, purchaseDate, admissionDate);
    }

    @Override
    public double calculatePrice() {
        return PRICE;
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
        if (ride.isVipOnly()) {
            return deny("This ride is reserved for VIP ticket holders.");
        }
        problem = ride.checkRestrictions(getOwner());
        if (problem != null) {
            return deny(problem);
        }
        return grant();
    }

    @Override
    public String getTypeName() {
        return TYPE_NAME;
    }

    @Override
    public String getValidityDescription() {
        return "valid on " + getAdmissionDate();
    }
}
