# Mikayan — Amusement Park Ticketing and Ride Access System

**A JavaFX application for managing ticket sales, visitor wallets, ride restrictions, and queue monitoring.**

## Project Description

Many amusement parks handle ticketing and ride access manually. Visitors line up at cash counters while staff count money, issue paper tickets, and record sales by hand. Queues can grow during weekends and holidays, taking time away from visitors and adding repetitive work for staff.

Ride attendants also need to check a visitor’s height, age, and ticket type before allowing access. Mikayan brings ticket purchases, simulated cashless wallets, ride eligibility checks, queue monitoring, and reporting into one JavaFX desktop application.

## Problem being addressed

The project addresses the bottlenecks created by manual ticketing and ride access control. Miscounted change, unrecorded sales, duplicate ticket use, and missing entry logs make it harder to compare revenue with attendance. Height, age, and ticket-type checks can also vary between operators.

Mikayan records bookings and gate activity, checks ride eligibility against defined rules, and gives staff a live view of queues and ride status.

## Project Objectives

### General Objective

Develop a Java-based Amusement Park Ticketing and Ride Access System for managing ticket sales, visitor wallets, ride restrictions, and queue monitoring.

#### Specific Objectives

1. Identify common problems in manual ticketing, cash handling, and ride restriction checking.
2. Determine the features needed by park staff, management, and visitors.
3. Build a graphical application for ticket purchases, wallet management, ride validation, queue tracking, and reporting.
4. Apply abstraction, encapsulation, inheritance, and polymorphism in the Java model and business logic.
5. Evaluate the system for functionality, usability, reliability, and efficiency.

## Target Users

### Park Staff (Ticket Counter and Ride Operators)

- Register visitors and sell Standard, VIP, or Season Pass tickets.
- Top up wallets and manage ticket-linked wristband credits.
- Scan ticket IDs at the park entrance and check ride eligibility.
- Track ride queues, board riders, and update ride status.

### Park Management

- Review daily and seven-day ticket revenue and ticket sales by tier.
- Review the turnstile entry log and current park occupancy.
- Monitor ride usage and search transactions for receipts.

### Visitors

- Receive a dated ticket with a unique ID and a QR code.
- Use simulated credits for tickets, food, or arcade purchases.
- Receive a clear result when ride access is granted or denied.

## Main Features

| Feature | Description |
|---|---|
| Ticket Purchasing & Management | Registers visitors and sells Standard, VIP, or Season Pass tickets. Checkout recalculates the total for the selected date, one promo code, and optional add-ons. Staff can view tickets and refund eligible unused tickets. |
| QR Tickets | Generates a QR code containing the ticket ID. Staff can display it, save a PNG copy, or send it to a printer. |
| Digital Wallet & Top-up | Adds funds, shows balances, and deducts the recorded price at checkout. A ticket-linked wristband can hold credits for simulated Food or Arcade purchases. |
| Ride Access & Restriction Validator | Checks age, height, ticket type, and ride status. The Gate Access screen also accepts typed IDs or a keyboard-mode QR scanner. It marks admitted tickets Used for the day and denies repeat check-ins. |
| Queue & Capacity Tracking | Shows whether rides are open, closed, or under maintenance. Staff can join queues, board riders, view estimated waits, and change ride status. |
| Reporting & Statistics | Shows occupancy, net ticket revenue, and pass popularity. Staff can open the daily sales, entry log, and ride usage reports, search transactions, and export individual receipts as CSV. |
| Input Validation | Validates names, ages, heights, amounts, dates, and promo codes. The interface shows messages for invalid input, insufficient balances, or denied access. |
| Data Saving | Loads `parkdata.ser` at startup and saves changes after successful operations. |

### Sample Park Settings

| Pass | Weekday base price | Validity |
|---|---:|---|
| Standard | PHP 1,000 | Regular rides on the selected visit date |
| VIP | PHP 2,500 | Regular and VIP rides on the selected date, with priority lane access |
| Season Pass | PHP 8,000 | Regular rides for 365 days from the selected start date |

