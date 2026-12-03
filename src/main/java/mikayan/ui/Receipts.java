package mikayan.ui;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import model.Booking;
import model.Ticket;
import model.Transaction;
import service.ParkSystem;

final class Receipts {
    private Receipts() {}

    static void export(ParkSystem park, Transaction transaction, Path file) throws IOException {
        List<List<String>> rows = new ArrayList<>();
        rows.add(List.of("Field", "Value"));
        rows.add(List.of("Park", "Mikayan"));
        rows.add(List.of("Transaction", transaction.getTransactionId()));
        rows.add(List.of("Date and time", transaction.getTimestamp().toString()));
        rows.add(List.of("Visitor", park.getVisitor(transaction.getVisitorId()).getName()));
        rows.add(List.of("Type", transaction.getType().name()));
        rows.add(List.of("Reference", transaction.getReference()));
        if (transaction.getType() == Transaction.Type.TICKET_PURCHASE) {
            Ticket ticket = park.getTicket(transaction.getReference());
            rows.add(List.of("Pass", ticket.getTypeName()));
            rows.add(List.of("Visit date", ticket.getAdmissionDate().toString()));
            Booking booking = park.getBooking(ticket);
            if (booking != null) {
                rows.add(List.of("Price band", booking.priceBand()));
                rows.add(List.of("Base fare (PHP)", amount(booking.base() / 100.0)));
                rows.add(List.of("Date surcharge (PHP)", amount(booking.surcharge() / 100.0)));
                rows.add(List.of("Promo", booking.promo()));
                rows.add(List.of("Discount (PHP)", amount(booking.discount() / 100.0)));
                rows.add(List.of("Meal voucher (PHP)", amount(booking.meal() / 100.0)));
                rows.add(List.of("Locker rental (PHP)", amount(booking.locker() / 100.0)));
            }
            rows.add(List.of("Ticket state", ticket.isCancelled() ? "Cancelled" : "Issued"));
        }
        rows.add(List.of("Amount (PHP)", amount(transaction.getAmount())));
        List<String> lines = rows.stream().map(row -> String.join(",", row.stream().map(Receipts::escape).toList()))
                .toList();
        Files.writeString(file, "\uFEFF" + String.join("\r\n", lines) + "\r\n", StandardCharsets.UTF_8);
    }

    private static String amount(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    private static String escape(String value) {
        String stripped = value.stripLeading();
        if (!stripped.isEmpty() && "=+-@".indexOf(stripped.charAt(0)) >= 0) {
            value = "'" + value;
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}
