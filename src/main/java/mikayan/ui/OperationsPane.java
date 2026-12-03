package mikayan.ui;

import javafx.beans.value.ObservableBooleanValue;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TextField;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import model.Ride;
import model.RideStatus;
import model.Ticket;
import model.Visitor;
import service.Pricing;

import static service.ReportService.money;

final class OperationsPane {
    private final ParkSession session;
    private final ObservableBooleanValue portrait;

    OperationsPane(ParkSession session, ObservableBooleanValue portrait) {
        this.session = session;
        this.portrait = portrait;
    }

    VBox wallet() {
        ComboBox<Visitor> visitor = Ui.visitorPicker(session);
        visitor.setId("wallet-visitor");
        Label balance = Ui.text("", "wallet-display");
        Label owner = Ui.text("", "muted");
        TextField amount = Ui.input("e.g. 1000.00");
        amount.setId("top-up-amount");
        Label feedback = Ui.feedback();

        Runnable refresh = () -> {
            Visitor chosen = session.selectedVisitor.get();
            balance.setText(chosen == null ? "—" : money(chosen.getWalletBalance()));
            owner.setText(chosen == null ? "Choose a visitor to check their balance."
                    : chosen.getName() + " · " + chosen.getVisitorId());
        };
        session.selectedVisitor.addListener((obs, before, after) -> {
            feedback.setText("");
            amount.clear();
            refresh.run();
        });
        session.revisionProperty().addListener(obs -> refresh.run());
        refresh.run();

        Button topUp = Ui.button("Add funds", "primary", () -> Ui.perform(feedback, () -> {
            Visitor chosen = session.selectedVisitor.get();
            double value = walletAmount(amount);
            if (!Double.isFinite(chosen.getWalletBalance() + value)) {
                throw new IllegalArgumentException("This amount is too large for the visitor’s wallet.");
            }
            session.change(() -> {
                session.park.topUp(chosen.getVisitorId(), value);
                return null;
            });
            amount.clear();
            return Ui.Result.success(money(value) + " added to " + chosen.getName() + "’s wallet.");
        }));
        topUp.setId("add-funds");
        topUp.disableProperty().bind(session.selectedVisitor.isNull());
        VBox account = Ui.card("Visitor wallet", Ui.field("Visitor", visitor), balance, owner);
        VBox funds = Ui.card("Top up", Ui.field("Amount (PHP)", amount), topUp, feedback);
        return Ui.page("Wallet", "Check balances and add funds for ticket purchases.",
                new AdaptiveGrid(portrait, 2, 300, account, funds), wristbands());
    }

    private VBox wristbands() {
        TextField id = ticketInput("wristband-id");
        TextField amount = Ui.input("e.g. 250.00");
        amount.setId("wristband-amount");
        ComboBox<String> category = Ui.picker("Select a purchase category", value -> value);
        category.getItems().setAll("Food", "Arcade");
        category.setId("wristband-category");
        Label feedback = Ui.feedback();
        Label balance = Ui.text("", "wallet-display");
        Runnable refresh = () -> {
            try {
                balance.setText(money(session.park.wristbandBalance(id.getText()) / 100.0));
            } catch (IllegalArgumentException ex) {
                balance.setText("—");
            }
        };
        id.textProperty().addListener(obs -> {
            feedback.setText("");
            refresh.run();
        });
        session.revisionProperty().addListener(obs -> refresh.run());
        refresh.run();

        Button load = Ui.button("Load from visitor wallet", "primary", () -> Ui.perform(feedback, () -> {
            String ticketId = Ui.required(id, "Enter the ticket ID.");
            long cents = Pricing.creditAmount(Ui.required(amount, "Enter an amount."));
            session.change(() -> {
                session.park.loadWristband(ticketId, cents);
                return null;
            });
            amount.clear();
            return Ui.Result.success(money(cents / 100.0) + " loaded onto the wristband.");
        }));
        load.setId("load-wristband");
        Button charge = Ui.button("Record purchase", "secondary", () -> Ui.perform(feedback, () -> {
            String ticketId = Ui.required(id, "Enter the ticket ID.");
            long cents = Pricing.creditAmount(Ui.required(amount, "Enter an amount."));
            String purchase = category.getValue();
            if (purchase == null) {
                throw new IllegalArgumentException("Choose Food or Arcade.");
            }
            session.change(() -> {
                session.park.chargeWristband(ticketId, cents, purchase);
                return null;
            });
            amount.clear();
            return Ui.Result.success(purchase + " purchase recorded · " + money(cents / 100.0) + ".");
        }));
        charge.setId("charge-wristband");
        var actions = new javafx.scene.layout.FlowPane(8, 8, load, charge);
        return Ui.card("Cashless wristband", Ui.field("Wristband or ticket ID", id), balance,
                new AdaptiveGrid(portrait, 2, 230, Ui.field("Amount (PHP)", amount),
                        Ui.field("Purchase category", category)), actions, feedback);
    }

