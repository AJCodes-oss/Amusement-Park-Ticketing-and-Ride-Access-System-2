package ui;

import model.Ride;
import model.RideStatus;
import model.SeasonPass;
import model.StandardTicket;
import model.Ticket;
import model.VIPTicket;
import model.Visitor;
import service.DataStore;
import service.ParkSystem;
import service.ReportService;

import java.io.IOException;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Scanner;

import static service.ReportService.money;

/**
 * Console menu. Follows the application workflow:
 * Start -> Main Menu -> Select Operation -> Enter Information -> Validate Input
 * -> Process Request -> Display Result -> Return to Main Menu -> Exit
 */
public class Main {
    private static final String DATA_FILE = "parkdata.ser";
    private static final Scanner in = new Scanner(System.in);

    private static ParkSystem park;
    private static ReportService reports;

    public static void main(String[] args) {
        // Start
        park = DataStore.load(DATA_FILE);
        reports = new ReportService(park);

        System.out.println("=================================================");
        System.out.println("   AMUSEMENT PARK TICKETING AND RIDE ACCESS SYSTEM");
        System.out.println("=================================================");

        try {
            boolean running = true;
            while (running) {
                // Main Menu
                System.out.println("\n========== MAIN MENU ==========");
                System.out.println(" 1. Ticket Purchasing & Management");
                System.out.println(" 2. Digital Wallet & Top-up");
                System.out.println(" 3. Ride Access & Entry Validation");
                System.out.println(" 4. Queue & Capacity Tracking");
                System.out.println(" 5. Reporting & Statistics");
                System.out.println(" 0. Exit");

                // Select Operation
                int choice = readInt("Select operation: ", 0, 5);
                switch (choice) {
                    case 1:
                        ticketMenu();
                        break;
                    case 2:
                        walletMenu();
                        break;
                    case 3:
                        accessMenu();
                        break;
                    case 4:
                        queueMenu();
                        break;
                    case 5:
                        reportMenu();
                        break;
                    default:
                        running = false;
                        break;
                }
            }
        } catch (NoSuchElementException e) {
            System.out.println("\nInput closed.");
        } finally {
            // Exit
            saveData();
            System.out.println("Data saved. Thank you for using the system. Goodbye!");
        }
    }

    // ==================================================================
    // Sub-menus
    // ==================================================================

    private static void ticketMenu() {
        while (true) {
            System.out.println("\n--- Ticket Purchasing & Management ---");
            System.out.println(" 1. Register new visitor");
            System.out.println(" 2. Buy a ticket");
            System.out.println(" 3. View a visitor's tickets");
            System.out.println(" 4. Cancel a ticket (refund to wallet)");
            System.out.println(" 0. Back to main menu");
            int choice = readInt("Select operation: ", 0, 4);
            if (choice == 0) {
                return;
            }
            try {
                switch (choice) {
                    case 1:
                        registerVisitor();
                        break;
                    case 2:
                        buyTicket();
                        break;
                    case 3:
                        viewTickets();
                        break;
                    default:
                        cancelTicket();
                        break;
                }
            } catch (IllegalArgumentException | IllegalStateException e) {
                System.out.println("Error: " + e.getMessage());
            }
            saveData();
        }
    }

    private static void walletMenu() {
        while (true) {
            System.out.println("\n--- Digital Wallet & Top-up ---");
            System.out.println(" 1. Top up wallet");
            System.out.println(" 2. Check visitor balance");
            System.out.println(" 0. Back to main menu");
            int choice = readInt("Select operation: ", 0, 2);
            if (choice == 0) {
                return;
            }
            try {
                if (choice == 1) {
                    topUp();
                } else {
                    checkBalance();
                }
            } catch (IllegalArgumentException | IllegalStateException e) {
                System.out.println("Error: " + e.getMessage());
            }
            saveData();
        }
    }

    private static void accessMenu() {
        while (true) {
            System.out.println("\n--- Ride Access & Entry Validation ---");
            System.out.println(" 1. Check ride access (height / age / ticket type)");
            System.out.println(" 2. Scan ticket at park entrance (turnstile)");
            System.out.println(" 0. Back to main menu");
            int choice = readInt("Select operation: ", 0, 2);
            if (choice == 0) {
                return;
            }
            try {
                if (choice == 1) {
                    checkRideAccess();
                } else {
                    scanAtTurnstile();
                }
            } catch (IllegalArgumentException | IllegalStateException e) {
                System.out.println("Error: " + e.getMessage());
            }
            saveData();
        }
    }