- Weekend prices add 15%. Configured holidays add 25%, with the holiday rate taking precedence.
- Sample promo codes are `STUDENT10` (10%), `SENIOR20` (20%), `PWD20` (20%), and `SEASON15` (15%). One code applies to admission after any date surcharge.
- A meal voucher costs PHP 250 and a locker rental costs PHP 120.
- A Season Pass permits one park check-in per day during its validity. Check-out updates occupancy. A refund uses the paid price and returns any unspent wristband credit.

## Application Workflow

```text
Start
↓
Open the navigation drawer
↓
Select Tickets, Wallet, Gate Access, Queues, or Reports
↓
Enter information
↓
Validate input and apply the park rules
↓
Display the result and save any changes
↓
Select another screen or close the app
```

## Technologies Used

- **Java 21** supports the object model, ticketing operations, and reporting.
- **JavaFX, FXML, and CSS** provide the desktop screens, animated navigation drawer, responsive layout, and Light and Dark themes.
- **Apache Maven** compiles the project and resolves dependencies.
- **ZXing** generates ticket QR codes.
- **Java Serialization** stores local records in `parkdata.ser`.
- **GitHub** supports version control and collaboration.

## Project Structure

```text
pom.xml
src/
  main/
    java/
      mikayan/
        MikayanApplication.java
        ui/
          MikayanController.java
          ParkSession.java
          TicketPane.java
          OperationsPane.java
          ReportsPane.java
          AdaptiveGrid.java
          Motion.java
          QrTicket.java
          Receipts.java
          Ui.java
      model/
        Ticket.java, StandardTicket.java, VIPTicket.java, SeasonPass.java
        Scanable.java, Visitor.java, Attraction.java, Ride.java, RideStatus.java
        Booking.java, Transaction.java, TurnstileEntry.java
      service/
        ParkSystem.java, Pricing.java, ParkExtras.java, ReportService.java, DataStore.java
      ui/
        Main.java
    resources/
      mikayan/
        main.fxml
        base.css, light.css, dark.css
        park.png
README.md
Screenshots/
```

| Package | Responsibility |
|---|---|
| `model` | Defines tickets, rides, visitors, bookings, transactions, and entry log records. |
| `service` | Processes ticketing and park operations, quotes prices, builds reports, and saves or loads records. |
| `mikayan` | Starts the JavaFX application. |
| `mikayan.ui` | Connects JavaFX controls to the park services and displays booking, operations, and reporting screens. |
| `ui` | Contains the console entry point and input checking. |

## Team Members and Roles

| Team Member | Role and Responsibilities |
|---|---|
| [Cris Benjamin G. Landa] | Project Leader — Coordinates team activities and monitors project completion. |
| [Samuel John D. Retiro] | Develops the ticket classes `Ticket`, `StandardTicket`, `VIPTicket`, and `SeasonPass`. |
| [Alvin John N. Cabilando] | Develops the `ParkSystem` purchase, wallet, queue, and access functions. |
| [Angelica B. Marasigan] | Develops the interface, input handling, and program flow, and helps integrate the classes. |
| [Ashley A. Arceo] | Tests and debugs the system and prepares the documentation, screenshots, and presentation. |

## OOP Concepts Demonstrated

#### 1. Abstraction

The abstract classes `Ticket` and `Attraction` define common behavior. The `Scanable` interface defines the operations a scannable ticket provides. Each concrete ticket class supplies its own access and date rules.

```java
public interface Scanable {
    boolean scan();
    String getScanCode();
}
```

The abstract `Ticket` class declares these methods.

```java
public abstract double calculatePrice();
public abstract boolean validateAccess(Ride ride);
public abstract boolean isValidOn(LocalDate date);
```

#### 2. Encapsulation