    VBox gate() {
        TextField scanId = ticketInput("turnstile-ticket");
        Label scanFeedback = Ui.feedback();
        Button scan = Ui.button("Scan ticket", "primary", () -> Ui.perform(scanFeedback, () -> {
            String id = Ui.required(scanId, "Enter the ticket ID.");
            Ticket ticket = session.park.getTicket(id);
            var result = session.change(() -> session.park.checkIn(id));
            return switch (result) {
                case GRANTED -> Ui.Result.success("Granted · " + ticket.getOwner().getName()
                        + ". " + ticket.getTicketId() + " marked Used today.");
                case USED -> new Ui.Result("Denied · " + ticket.getTicketId() + " was already used today.", false);
                case INVALID -> new Ui.Result("Denied · " + ticket.getTicketId()
                        + " is cancelled or invalid today.", false);
            };
        }));
        scan.setId("scan-ticket");
        scanId.setOnAction(event -> scan.fire());
        Button exit = Ui.button("Check out", "secondary", () -> Ui.perform(scanFeedback, () -> {
            String id = Ui.required(scanId, "Enter the ticket ID.");
            session.change(() -> {
                session.park.checkOut(id);
                return null;
            });
            return Ui.Result.success(id + " checked out.");
        }));
        exit.setId("check-out");
        var scanActions = new javafx.scene.layout.FlowPane(8, 8, scan, exit);

        TextField checkId = ticketInput("access-ticket");
        ComboBox<Integer> ride = ridePicker("access-ride");
        Label checkFeedback = Ui.feedback();
        Button check = Ui.button("Check access", "primary", () -> Ui.perform(checkFeedback, () -> {
            Ticket ticket = session.park.getTicket(Ui.required(checkId, "Enter the ticket ID."));
            Ride selected = session.park.getRide(rideNumber(ride));
            boolean granted = ticket.validateAccess(selected);
            Visitor owner = ticket.getOwner();
            String details = owner.getName() + " · " + owner.getAge() + " years · " + owner.getHeight() + " cm"
                    + "\n" + selected.getName() + " · " + selected.describe();
            if (granted) {
                String priority = ticket.hasPriorityAccess() ? " · VIP priority lane" : "";
                return Ui.Result.success("Access granted for " + selected.getName() + priority + ".\n" + details);
            }
            return new Ui.Result("Access denied. " + ticket.getLastDenialReason() + "\n" + details, false);
        }));
        check.setId("check-access");
        session.gateTicketId.addListener(obs -> {
            scanFeedback.setText("");
            checkFeedback.setText("");
        });

        return Ui.page("Gate Access", "Scan a QR ticket or enter its ID, then check ride eligibility.",
                new AdaptiveGrid(portrait, 2, 300,
                        Ui.card("Gate scanner", Ui.field("QR scan or ticket ID", scanId), scanActions, scanFeedback),
                        Ui.card("Ride eligibility", Ui.field("Ticket ID", checkId), Ui.field("Ride", ride),
                                check, checkFeedback)));
    }

