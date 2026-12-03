package mikayan.ui;

import javafx.beans.value.ObservableBooleanValue;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;

/** Keeps the same controls mounted while their grid positions change. */
final class AdaptiveGrid extends GridPane {
    private static final double GAP = 14;
    private final ObservableBooleanValue portrait;
    private final int maxColumns;
    private final double minimumColumnWidth;
    private int columns;

    AdaptiveGrid(ObservableBooleanValue portrait, int maxColumns,
                 double minimumColumnWidth, Region... cards) {
        this.portrait = portrait;
        this.maxColumns = maxColumns;
        this.minimumColumnWidth = minimumColumnWidth;
        setMinWidth(0);
        setHgap(GAP);
        setVgap(GAP);
        for (Region card : cards) {
            card.setMinWidth(0);
            card.setMaxWidth(Double.MAX_VALUE);
            GridPane.setHgrow(card, Priority.ALWAYS);
            getChildren().add(card);
        }
        widthProperty().addListener((observable, before, after) -> reflow());
        portrait.addListener((observable, before, after) -> reflow());
        reflow();
    }

    private void reflow() {
        int fit = (int) ((getWidth() + GAP) / (minimumColumnWidth + GAP));
        int wanted = portrait.get() ? 1 : Math.clamp(fit, 1, maxColumns);
        if (wanted == columns) {
            return;
        }
        columns = wanted;
        getColumnConstraints().clear();
        for (int column = 0; column < columns; column++) {
            ColumnConstraints constraint = new ColumnConstraints();
            constraint.setPercentWidth(100.0 / columns);
            getColumnConstraints().add(constraint);
        }
        for (int i = 0; i < getChildren().size(); i++) {
            GridPane.setColumnIndex(getChildren().get(i), i % columns);
            GridPane.setRowIndex(getChildren().get(i), i / columns);
        }
    }
}
