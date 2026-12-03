package mikayan.ui;

import java.time.LocalDate;
import javafx.beans.binding.Bindings;
import javafx.beans.value.ObservableBooleanValue;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.CheckBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;
import model.Booking;
import model.SeasonPass;
import model.StandardTicket;
import model.Ticket;
import model.VIPTicket;
import model.Visitor;
import service.Pricing;

import static service.ReportService.money;

final class TicketPane extends VBox {
    private enum Pass {
        STANDARD(1, StandardTicket.TYPE_NAME, StandardTicket.PRICE, "1 day · Regular rides", "◇", "standard"),
        VIP(2, VIPTicket.TYPE_NAME, VIPTicket.PRICE, "1 day · VIP rides\nPriority lane", "✦", "vip"),
        SEASON(3, SeasonPass.TYPE_NAME, SeasonPass.PRICE,
                SeasonPass.DURATION_DAYS + " days · Regular rides", "↻", "season");

        final int choice;
        final String title;
        final double price;
        final String description;
        final String symbol;
        final String style;

        Pass(int choice, String title, double price, String description, String symbol, String style) {
            this.choice = choice;
            this.title = title;
            this.price = price;
            this.description = description;
            this.symbol = symbol;
            this.style = style;
        }
    }

    private final ParkSession session;
    private final Runnable showGate;
    private final ToggleGroup passes = new ToggleGroup();

    TicketPane(ParkSession session, ObservableBooleanValue portrait, Runnable showWallet, Runnable showGate) {
        super(18);
        this.session = session;
        this.showGate = showGate;
        setMinWidth(0);

        AdaptiveGrid options = new AdaptiveGrid(portrait, 3, 202,
                passButton(Pass.STANDARD), passButton(Pass.VIP), passButton(Pass.SEASON));
        options.setId("pass-options");
        getChildren().addAll(hero(),
                Ui.column(10, Ui.text("Choose a pass", "section-title"), options),
                new AdaptiveGrid(portrait, 2, 310, checkout(portrait, showWallet), registration(portrait)),
                ticketHistory());
    }

    private StackPane hero() {
        Region shade = new Region();
        shade.getStyleClass().add("hero-shade");
        VBox copy = Ui.column(4, Ui.text("Park tickets", "hero-title"),
                Ui.text("Choose a pass and book your visit date.", "hero-detail"));
        copy.setAlignment(Pos.CENTER_LEFT);
        copy.getStyleClass().add("hero-copy");
        copy.setMouseTransparent(true);

        StackPane hero = new StackPane();
        hero.getStyleClass().add("hero");
        Image park = new Image(TicketPane.class.getResource("/mikayan/park.png").toExternalForm());
        ImageView photo = new ImageView(park);
        photo.setManaged(false);
        photo.setMouseTransparent(true);
        photo.fitWidthProperty().bind(hero.widthProperty());
        photo.fitHeightProperty().bind(hero.heightProperty());
        photo.viewportProperty().bind(Bindings.createObjectBinding(
                () -> bannerCrop(park, hero.getWidth(), hero.getHeight()),
                hero.widthProperty(), hero.heightProperty()));
        hero.getChildren().setAll(photo, shade, copy);
        Rectangle clip = new Rectangle();
        clip.setArcWidth(40);
        clip.setArcHeight(40);
        clip.widthProperty().bind(hero.widthProperty());
        clip.heightProperty().bind(hero.heightProperty());
        hero.setClip(clip);
        return hero;
    }

    private Rectangle2D bannerCrop(Image image, double width, double height) {
        double ratio = Math.max(1, width) / Math.max(1, height);
        double cropWidth = Math.min(image.getWidth(), image.getHeight() * ratio);
        double cropHeight = Math.min(image.getHeight(), image.getWidth() / ratio);
        return new Rectangle2D((image.getWidth() - cropWidth) * 0.78,
                (image.getHeight() - cropHeight) * 0.57, cropWidth, cropHeight);
    }