    VBox queues() {
        TextField id = ticketInput("queue-ticket");
        ComboBox<Integer> selectedRide = ridePicker("queue-ride");
        Label joinFeedback = Ui.feedback();
        Button join = Ui.button("Join queue", "primary", () -> Ui.perform(joinFeedback, () -> {
            String ticketId = Ui.required(id, "Enter the ticket ID.");
            int number = rideNumber(selectedRide);
            Ride ride = session.park.getRide(number);
            Ticket ticket = session.park.getTicket(ticketId);
            return session.change(() -> {
                session.park.joinQueue(ticketId, number);
                String lane = ticket.hasPriorityAccess() ? " Priority lane." : "";
                return Ui.Result.success(ticket.getOwner().getName() + " joined " + ride.getName()
                        + " · " + ride.getQueueCount() + " / " + ride.getCapacity() + " in queue." + lane);
            });
        }));
        join.setId("join-queue");

        ComboBox<Integer> operatedRide = ridePicker("operator-ride");
        ComboBox<RideStatus> status = Ui.picker("Select a status", OperationsPane::statusName);
        status.setId("ride-status");
        status.getItems().setAll(RideStatus.values());
        Label operatorFeedback = Ui.feedback();
        Button release = Ui.button("Board next visitor", "secondary", () -> Ui.perform(operatorFeedback, () -> {
            int number = rideNumber(operatedRide);
            return session.change(() -> {
                session.park.releaseNextFromQueue(number);
                return Ui.Result.success("One visitor boarded " + session.park.getRide(number).getName() + ".");
            });
        }));
        release.setId("board-next");
        Button update = Ui.button("Update ride status", "secondary", () -> Ui.perform(operatorFeedback, () -> {
            int number = rideNumber(operatedRide);
            RideStatus chosen = status.getValue();
            if (chosen == null) {
                throw new IllegalArgumentException("Select a ride status first.");
            }
            return session.change(() -> {
                session.park.setRideStatus(number, chosen);
                String cleared = chosen == RideStatus.OPEN ? "" : " The queue was cleared.";
                return Ui.Result.success(session.park.getRide(number).getName() + " is now "
                        + statusName(chosen).toLowerCase(java.util.Locale.ROOT) + "." + cleared);
            });
        }));
        update.setId("update-ride");
        operatedRide.valueProperty().addListener(obs -> {
            Integer number = operatedRide.getValue();
            status.setValue(number == null ? null : session.park.getRide(number).getStatus());
            operatorFeedback.setText("");
        });

        Region[] rides = session.park.getRides().stream().map(this::rideCard).toArray(Region[]::new);
        VBox live = Ui.column(10, Ui.text("Live ride board", "section-title"),
                new AdaptiveGrid(portrait, 3, 218, rides));
        VBox controls = Ui.card("Ride operations", Ui.field("Ride", operatedRide), release,
                Ui.field("New status", status), update, operatorFeedback);
        VBox admission = Ui.card("Add to a queue", Ui.field("Ticket ID", id),
                Ui.field("Ride", selectedRide), join, joinFeedback);
        return Ui.page("Queues", "Track capacity, admit riders and update ride availability.", live,
                new AdaptiveGrid(portrait, 2, 300, admission, controls));
    }

    private VBox rideCard(Ride ride) {
        Label status = Ui.text("", "ride-status");
        Label queue = Ui.text("", "field-label");
        Label wait = Ui.text("", "muted");
        ProgressBar capacity = new ProgressBar();
        capacity.setMaxWidth(Double.MAX_VALUE);
        String limits = ride.getMinHeight() + "–" + ride.getMaxHeight() + " cm · Ages "
                + ride.getMinAge() + "+" + (ride.isVipOnly() ? " · VIP only" : "");
        Runnable refresh = () -> {
            status.setText(statusName(ride.getStatus()));
            status.getStyleClass().removeAll("status-open", "status-closed");
            status.getStyleClass().add(ride.isOpen() ? "status-open" : "status-closed");
            queue.setText(ride.getQueueCount() + " / " + ride.getCapacity() + " in queue");
            capacity.setProgress(ride.getQueueCount() / (double) ride.getCapacity());
            int minutes = (int) Math.ceil(ride.getQueueCount() / 4.0) * 3;
            wait.setText(ride.isOpen() ? "Estimated wait · " + minutes + " min" : "Queue unavailable");
            capacity.setAccessibleText(ride.getName() + " queue capacity");
        };
        session.revisionProperty().addListener(obs -> refresh.run());
        refresh.run();
        return Ui.card(ride.getName(), status, Ui.text(limits, "muted"), capacity, queue, wait);
    }

    private TextField ticketInput(String id) {
        TextField input = Ui.input("e.g. T-0001");
        input.setId(id);
        input.textProperty().bindBidirectional(session.gateTicketId);
        return input;
    }

    private ComboBox<Integer> ridePicker(String id) {
        ComboBox<Integer> picker = Ui.picker("Select a ride", number -> session.park.getRide(number).getName());
        picker.setId(id);
        for (int i = 1; i <= session.park.getRides().size(); i++) {
            picker.getItems().add(i);
        }
        return picker;
    }

    private static int rideNumber(ComboBox<Integer> picker) {
        Integer number = picker.getValue();
        if (number == null) {
            picker.requestFocus();
            throw new IllegalArgumentException("Select a ride first.");
        }
        return number;
    }

    private static double walletAmount(TextField input) {
        String value = Ui.required(input, "Enter an amount in PHP.");
        try {
            return Pricing.creditAmount(value) / 100.0;
        } catch (IllegalArgumentException ex) {
            input.requestFocus();
            throw ex;
        }
    }

    private static String statusName(RideStatus status) {
        return switch (status) {
            case OPEN -> "Open";
            case CLOSED -> "Closed";
            case MAINTENANCE -> "Maintenance";
        };
    }
}