    private static void queueMenu() {
        while (true) {
            System.out.println("\n--- Queue & Capacity Tracking ---");
            System.out.println(" 1. View live ride board");
            System.out.println(" 2. Join a ride queue");
            System.out.println(" 3. Release next visitor (boards the ride)");
            System.out.println(" 4. Change ride status (open / closed / maintenance)");
            System.out.println(" 0. Back to main menu");
            int choice = readInt("Select operation: ", 0, 4);
            if (choice == 0) {
                return;
            }
            try {
                switch (choice) {
                    case 1:
                        System.out.println("\n" + reports.rideStatusBoard());
                        break;
                    case 2:
                        joinQueue();
                        break;
                    case 3:
                        releaseNext();
                        break;
                    default:
                        changeRideStatus();
                        break;
                }
            } catch (IllegalArgumentException | IllegalStateException e) {
                System.out.println("Error: " + e.getMessage());
            }
            saveData();
        }
    }

    private static void reportMenu() {
        while (true) {
            System.out.println("\n--- Reporting & Statistics ---");
            System.out.println(" 1. Daily sales revenue");
            System.out.println(" 2. Turnstile entry log");
            System.out.println(" 3. Ride usage counts");
            System.out.println(" 0. Back to main menu");
            int choice = readInt("Select operation: ", 0, 3);
            if (choice == 0) {
                return;
            }
            System.out.println();
            if (choice == 1) {
                System.out.print(reports.dailySalesReport());
            } else if (choice == 2) {
                System.out.print(reports.entryLogReport());
            } else {
                System.out.print(reports.rideUsageReport());
            }
        }
    }

    // ==================================================================
    // Operations: Enter Information -> Validate -> Process -> Display
    // ==================================================================

    private static void registerVisitor() {
        String name = readLine("Visitor name: ");
        int age = readInt("Age: ", 1, 120);
        int height = readInt("Height (cm): ", 30, 250);
        Visitor visitor = park.registerVisitor(name, age, height);
        System.out.println("Visitor registered. Visitor ID: " + visitor.getVisitorId());
    }

    private static void buyTicket() {
        String visitorId = readLine("Visitor ID: ");
        Visitor visitor = park.getVisitor(visitorId);
        System.out.println("Visitor: " + visitor.getName() + " | Wallet: " + money(visitor.getWalletBalance()));
        System.out.println(" 1. Standard    " + money(StandardTicket.PRICE) + "  (one day, regular rides)");
        System.out.println(" 2. VIP         " + money(VIPTicket.PRICE) + "  (one day, VIP rides + priority lane)");
        System.out.println(" 3. Season Pass " + money(SeasonPass.PRICE) + "  (" + SeasonPass.DURATION_DAYS
                + " days, regular rides)");
        int type = readInt("Ticket type: ", 1, 3);

        Ticket ticket = park.purchaseTicket(visitorId, type);
        System.out.println("\nPurchase successful!");
        System.out.println("  Ticket ID : " + ticket.getTicketId());
        System.out.println("  Type      : " + ticket.getTypeName());
        System.out.println("  Price     : " + money(ticket.calculatePrice()));
        System.out.println("  Validity  : " + ticket.getValidityDescription());
        System.out.println("  New wallet balance: " + money(visitor.getWalletBalance()));
    }

    private static void viewTickets() {
        String visitorId = readLine("Visitor ID: ");
        Visitor visitor = park.getVisitor(visitorId);
        List<Ticket> list = park.getTicketsOf(visitorId);
        System.out.println(visitor);
        if (list.isEmpty()) {
            System.out.println("  No tickets purchased yet.");
        }
        for (Ticket t : list) {
            System.out.println("  " + t);
        }
    }

    private static void cancelTicket() {
        String ticketId = readLine("Ticket ID: ");
        Ticket ticket = park.getTicket(ticketId);
        double refund = park.cancelTicket(ticketId);
        System.out.println("Ticket " + ticket.getTicketId() + " cancelled. Refunded " + money(refund)
                + ". New wallet balance: " + money(ticket.getOwner().getWalletBalance()));
    }

    private static void topUp() {
        String visitorId = readLine("Visitor ID: ");
        Visitor visitor = park.getVisitor(visitorId);
        double amount = readAmount("Top-up amount (PHP): ");
        park.topUp(visitorId, amount);
        System.out.println("Added " + money(amount) + " to " + visitor.getName()
                + "'s wallet. New balance: " + money(visitor.getWalletBalance()));
    }

    private static void checkBalance() {
        Visitor visitor = park.getVisitor(readLine("Visitor ID: "));
        System.out.println(visitor.getName() + "'s wallet balance: " + money(visitor.getWalletBalance()));
    }