`Visitor` keeps its wallet balance private. Callers read it through `getWalletBalance()` and use `addFunds()` or `deductFunds()` to change it. These methods validate amounts and prevent overdrawing the balance. `Ride` protects its queue counters, and `Transaction` records are immutable.

```java
private double walletBalance;

public double getWalletBalance() {
    return walletBalance;
}
```

#### 3. Inheritance

`StandardTicket`, `VIPTicket`, and `SeasonPass` extend `Ticket` and share fields such as the ticket ID and owner. `Ride` extends `Attraction` and adds age limits, height limits, and queue capacity.

```text
Ticket
├── StandardTicket
├── VIPTicket
└── SeasonPass

Attraction
└── Ride
```

#### 4. Polymorphism

`ParkSystem` handles tickets through the `Ticket` type. Java executes the implementation for the actual object. Both `StandardTicket` and `VIPTicket` implement `validateAccess()`, with different behavior on a VIP-only ride.

```java
Ticket ticket = park.getTicket(ticketId);
Ride ride = park.getRide(rideNumber);
boolean allowed = ticket.validateAccess(ride);
```

#### 5. Classes and Objects

A class defines the information and operations for a kind of object. The following example creates a visitor, a ticket, and a ride using the project’s constructors.

```java
Visitor visitor = new Visitor("V-001", "Demo Guest", 24, 168);
Ticket ticket = new StandardTicket("T-0001", visitor, LocalDate.now());
Ride ride = new Ride("Roller Coaster", 130, 200, 10, 24, false);
```

#### 6. Methods

The JavaFX controls call methods in `ParkSystem` to process operations. For example, the second argument to `book()` is the pass choice, with `2` selecting VIP.

```java
Visitor visitor = park.registerVisitor(name, age, height);
park.topUp(visitor.getVisitorId(), amount);
Ticket ticket = park.book(visitor.getVisitorId(), 2, visitDate, "STUDENT10", true, false);
park.joinQueue(ticket.getTicketId(), rideNumber);
```

#### 7. Exception Handling

The service layer throws descriptive exceptions when input or park rules prevent an operation. The JavaFX screens use `Ui.perform()` to display the message. The console entry point can display the same service error.

```java
try {
    park.joinQueue(ticketId, rideNumber);
} catch (IllegalArgumentException | IllegalStateException e) {
    System.out.println("Error: " + e.getMessage());
}
```

#### 8. Collections and Data Handling

`ParkSystem` uses `LinkedHashMap` to store visitors and tickets by ID. Transactions, rides, and turnstile entries use lists.

```java
private final Map<String, Visitor> visitors = new LinkedHashMap<>();
private final Map<String, Ticket> tickets = new LinkedHashMap<>();
private final List<Transaction> transactions = new ArrayList<>();
```

## Instructions for Running

### Requirements

- JDK 21
- Apache Maven 3.9 or newer
- A graphical desktop session
- VS Code or a terminal

### Steps

1. Extract the JavaFX desktop ZIP or clone the repository.
2. In VS Code, select **File → Open Folder** and open the folder that directly contains `pom.xml` and `src`.
3. Choose **Terminal → New Terminal**. On Windows, run these commands to check the project folder and Java version.

   ```powershell
   Get-Item .\pom.xml
   mvn -v
   ```

4. Once Maven reports Java 21, start Mikayan.

   ```powershell
   mvn javafx:run
   ```

5. When the application opens, click **☰** to open the menu. Use the switch in the top bar to change themes.

The first run downloads JavaFX and ZXing. On macOS or Linux, use `ls pom.xml` to check the folder.

### Running manually

The console entry point is available after compiling the Maven project.

```sh
mvn package
java -cp target/classes ui.Main
```

When started from the project folder, Mikayan stores `parkdata.ser` beside `pom.xml`. To use an earlier save, close the app and copy the save into that folder before launching. A fresh project creates the save file after the first successful change, such as registering a visitor.

