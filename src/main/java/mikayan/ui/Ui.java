package mikayan.ui;

import java.util.function.Function;
import java.util.function.Supplier;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;
import model.Visitor;

final class Ui {
    private Ui() {
    }

    static VBox column(double spacing, Node... children) {
        VBox box = new VBox(spacing, children);
        box.setMinWidth(0);
        return box;
    }

    static VBox page(String title, String description, Node... children) {
        VBox page = column(16, column(5, text(title, "page-title"), text(description, "muted")));
        page.getChildren().addAll(children);
        return page;
    }

    static VBox card(String title, Node... children) {
        VBox box = column(12, text(title, "card-title"));
        box.getStyleClass().add("surface");
        box.getChildren().addAll(children);
        return box;
    }

    static Label text(String value, String style) {
        Label label = new Label(value);
        label.getStyleClass().add(style);
        label.setWrapText(true);
        label.setMinWidth(0);
        return label;
    }

    static VBox field(String caption, Node control) {
        Label label = text(caption, "field-label");
        label.setLabelFor(control);
        control.setAccessibleText(caption);
        return column(5, label, control);
    }

    static TextField input(String placeholder) {
        TextField input = new TextField();
        input.setPromptText(placeholder);
        input.setMinWidth(0);
        input.setMaxWidth(Double.MAX_VALUE);
        return input;
    }

    static Button button(String title, String style, Runnable action) {
        Button button = new Button(title);
        button.getStyleClass().add(style);
        button.setWrapText(true);
        button.setMinWidth(0);
        button.setOnAction(event -> action.run());
        Motion.button(button);
        return button;
    }

    static <T> ComboBox<T> picker(String prompt, Function<T, String> label) {
        ComboBox<T> box = new ComboBox<>();
        box.setPromptText(prompt);
        box.setMinWidth(0);
        box.setMaxWidth(Double.MAX_VALUE);
        box.setConverter(new StringConverter<>() {
            @Override
            public String toString(T item) {
                return item == null ? "" : label.apply(item);
            }

            @Override
            public T fromString(String text) {
                throw new UnsupportedOperationException("This picker is read-only.");
            }
        });
        return box;
    }

    static ComboBox<Visitor> visitorPicker(ParkSession session) {
        ComboBox<Visitor> box = picker("Select a visitor",
                visitor -> visitor.getVisitorId() + " · " + visitor.getName());
        box.setItems(session.visitors);
        box.valueProperty().bindBidirectional(session.selectedVisitor);
        return box;
    }

    static Label feedback() {
        Label label = text("", "feedback");
        label.setMaxWidth(Double.MAX_VALUE);
        label.visibleProperty().bind(label.textProperty().isNotEmpty());
        label.managedProperty().bind(label.visibleProperty());
        return label;
    }

    static void perform(Label feedback, Supplier<Result> action) {
        Result result;
        try {
            result = action.get();
        } catch (IllegalArgumentException | IllegalStateException ex) {
            result = new Result(ex.getMessage(), false);
        }
        feedback.getStyleClass().removeAll("feedback-error", "feedback-success");
        feedback.getStyleClass().add(result.success() ? "feedback-success" : "feedback-error");
        feedback.setText(result.message());
    }

    static String required(TextField input, String message) {
        String value = input.getText().strip();
        if (value.isEmpty()) {
            input.requestFocus();
            throw new IllegalArgumentException(message);
        }
        return value;
    }

    static int wholeNumber(TextField input, String name) {
        String value = required(input, "Enter " + name.toLowerCase(java.util.Locale.ROOT) + ".");
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException ex) {
            input.requestFocus();
            throw new IllegalArgumentException(name + " must be a whole number.");
        }
    }

    record Result(String message, boolean success) {
        static Result success(String message) {
            return new Result(message, true);
        }
    }
}