    private ToggleButton passButton(Pass pass) {
        Label icon = Ui.text(pass.symbol, "pass-symbol");
        Label title = Ui.text(pass.title, "pass-title");
        Label price = Ui.text("From " + money(pass.price), "pass-price");
        VBox content = Ui.column(7, icon, title, Ui.text(pass.description, "muted"), price);
        ToggleButton button = new ToggleButton();
        button.setId("pass-" + pass.style);
        button.setAccessibleText(pass.title + ", " + pass.description.replace("\n", ", ") + ", " + money(pass.price));
        button.setAlignment(Pos.TOP_LEFT);
        button.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        button.setGraphic(content);
        button.setToggleGroup(passes);
        button.setUserData(pass);
        button.setMaxHeight(Double.MAX_VALUE);
        button.getStyleClass().addAll("pass-card", "pass-" + pass.style);
        button.setSelected(pass == Pass.STANDARD);
        button.setOnAction(event -> button.setSelected(true));
        Motion.button(button);
        return button;
    }

    private VBox checkout(ObservableBooleanValue portrait, Runnable showWallet) {
        ComboBox<Visitor> visitor = Ui.visitorPicker(session);
        visitor.setId("checkout-visitor");
        DatePicker visitDate = new DatePicker(LocalDate.now());
        visitDate.setId("visit-date");
        visitDate.setEditable(false);
        visitDate.setMinWidth(0);
        visitDate.setMaxWidth(Double.MAX_VALUE);
        TextField promo = Ui.input("Optional voucher code");
        promo.setId("promo-code");
        CheckBox meal = new CheckBox("Meal voucher · " + money(Pricing.MEAL / 100.0));
        meal.setId("meal-add-on");
        CheckBox locker = new CheckBox("Locker rental · " + money(Pricing.LOCKER / 100.0));
        locker.setId("locker-add-on");
        Label balance = Ui.text("", "wallet-value");
        Label breakdown = Ui.text("", "muted");
        Label total = Ui.text("", "wallet-value");
        Label feedback = Ui.feedback();

        Button buy = Ui.button("Book ticket", "primary", () -> Ui.perform(feedback, () -> {
            Visitor owner = session.selectedVisitor.get();
            Pass pass = selectedPass();
            Ticket ticket = session.change(() -> session.park.book(owner.getVisitorId(), pass.choice,
                    visitDate.getValue(), promo.getText(), meal.isSelected(), locker.isSelected()));
            session.gateTicketId.set(ticket.getTicketId());
            QrTicket.show(ticket, getScene());
            return Ui.Result.success(ticket.getTypeName() + " " + ticket.getTicketId() + " booked for "
                    + ticket.getAdmissionDate() + ". Wallet balance " + money(owner.getWalletBalance()) + ".");
        }));
        buy.setId("buy-ticket");
        buy.setMaxWidth(Double.MAX_VALUE);
        Button wallet = Ui.button("Open visitor wallet", "text-button", showWallet);
        wallet.disableProperty().bind(session.selectedVisitor.isNull());

        Runnable refresh = () -> {
            Visitor owner = session.selectedVisitor.get();
            balance.setText(owner == null ? "Select or register a visitor." : money(owner.getWalletBalance()));
            Pass pass = selectedPass();
            try {
                Booking quote = Pricing.quote(pass.choice, visitDate.getValue(), promo.getText(),
                        meal.isSelected(), locker.isSelected());
                breakdown.setText(quote.priceBand() + " admission · " + money((quote.base() + quote.surcharge()) / 100.0)
                        + "\nDiscount · " + money(quote.discount() / 100.0)
                        + "\nAdd-ons · " + money((quote.meal() + quote.locker()) / 100.0));
                total.setText("Total · " + money(quote.amountPaid()));
                buy.setDisable(owner == null);
                buy.setText("Book " + pass.title);
            } catch (IllegalArgumentException ex) {
                breakdown.setText(ex.getMessage());
                total.setText("");
                buy.setDisable(true);
            }
        };
        session.selectedVisitor.addListener(obs -> refresh.run());
        session.revisionProperty().addListener(obs -> refresh.run());
        passes.selectedToggleProperty().addListener(obs -> {
            if (selectedPass() != null) {
                feedback.setText("");
                refresh.run();
            }
        });
        for (var input : java.util.List.of(visitDate.valueProperty(), promo.textProperty(),
                meal.selectedProperty(), locker.selectedProperty())) {
            input.addListener(obs -> {
                feedback.setText("");
                refresh.run();
            });
        }
        refresh.run();

        VBox balanceBox = Ui.column(4, Ui.text("Wallet balance", "field-label"), balance);
        balanceBox.getStyleClass().add("balance");
        VBox priceBox = Ui.column(5, breakdown, total);
        priceBox.getStyleClass().add("balance");
        return Ui.card("Book a ticket", Ui.field("Visitor", visitor), balanceBox,
                new AdaptiveGrid(portrait, 2, 168, Ui.field("Visit date", visitDate), Ui.field("Promo code", promo)),
                Ui.column(6, Ui.text("Add-ons", "field-label"), meal, locker),
                priceBox, buy, wallet, feedback);
    }

