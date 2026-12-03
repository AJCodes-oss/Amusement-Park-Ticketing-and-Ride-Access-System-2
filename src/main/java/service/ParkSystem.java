package service;

import model.Booking;
import model.Ride;
import model.RideStatus;
import model.SeasonPass;
import model.StandardTicket;
import model.Ticket;
import model.Transaction;
import model.TurnstileEntry;
import model.VIPTicket;
import model.Visitor;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The "Process Request" layer: all business rules live here, away from the menu.
 * Methods throw IllegalArgumentException / IllegalStateException with a readable
 * message when input is invalid or an operation is not allowed.
 */
public class ParkSystem implements Serializable {
    private static final long serialVersionUID = 1L;

    private final Map<String, Visitor> visitors = new LinkedHashMap<>();
    private final Map<String, Ticket> tickets = new LinkedHashMap<>();
    private final List<Transaction> transactions = new ArrayList<>();
    private final List<TurnstileEntry> entryLog = new ArrayList<>();
    private final List<Ride> rides = new ArrayList<>();

    private ParkExtras extras = new ParkExtras();

    private int visitorCounter = 0;
    private int ticketCounter = 0;
    private int transactionCounter = 0;

    public ParkSystem() {
        seedRides();
    }

    @java.io.Serial
    private void readObject(ObjectInputStream input) throws IOException, ClassNotFoundException {
        input.defaultReadObject();
        if (extras == null) {
            extras = new ParkExtras();
        }
    }

    private void seedRides() {
        //             name               minH maxH minAge cap  vipOnly
        rides.add(new Ride("Kiddie Train",    80, 120,  2, 15, false));
        rides.add(new Ride("Carousel",        90, 200,  3, 30, false));
        rides.add(new Ride("Ferris Wheel",   110, 200,  5, 40, false));
        rides.add(new Ride("Roller Coaster", 130, 200, 10, 24, false));
        rides.add(new Ride("Drop Tower",     140, 200, 12, 20, false));
        rides.add(new Ride("VIP Sky Coaster",120, 200,  8, 10, true));
    }

    // ------------------------------------------------------------------
    // Lookups
    // ------------------------------------------------------------------

    public Visitor getVisitor(String visitorId) {
        Visitor v = visitors.get(normalize(visitorId));
        if (v == null) {
            throw new IllegalArgumentException("No visitor found with ID '" + normalize(visitorId) + "'.");
        }
        return v;
    }

    public Ticket getTicket(String ticketId) {
        Ticket t = tickets.get(normalize(ticketId));
        if (t == null) {
            throw new IllegalArgumentException("No ticket found with ID '" + normalize(ticketId) + "'.");
        }
        return t;
    }

    /** Rides are numbered from 1 in the menus. */
    public Ride getRide(int rideNumber) {
        if (rideNumber < 1 || rideNumber > rides.size()) {
            throw new IllegalArgumentException("Ride number must be between 1 and " + rides.size() + ".");
        }
        return rides.get(rideNumber - 1);
    }

    public List<Ride> getRides() {
        return Collections.unmodifiableList(rides);
    }

    /** Visitors in registration order, for use in visitor pickers. */
    public Collection<Visitor> getVisitors() {
        return Collections.unmodifiableCollection(visitors.values());
    }

    public Collection<Ticket> getTickets() {
        return Collections.unmodifiableCollection(tickets.values());
    }

    public List<Transaction> getTransactions() {
        return Collections.unmodifiableList(transactions);
    }

    public List<TurnstileEntry> getEntryLog() {
        return Collections.unmodifiableList(entryLog);
    }

    public List<Ticket> getTicketsOf(String visitorId) {
        Visitor owner = getVisitor(visitorId);
        List<Ticket> result = new ArrayList<>();
        for (Ticket t : tickets.values()) {
            if (t.getOwner() == owner) {
                result.add(t);
            }
        }
        return result;
    }

    // ------------------------------------------------------------------
    // Feature 1: Ticket purchasing & management
    // ------------------------------------------------------------------

    public Visitor registerVisitor(String name, int age, int height) {
        String id = String.format("V-%03d", visitorCounter + 1);
        Visitor visitor = new Visitor(id, name, age, height); // validates the input
        visitorCounter++;
        visitors.put(id, visitor);
        return visitor;
    }

