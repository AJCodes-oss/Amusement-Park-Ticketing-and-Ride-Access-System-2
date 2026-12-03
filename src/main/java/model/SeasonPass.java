package model;

import java.time.LocalDate;

/** INHERITANCE + POLYMORPHISM: valid for a full year of regular-ride access. */
public class SeasonPass extends Ticket {
    private static final long serialVersionUID = 1L;

    public static final String TYPE_NAME = "Season Pass";
    public static final double PRICE = 8000.00;
    public static final int DURATION_DAYS = 365;

    public SeasonPass(String ticketId, Visitor owner, LocalDate purchaseDate) {
        super(ticketId, owner, purchaseDate);
    }

    public SeasonPass(String ticketId, Visitor owner, LocalDate purchaseDate, LocalDate admissionDate) {
        super(ticketId, owner, purchaseDate, admissionDate);
    }

    public LocalDate getLastValidDate() {
        return getAdmissionDate().plusDays(DURATION_DAYS - 1);
    }

    @Override
    public double calculatePrice() {
        return PRICE;
    }

    @Override
    public boolean isValidOn(LocalDate date) {
        return !date.isBefore(getAdmissionDate()) && !date.isAfter(getLastValidDate());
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
        return "valid " + getAdmissionDate() + " to " + getLastValidDate();
    }
}