    private Pass selectedPass() {
        return passes.getSelectedToggle() == null ? null : (Pass) passes.getSelectedToggle().getUserData();
    }

    private VBox registration(ObservableBooleanValue portrait) {
        TextField name = Ui.input("Full name");
        name.setId("registration-name");
        TextField age = Ui.input("1–120");
        age.setId("registration-age");
        TextField height = Ui.input("30–250");
        height.setId("registration-height");
        Label feedback = Ui.feedback();
        Button register = Ui.button("Register visitor", "secondary", () -> Ui.perform(feedback, () -> {
            Visitor visitor = session.register(Ui.required(name, "Enter the visitor’s name."),
                    Ui.wholeNumber(age, "Age"), Ui.wholeNumber(height, "Height"));
            name.clear();
            age.clear();
            height.clear();
            return Ui.Result.success(visitor.getName() + " registered as " + visitor.getVisitorId()
                    + " and selected for checkout.");
        }));
        register.setId("register-visitor");
        register.setMaxWidth(Double.MAX_VALUE);
        AdaptiveGrid measurements = new AdaptiveGrid(portrait, 2, 120,
                Ui.field("Age", age), Ui.field("Height (cm)", height));
        return Ui.card("Register a visitor", Ui.field("Name", name), measurements, register, feedback);
    }

    private VBox ticketHistory() {
        Label summary = Ui.text("", "muted");
        Label feedback = Ui.feedback();
        VBox list = Ui.column(10);
        Runnable refresh = () -> {
            list.getChildren().clear();
            Visitor owner = session.selectedVisitor.get();
            if (owner == null) {
                summary.setText("Select a visitor to view their tickets.");
                return;
            }
            var tickets = session.park.getTicketsOf(owner.getVisitorId());
            summary.setText(owner.getName() + " · " + owner.getAge() + " years · " + owner.getHeight() + " cm · "
                    + (tickets.size() == 1 ? "1 ticket" : tickets.size() + " tickets"));
            for (Ticket ticket : tickets.reversed()) {
                list.getChildren().add(ticketRow(ticket, feedback));
            }
        };
        session.selectedVisitor.addListener((obs, oldVisitor, newVisitor) -> {
            feedback.setText("");
            refresh.run();
        });
        session.revisionProperty().addListener(obs -> refresh.run());
        refresh.run();
        return Ui.card("Visitor tickets", summary, feedback, list);
    }

    private VBox ticketRow(Ticket ticket, Label feedback) {
        String status = ticket.isCancelled() ? "Cancelled"
                : session.park.isUsedToday(ticket) ? "Used today"
                : ticket.getAdmissionDate().isAfter(LocalDate.now()) ? "Upcoming"
                : ticket.isValidOn(LocalDate.now()) ? "Valid today" : "Expired";
        FlowPane actions = new FlowPane(8, 8);
        Button open = Ui.button("Use at gate", "secondary", () -> {
            session.gateTicketId.set(ticket.getTicketId());
            showGate.run();
        });
        open.setDisable(ticket.isCancelled());
        Button cancel = Ui.button("Cancel and refund", "text-button", () -> Ui.perform(feedback, () -> {
            double refund = session.change(() -> session.park.cancelTicket(ticket.getTicketId()));
            return Ui.Result.success(ticket.getTicketId() + " cancelled. " + money(refund)
                    + " refunded to the visitor’s wallet.");
        }));
        cancel.setDisable(ticket.isCancelled());
        Button code = Ui.button("Show QR ticket", "secondary", () -> QrTicket.show(ticket, getScene()));
        code.setDisable(ticket.isCancelled());
        actions.getChildren().addAll(code, open, cancel);

        VBox row = Ui.column(7, Ui.text(ticket.getTicketId() + " · " + ticket.getTypeName(), "field-label"),
                Ui.text(status + " · " + ticket.getValidityDescription(), "muted"), actions);
        row.getStyleClass().add("ticket-row");
        return row;
    }
}
