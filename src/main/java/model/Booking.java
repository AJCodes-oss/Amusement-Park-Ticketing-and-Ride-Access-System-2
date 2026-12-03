package model;

import java.io.Serializable;
import java.time.LocalDate;

/** Price snapshot, expressed in centavos and retained for receipts and refunds. */
public record Booking(LocalDate visitDate, String priceBand, long base, long surcharge,
                      String promo, long discount, long meal, long locker) implements Serializable {
    public long total() {
        return base + surcharge - discount + meal + locker;
    }

    public double amountPaid() {
        return total() / 100.0;
    }
}