    private static void checkRideAccess() {
        String ticketId = readLine("Ticket ID: ");
        Ticket ticket = park.getTicket(ticketId);
        System.out.println("\n" + reports.rideStatusBoard());
        Ride ride = park.getRide(readInt("Ride number: ", 1, park.getRides().size()));

        boolean granted = ticket.validateAccess(ride); // polymorphic call
        Visitor visitor = ticket.getOwner();
        System.out.println("\nVisitor : " + visitor);
        System.out.println("Ticket  : " + ticket.getTicketId() + " (" + ticket.getTypeName() + ")");
        System.out.println("Ride    : " + ride.getName() + " - " + ride.describe());
        if (granted) {
            System.out.println("Result  : ACCESS GRANTED");
        } else {
            System.out.println("Result  : ACCESS DENIED - " + ticket.getLastDenialReason());
        }
    }

    private static void scanAtTurnstile() {
        String ticketId = readLine("Ticket ID: ");
        ParkSystem.EntryResult result = park.checkIn(ticketId);
        Ticket ticket = park.getTicket(ticketId);
        if (result == ParkSystem.EntryResult.GRANTED) {
            System.out.println("ENTRY GRANTED - welcome, " + ticket.getOwner().getName() + "!");
        } else if (result == ParkSystem.EntryResult.USED) {
            System.out.println("ENTRY DENIED - ticket " + ticket.getTicketId() + " was already used today.");
        } else {
            System.out.println("ENTRY DENIED - ticket " + ticket.getTicketId()
                    + " is cancelled or not valid today.");
        }
    }

    private static void joinQueue() {
        String ticketId = readLine("Ticket ID: ");
        Ticket ticket = park.getTicket(ticketId);
        System.out.println("\n" + reports.rideStatusBoard());
        int rideNumber = readInt("Ride number: ", 1, park.getRides().size());
        park.joinQueue(ticketId, rideNumber);
        Ride ride = park.getRide(rideNumber);
        System.out.println(ticket.getOwner().getName() + " joined the queue for " + ride.getName()
                + ". Queue: " + ride.getQueueCount() + "/" + ride.getCapacity()
                + (ticket.hasPriorityAccess() ? " (priority lane)" : ""));
    }

    private static void releaseNext() {
        System.out.println("\n" + reports.rideStatusBoard());
        int rideNumber = readInt("Ride number: ", 1, park.getRides().size());
        park.releaseNextFromQueue(rideNumber);
        Ride ride = park.getRide(rideNumber);
        System.out.println("A visitor boarded " + ride.getName() + ". Queue: "
                + ride.getQueueCount() + "/" + ride.getCapacity());
    }

    private static void changeRideStatus() {
        System.out.println("\n" + reports.rideStatusBoard());
        int rideNumber = readInt("Ride number: ", 1, park.getRides().size());
        System.out.println(" 1. OPEN");
        System.out.println(" 2. CLOSED");
        System.out.println(" 3. MAINTENANCE");
        int choice = readInt("New status: ", 1, 3);
        RideStatus status = RideStatus.values()[choice - 1];
        park.setRideStatus(rideNumber, status);
        Ride ride = park.getRide(rideNumber);
        System.out.println(ride.getName() + " is now " + ride.getStatus()
                + (status == RideStatus.OPEN ? "." : ". Its queue has been cleared."));
    }

    // ==================================================================
    // Input helpers (Validate Input)
    // ==================================================================

    private static String readLine(String prompt) {
        while (true) {
            System.out.print(prompt);
            String text = in.nextLine().trim();
            if (!text.isEmpty()) {
                return text;
            }
            System.out.println("Input cannot be empty. Please try again.");
        }
    }

    private static int readInt(String prompt, int min, int max) {
        while (true) {
            String text = readLine(prompt);
            try {
                int value = Integer.parseInt(text);
                if (value >= min && value <= max) {
                    return value;
                }
                System.out.println("Please enter a number from " + min + " to " + max + ".");
            } catch (NumberFormatException e) {
                System.out.println("Invalid number. Please try again.");
            }
        }
    }

    private static double readAmount(String prompt) {
        while (true) {
            String text = readLine(prompt);
            try {
                double value = Double.parseDouble(text);
                if (value > 0 && !Double.isNaN(value) && !Double.isInfinite(value)) {
                    return value;
                }
                System.out.println("Amount must be greater than zero.");
            } catch (NumberFormatException e) {
                System.out.println("Invalid amount. Please try again.");
            }
        }
    }

    private static void saveData() {
        try {
            DataStore.save(park, DATA_FILE);
        } catch (IOException e) {
            System.out.println("Warning: could not save data (" + e.getMessage() + ").");
        }
    }
}
