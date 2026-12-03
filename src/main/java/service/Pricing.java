package service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.MonthDay;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import model.Booking;
import model.SeasonPass;
import model.StandardTicket;
import model.VIPTicket;

/** Park-configured sample prices. A holiday rate takes precedence over a weekend rate. */
public final class Pricing {
    public static final long MEAL = 25_000;
    public static final long LOCKER = 12_000;
    private static final Set<MonthDay> HOLIDAY_DATES = Set.of(
            MonthDay.of(1, 1), MonthDay.of(6, 12), MonthDay.of(12, 25), MonthDay.of(12, 30));
    private static final Map<String, Integer> PROMOTIONS = Map.of(
            "STUDENT10", 10, "SENIOR20", 20, "PWD20", 20, "SEASON15", 15);

    private Pricing() {}

    public static Booking quote(int type, LocalDate visit, String promoCode, boolean meal, boolean locker) {
        if (visit == null || visit.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Select a visit date of today or later.");
        }
        long base = Math.round(switch (type) {
            case 1 -> StandardTicket.PRICE;
            case 2 -> VIPTicket.PRICE;
            case 3 -> SeasonPass.PRICE;
            default -> throw new IllegalArgumentException("Select a pass.");
        } * 100);
        boolean holiday = HOLIDAY_DATES.contains(MonthDay.from(visit));
        boolean weekend = visit.getDayOfWeek() == DayOfWeek.SATURDAY || visit.getDayOfWeek() == DayOfWeek.SUNDAY;
        String band = holiday ? "Holiday" : weekend ? "Weekend" : "Weekday";
        long surcharge = percent(base, holiday ? 25 : weekend ? 15 : 0);
        String promo = promoCode == null ? "" : promoCode.strip().toUpperCase(Locale.ROOT);
        Integer discount = promo.isEmpty() ? Integer.valueOf(0) : PROMOTIONS.get(promo);
        if (discount == null) {
            throw new IllegalArgumentException("Promo code not found.");
        }
        return new Booking(visit, band, base, surcharge, promo, percent(base + surcharge, discount),
                meal ? MEAL : 0, locker ? LOCKER : 0);
    }

    public static long creditAmount(String text) {
        try {
            long cents = new BigDecimal(text.strip()).movePointRight(2).longValueExact();
            if (cents > 0) {
                return cents;
            }
        } catch (ArithmeticException | NumberFormatException ex) {
            throw new IllegalArgumentException("Enter a positive PHP amount with up to two decimal places.");
        }
        throw new IllegalArgumentException("Enter an amount greater than zero.");
    }

    private static long percent(long cents, int rate) {
        return BigDecimal.valueOf(cents).multiply(BigDecimal.valueOf(rate, 2))
                .setScale(0, RoundingMode.HALF_UP).longValueExact();
    }
}