### Quick demo flow

1. Open **Tickets** and register a visitor, for example `V-001`.
2. In **Wallet**, add funds to cover the checkout total.
3. Return to **Tickets**, choose a pass and visit date, then book. The ticket appears with a QR code and ID such as `T-0001`.
4. In **Gate Access**, enter the ticket ID and scan it. Check the visitor’s eligibility for a ride they can use.
5. In **Queues**, join that ride’s queue, board a rider, or change its status.
6. In **Reports**, review sales, the entry log, and ride usage. Search for the purchase to export its CSV receipt.

## Sample Screenshots

The screenshots use sample visitor and transaction records.

#### 1. Main Interface

The navigation drawer provides access to the five screens. The top bar contains the theme switch.

![Mikayan main interface with the navigation drawer open](Screenshots/Main%20Menu.png)

#### 2. Ticket Purchase

Checkout shows the selected date, promo code, add-ons, and the total to be charged to the visitor’s wallet.

![Ticket checkout with a price breakdown and add-ons](Screenshots/Ticket%20Purchase.png)

#### 3. Wallet Top-up

Staff can check available funds and use the ticket ID to manage wristband credits.

![Visitor wallet, top-up form and cashless wristband controls](Screenshots/Wallet%20Top-up.png)

#### 4. Ride Access Validation

The gate scanner displays the entry result. The ride eligibility form checks the selected ride against the ticket and visitor requirements.

![Gate scanner and ride eligibility results](Screenshots/Ride%20Access.png)

#### 5. Queue and Capacity Tracking

The ride cards display status, restrictions, queue size, and estimated wait.

![Live ride board with queue counts, capacity and restrictions](Screenshots/Queue%20Tracking.png)

#### 6. Reports

The Reports screen visualizes attendance, revenue, and pass popularity. The same screen also offers transaction search, receipts, and the original park reports.

![Reports dashboard with revenue and pass popularity charts](Screenshots/Reports.png)

## Known Limitations

#### 1. Desktop Application

The JavaFX version runs in a desktop window. Mikayan’s companion Home Screen web app is a separate project.

#### 2. Shared Local Interface

Ticket staff, ride operators, and management use the same local screens. Visitor registration creates a ticketing record with a name, age, and height.

#### 3. Simulated Payment Processing

Wallet top-ups and wristband spending use simulated credits. Booking prices and wristband amounts are calculated in centavos, and the visitor wallet stores its balance in a `double` field.

#### 4. Local File Storage

A running instance uses one local `parkdata.ser` file. Separate files hold separate visitor, ticket, and queue records.

#### 5. Simplified Queues and Ride Rules

Queues are tracked with counters. Estimated waits assume four riders board every three minutes. Ride restrictions come from the configuration in `ParkSystem`.

## Future Improvements

#### 1. Staff Login and Roles

Add accounts and permissions for ticket staff, ride operators, and management.

#### 2. Shared Database and Backups

Store data in a database so multiple ticket counters and gates can use the same records.

#### 3. Camera and Turnstile Integration

Add a camera-based scanner to the desktop app and integrate check-in with an actual park turnstile.

#### 4. Individual Queue Records

Track which visitor joined a queue, when they arrived, and when they boarded.

#### 5. Online Booking and Payment

Support online purchases and wallet top-ups through a payment provider.

## Project Contributors

Mikayan was developed by [Team name] from Section [Section] as part of the [Course name and code] course.

#### Team Members and Roles

1. **[ALvin John N. Cabilando]**
2. **[Cris Benjamin G. Landa]**
3. **[Angelica B. Marasigan]**
4. **[Ashley A. Arceo]**
5. **[Samuel John D. Retiro]**

See [Team Members and Roles](#team-members-and-roles) for the team’s responsibilities.

#### Acknowledgment

We acknowledge the contributions of every team member in planning, developing, testing, and documenting Mikayan.
