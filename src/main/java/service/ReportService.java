package service;

import model.Ride;
import model.SeasonPass;
import model.StandardTicket;
import model.Ticket;
import model.Transaction;
import model.TurnstileEntry;
import model.VIPTicket;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Feature 5 (and the live ride board for Feature 4): builds printable reports. */
public class ReportService {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final ParkSystem park;

    public ReportService(ParkSystem park) {
        this.park = park;
    }

    public static String money(double amount) {
        return String.format(Locale.US, "PHP %,.2f", amount);
    }

    /** Live board: status, queue length and restrictions for every ride. */
    public String rideStatusBoard() {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format(" %-3s %-17s %-12s %-7s %s\n", "#", "Ride", "Status", "Queue", "Restrictions"));
        List<Ride> rides = park.getRides();
        for (int i = 0; i < rides.size(); i++) {
            Ride r = rides.get(i);
            sb.append(String.format(" %-3d %-17s %-12s %-7s %s\n", i + 1, r.getName(), r.getStatus(),
                    r.getQueueCount() + "/" + r.getCapacity(), r.describe()));
        }
        return sb.toString();
    }

    /** Today's ticket sales by type, plus wallet activity. */
    public String dailySalesReport() {
        LocalDate today = LocalDate.now();

        Map<String, Integer> counts = new LinkedHashMap<>();
        Map<String, Double> totals = new LinkedHashMap<>();
        for (String type : new String[]{StandardTicket.TYPE_NAME, VIPTicket.TYPE_NAME, SeasonPass.TYPE_NAME}) {
            counts.put(type, 0);
            totals.put(type, 0.0);
        }

        for (Ticket t : park.getTickets()) {
            if (t.isCancelled() || !t.getPurchaseDate().equals(today)) {
                continue;
            }
            counts.merge(t.getTypeName(), 1, Integer::sum);
            totals.merge(t.getTypeName(), park.paidAmount(t), Double::sum);
        }

        double topUps = 0;
        double refunds = 0;
        int refundCount = 0;
        for (Transaction tx : park.getTransactions()) {
            if (!tx.getTimestamp().toLocalDate().equals(today)) {
                continue;
            }
            if (tx.getType() == Transaction.Type.TOP_UP) {
                topUps += tx.getAmount();
            } else if (tx.getType() == Transaction.Type.REFUND) {
                refunds += tx.getAmount();
                refundCount++;
            }
        }

        StringBuilder sb = new StringBuilder();
        sb.append("DAILY SALES REPORT - ").append(today).append("\n");
        sb.append("------------------------------------------\n");
        sb.append(String.format("%-14s %6s %18s\n", "Ticket type", "Sold", "Revenue"));
        int totalSold = 0;
        double totalRevenue = 0;
        for (String type : counts.keySet()) {
            sb.append(String.format("%-14s %6d %18s\n", type, counts.get(type), money(totals.get(type))));
            totalSold += counts.get(type);
            totalRevenue += totals.get(type);
        }
        sb.append("------------------------------------------\n");
        sb.append(String.format("%-14s %6d %18s\n", "NET TOTAL", totalSold, money(totalRevenue)));
        sb.append("\nWallet top-ups today : ").append(money(topUps));
        sb.append("\nRefunds issued today : ").append(refundCount).append(" ticket(s), ").append(money(refunds));
        sb.append("\n(Net total excludes cancelled tickets.)\n");
        return sb.toString();
    }

    /** Every turnstile scan, newest last. */
    public String entryLogReport() {
        List<TurnstileEntry> log = park.getEntryLog();
        if (log.isEmpty()) {
            return "No turnstile entries recorded yet.\n";
        }
        StringBuilder sb = new StringBuilder();
        sb.append("TURNSTILE ENTRY LOG\n");
        sb.append(String.format("%-20s %-9s %-14s %-14s %s\n", "Time", "Ticket", "Visitor", "Type", "Result"));
        int granted = 0;
        for (TurnstileEntry e : log) {
            sb.append(String.format("%-20s %-9s %-14s %-14s %s\n", e.getTimestamp().format(TIME),
                    e.getTicketId(), e.getVisitorName(), e.getTicketType(),
                    e.isGranted() ? "GRANTED" : "DENIED"));
            if (e.isGranted()) {
                granted++;
            }
        }
        sb.append(String.format("\nTotal scans: %d | Granted: %d | Denied: %d\n",
                log.size(), granted, log.size() - granted));
        return sb.toString();
    }

    /** How many visitors have boarded each ride so far. */
    public String rideUsageReport() {
        StringBuilder sb = new StringBuilder();
        sb.append("RIDE USAGE REPORT\n");
        sb.append(String.format("%-17s %-12s %-10s %s\n", "Ride", "Status", "In queue", "Riders boarded"));
        int total = 0;
        for (Ride r : park.getRides()) {
            sb.append(String.format("%-17s %-12s %-10d %d\n", r.getName(), r.getStatus(),
                    r.getQueueCount(), r.getTotalRiders()));
            total += r.getTotalRiders();
        }
        sb.append("\nTotal riders boarded: ").append(total).append("\n");
        return sb.toString();
    }
}