    /**
     * Sells a ticket and charges the visitor's wallet.
     * @param typeChoice 1 = Standard, 2 = VIP, 3 = Season Pass
     */
    public Ticket purchaseTicket(String visitorId, int typeChoice) {
        return issue(visitorId, typeChoice, LocalDate.now(), null);
    }

    public Ticket book(String visitorId, int type, LocalDate date, String promo, boolean meal, boolean locker) {
        return issue(visitorId, type, date, Pricing.quote(type, date, promo, meal, locker));
    }

    private Ticket issue(String visitorId, int type, LocalDate date, Booking booking) {
        Visitor visitor = getVisitor(visitorId);
        String ticketId = String.format("T-%04d", ticketCounter + 1);
        LocalDate today = LocalDate.now();
        Ticket ticket = switch (type) {
            case 1 -> new StandardTicket(ticketId, visitor, today, date);
            case 2 -> new VIPTicket(ticketId, visitor, today, date);
            case 3 -> new SeasonPass(ticketId, visitor, today, date);
            default -> throw new IllegalArgumentException("Unknown ticket type.");
        };
        double price = booking == null ? ticket.calculatePrice() : booking.amountPaid();
        if (!visitor.deductFunds(price)) {
            throw new IllegalStateException(String.format(Locale.US,
                    "Insufficient balance. %s costs PHP %,.2f but the wallet only has PHP %,.2f.",
                    ticket.getTypeName(), price, visitor.getWalletBalance()));
        }

        ticketCounter++;
        tickets.put(ticketId, ticket);
        if (booking != null) {
            extras.bookings.put(ticketId, booking);
        }
        recordTransaction(visitor, Transaction.Type.TICKET_PURCHASE, price, ticketId);
        return ticket;
    }

    /** Cancels an unused ticket and refunds the price to the visitor's wallet. */
    public double cancelTicket(String ticketId) {
        Ticket ticket = getTicket(ticketId);
        if (ticket.isCancelled()) {
            throw new IllegalStateException("Ticket " + ticket.getTicketId() + " is already cancelled.");
        }
        if (hasEntered(ticket)) {
            throw new IllegalStateException("Ticket " + ticket.getTicketId()
                    + " has already been used for park entry and cannot be refunded.");
        }
        double refund = paidAmount(ticket);
        long remaining = wristbandBalance(ticket.getTicketId());
        Visitor owner = ticket.getOwner();
        if (!Double.isFinite(owner.getWalletBalance() + refund + remaining / 100.0)) {
            throw new IllegalStateException("The visitor wallet cannot hold the refund.");
        }
        owner.addFunds(refund + remaining / 100.0);
        ticket.cancel();
        recordTransaction(owner, Transaction.Type.REFUND, refund, ticket.getTicketId());
        if (remaining > 0) {
            extras.wristbands.remove(ticket.getTicketId());
            recordTransaction(owner, Transaction.Type.WRISTBAND_RETURN, remaining / 100.0, ticket.getTicketId());
        }
        return refund;
    }

    public Booking getBooking(Ticket ticket) {
        return extras.bookings.get(ticket.getTicketId());
    }

    public double paidAmount(Ticket ticket) {
        Booking booking = getBooking(ticket);
        return booking == null ? ticket.calculatePrice() : booking.amountPaid();
    }

