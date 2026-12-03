package mikayan.ui;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;
import javafx.beans.value.ObservableBooleanValue;
import javafx.collections.FXCollections;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TextArea;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import model.SeasonPass;
import model.StandardTicket;
import model.Transaction;
import model.TurnstileEntry;
import model.VIPTicket;

import static service.ReportService.money;

final class ReportsPane extends VBox {
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH);
    private static final DateTimeFormatter MOMENT = DateTimeFormatter.ofPattern("MMM d, yyyy · HH:mm", Locale.ENGLISH);
    private static final List<String> TIERS = List.of(StandardTicket.TYPE_NAME, VIPTicket.TYPE_NAME, SeasonPass.TYPE_NAME);
    private final ParkSession session;

    ReportsPane(ParkSession session, ObservableBooleanValue portrait) {
        super(16);
        setMinWidth(0);
        this.session = session;
        getChildren().setAll(Ui.column(5, Ui.text("Reports", "page-title"),
                Ui.text("Review admissions, sales and transaction history.", "muted")),
                analytics(portrait), history(), originalReports());
    }

    private VBox analytics(ObservableBooleanValue portrait) {
        Label occupancy = Ui.text("", "wallet-display");
        Label attendanceNote = Ui.text("", "muted");
        ProgressBar attendance = new ProgressBar(0);
        attendance.setMaxWidth(Double.MAX_VALUE);
        Label todayRevenue = Ui.text("", "wallet-display");
        CategoryAxis days = new CategoryAxis();
        days.setTickLabelRotation(-35);
        NumberAxis php = new NumberAxis();
        BarChart<String, Number> revenue = new BarChart<>(days, php);
        revenue.setId("revenue-chart");
        revenue.setLegendVisible(false);
        revenue.setAnimated(false);
        revenue.setMinWidth(0);
        revenue.setPrefHeight(228);
        revenue.setCategoryGap(7);
        revenue.setAccessibleText("Net ticket revenue in PHP during the past seven days");
        PieChart tiers = new PieChart();
        tiers.setId("tier-chart");
        tiers.setAnimated(false);
        tiers.setLabelsVisible(false);
        tiers.setMinWidth(0);
        tiers.setPrefHeight(228);
        tiers.setAccessibleText("Tickets issued today by pass tier");
        Label tierCounts = Ui.text("", "muted");
        Runnable update = () -> {
            LocalDate today = LocalDate.now();
            long inside = session.park.occupancy();
            long admitted = session.park.getEntryLog().stream().filter(TurnstileEntry::isGranted)
                    .filter(entry -> entry.getTimestamp().toLocalDate().equals(today))
                    .map(TurnstileEntry::getTicketId).distinct().count();
            occupancy.setText(String.valueOf(inside));
            attendance.setProgress(admitted == 0 ? 0 : inside / (double) admitted);
            attendanceNote.setText(inside + " inside · " + admitted + " admitted today");
            attendance.setAccessibleText(attendanceNote.getText());
            var totals = new java.util.HashMap<LocalDate, Double>();
            for (Transaction tx : session.park.getTransactions()) {
                if (tx.getType() == Transaction.Type.TICKET_PURCHASE || tx.getType() == Transaction.Type.REFUND) {
                    double value = tx.getType() == Transaction.Type.REFUND ? -tx.getAmount() : tx.getAmount();
                    totals.merge(tx.getTimestamp().toLocalDate(), value, Double::sum);
                }
            }
            todayRevenue.setText(money(totals.getOrDefault(today, 0.0)));
            var series = new XYChart.Series<String, Number>();
            for (int ago = 6; ago >= 0; ago--) {
                LocalDate date = today.minusDays(ago);
                series.getData().add(new XYChart.Data<>(date.format(DAY), totals.getOrDefault(date, 0.0)));
            }
            revenue.getData().clear();
            revenue.getData().add(series);
            var sold = new java.util.HashMap<String, Long>();
            for (var ticket : session.park.getTickets()) {
                if (!ticket.isCancelled() && ticket.getPurchaseDate().equals(today)) {
                    sold.merge(ticket.getTypeName(), 1L, Long::sum);
                }
            }
            tiers.getData().setAll(TIERS.stream().filter(tier -> sold.containsKey(tier))
                    .map(tier -> new PieChart.Data(tier, sold.get(tier))).toList());
            tierCounts.setText(sold.isEmpty() ? "No active tickets sold today." : String.join(" · ", TIERS.stream()
                    .map(tier -> tier + " " + sold.getOrDefault(tier, 0L)).toList()));
        };
        session.revisionProperty().addListener(obs -> update.run());
        update.run();
        return Ui.column(14,
                new AdaptiveGrid(portrait, 2, 240,
                        Ui.card("Current park occupancy", occupancy, attendance, attendanceNote),
                        Ui.card("Today’s net ticket revenue", todayRevenue, Ui.text("Sales less refunds, including add-ons", "muted"))),
                new AdaptiveGrid(portrait, 2, 340, Ui.card("Seven-day net revenue (PHP)", revenue),
                        Ui.card("Today’s popular passes", tiers, tierCounts)));
    }

    private VBox history() {
        var search = Ui.input("Search ID, name, pass or transaction type");
        search.setId("transaction-search");
        ListView<Transaction> results = new ListView<>();
        results.setId("transaction-history");
        results.setPrefHeight(268);
        results.setMinWidth(0);
        results.setPlaceholder(Ui.text("No matching transactions.", "muted"));
        results.setAccessibleText("Matching transactions");
        results.setCellFactory(list -> new ListCell<>() {
            private final Label title = Ui.text("", "field-label");
            private final Label detail = Ui.text("", "muted");
            private final VBox content = Ui.column(4, title, detail);
            {
                setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
                content.prefWidthProperty().bind(widthProperty().subtract(22));
            }

            @Override
            protected void updateItem(Transaction tx, boolean empty) {
                super.updateItem(tx, empty);
                if (empty || tx == null) {
                    setGraphic(null);
                } else {
                    title.setText(tx.getTransactionId() + " · " + typeName(tx) + " · " + money(tx.getAmount()));
                    detail.setText(owner(tx) + " · " + tx.getReference() + " · " + tx.getTimestamp().format(MOMENT));
                    setGraphic(content);
                }
            }
        });
        Label feedback = Ui.feedback();
        var export = Ui.button("Export selected receipt (CSV)", "primary", () -> {
            Transaction selected = results.getSelectionModel().getSelectedItem();
            if (selected == null) {
                return;
            }
            FileChooser chooser = new FileChooser();
            chooser.setTitle("Save Mikayan receipt");
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV spreadsheet", "*.csv"));
            chooser.setInitialFileName("Mikayan-" + selected.getTransactionId() + ".csv");
            var file = chooser.showSaveDialog(getScene().getWindow());
            if (file != null) {
                Ui.perform(feedback, () -> {
                    try {
                        Receipts.export(session.park, selected, file.toPath());
                        return Ui.Result.success("Receipt saved as " + file.getName() + ".");
                    } catch (IOException ex) {
                        throw new IllegalStateException("Could not save the receipt.", ex);
                    }
                });
            }
        });
        export.setId("export-receipt");
        export.disableProperty().bind(results.getSelectionModel().selectedItemProperty().isNull());
        Runnable filter = () -> {
            String term = search.getText().strip().toLowerCase(Locale.ROOT);
            results.getItems().setAll(session.park.getTransactions().reversed().stream()
                    .filter(tx -> matches(tx, term)).toList());
        };
        search.textProperty().addListener(obs -> filter.run());
        session.revisionProperty().addListener(obs -> filter.run());
        filter.run();
        return Ui.card("Receipts and transaction history", Ui.field("Search transactions", search),
                results, export, feedback);
    }

    private boolean matches(Transaction tx, String term) {
        String pass = tx.getType() == Transaction.Type.TICKET_PURCHASE
                ? session.park.getTicket(tx.getReference()).getTypeName() : "";
        return String.join(" ", tx.getTransactionId(), tx.getVisitorId(), tx.getReference(), owner(tx),
                typeName(tx), pass).toLowerCase(Locale.ROOT).contains(term);
    }

    private String owner(Transaction tx) {
        return session.park.getVisitor(tx.getVisitorId()).getName();
    }

    private static String typeName(Transaction tx) {
        return switch (tx.getType()) {
            case TICKET_PURCHASE -> "Ticket purchase";
            case TOP_UP -> "Wallet top-up";
            case REFUND -> "Ticket refund";
            case WRISTBAND_LOAD -> "Wristband load";
            case WRISTBAND_CHARGE -> "Wristband purchase";
            case WRISTBAND_RETURN -> "Wristband balance returned";
        };
    }

    private VBox originalReports() {
        record Report(String title, Supplier<String> contents) {}
        var selector = Ui.<Report>picker("Choose a report", Report::title);
        selector.setId("report-type");
        selector.setItems(FXCollections.observableArrayList(
                new Report("Daily sales", session.reports::dailySalesReport),
                new Report("Turnstile entry log", session.reports::entryLogReport),
                new Report("Ride usage", session.reports::rideUsageReport)));
        selector.getSelectionModel().selectFirst();
        TextArea output = new TextArea();
        output.setId("report-output");
        output.setAccessibleText("Report contents");
        output.getStyleClass().add("report-output");
        output.setMinWidth(0);
        output.setWrapText(true);
        output.setEditable(false);
        output.setPrefRowCount(12);
        Runnable refresh = () -> {
            output.setText(selector.getValue() == null ? "" : selector.getValue().contents().get());
            output.positionCaret(0);
        };
        selector.valueProperty().addListener(obs -> refresh.run());
        session.revisionProperty().addListener(obs -> refresh.run());
        refresh.run();
        return Ui.card("Park reports", Ui.field("Report", selector), output);
    }
}