    private boolean hasEntered(Ticket ticket) {
        for (TurnstileEntry e : entryLog) {
            if (e.isGranted() && e.getTicketId().equals(ticket.getTicketId())) {
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------
    // Feature 2: Digital wallet
    // ------------------------------------------------------------------

    public void topUp(String visitorId, double amount) {
        Visitor visitor = getVisitor(visitorId);
        visitor.addFunds(amount); // validates that the amount is positive
        recordTransaction(visitor, Transaction.Type.TOP_UP, amount, "Wallet top-up");
    }

    // ------------------------------------------------------------------
    // Feature 3 & 4: Access validation, turnstile and queues
    // ------------------------------------------------------------------

    public enum EntryResult { GRANTED, USED, INVALID }

    public boolean scanAtTurnstile(String ticketId) {
        return checkIn(ticketId) == EntryResult.GRANTED;
    }

    public EntryResult checkIn(String ticketId) {
        Ticket ticket = getTicket(ticketId);
        LocalDateTime now = LocalDateTime.now();
        EntryResult result = !ticket.scan() ? EntryResult.INVALID
                : usedOn(ticket.getTicketId(), now.toLocalDate()) ? EntryResult.USED : EntryResult.GRANTED;
        entryLog.add(new TurnstileEntry(ticket.getTicketId(), ticket.getOwner().getName(),
                ticket.getTypeName(), now, result == EntryResult.GRANTED));
        return result;
    }

    public boolean isUsedToday(Ticket ticket) {
        return usedOn(ticket.getTicketId(), LocalDate.now());
    }

    public void checkOut(String ticketId) {
        Ticket ticket = getTicket(ticketId);
        LocalDate today = LocalDate.now();
        if (!usedOn(ticket.getTicketId(), today) || today.equals(extras.lastExit.get(ticket.getTicketId()))) {
            throw new IllegalStateException("This ticket has no active check-in today.");
        }
        extras.lastExit.put(ticket.getTicketId(), today);
    }

    public long occupancy() {
        LocalDate date = LocalDate.now();
        return entryLog.stream().filter(TurnstileEntry::isGranted)
                .filter(entry -> entry.getTimestamp().toLocalDate().equals(date))
                .map(TurnstileEntry::getTicketId).distinct()
                .filter(id -> !date.equals(extras.lastExit.get(id))).count();
    }

    private boolean usedOn(String ticketId, LocalDate date) {
        return entryLog.stream().anyMatch(entry -> entry.isGranted()
                && entry.getTicketId().equals(ticketId) && entry.getTimestamp().toLocalDate().equals(date));
    }

    public long wristbandBalance(String ticketId) {
        return extras.wristbands.getOrDefault(getTicket(ticketId).getTicketId(), 0L);
    }

    public void loadWristband(String ticketId, long cents) {
        Ticket ticket = activeWristband(ticketId, cents);
        long balance;
        try {
            balance = Math.addExact(wristbandBalance(ticketId), cents);
        } catch (ArithmeticException ex) {
            throw new IllegalArgumentException("This amount exceeds the wristband balance limit.");
        }
        if (!ticket.getOwner().deductFunds(cents / 100.0)) {
            throw new IllegalStateException("Insufficient funds in the visitor wallet.");
        }
        extras.wristbands.put(ticket.getTicketId(), balance);
        recordTransaction(ticket.getOwner(), Transaction.Type.WRISTBAND_LOAD, cents / 100.0, ticket.getTicketId());
    }

    public void chargeWristband(String ticketId, long cents, String category) {
        Ticket ticket = activeWristband(ticketId, cents);
        long balance = wristbandBalance(ticketId);
        if (cents > balance) {
            throw new IllegalStateException("Insufficient wristband credits.");
        }
        extras.wristbands.put(ticket.getTicketId(), balance - cents);
        recordTransaction(ticket.getOwner(), Transaction.Type.WRISTBAND_CHARGE, cents / 100.0,
                ticket.getTicketId() + " · " + category);
    }

    private Ticket activeWristband(String ticketId, long cents) {
        Ticket ticket = getTicket(ticketId);
        if (ticket.isCancelled() || cents <= 0) {
            throw new IllegalArgumentException("A valid ticket and a positive amount are required.");
        }
        return ticket;
    }

    /** Validates access first, then adds the visitor to the ride's queue. */
    public void joinQueue(String ticketId, int rideNumber) {
        Ticket ticket = getTicket(ticketId);
        Ride ride = getRide(rideNumber);
        if (!ticket.validateAccess(ride)) {
            throw new IllegalStateException("Access denied: " + ticket.getLastDenialReason());
        }
        if (!ride.joinQueue()) {
            throw new IllegalStateException(ride.getName() + " queue is full ("
                    + ride.getQueueCount() + "/" + ride.getCapacity() + ").");
        }
    }

    /** The next visitor in line boards the ride. */
    public void releaseNextFromQueue(int rideNumber) {
        Ride ride = getRide(rideNumber);
        if (!ride.leaveQueue()) {
            throw new IllegalStateException("The queue for " + ride.getName() + " is empty.");
        }
    }

    public void setRideStatus(int rideNumber, RideStatus status) {
        getRide(rideNumber).setStatus(status);
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private void recordTransaction(Visitor visitor, Transaction.Type type, double amount, String reference) {
        transactionCounter++;
        transactions.add(new Transaction(String.format("TX-%04d", transactionCounter),
                visitor.getVisitorId(), type, amount, reference, LocalDateTime.now()));
    }

    private static String normalize(String id) {
        return id == null ? "" : id.trim().toUpperCase(Locale.ROOT);
    }
}
