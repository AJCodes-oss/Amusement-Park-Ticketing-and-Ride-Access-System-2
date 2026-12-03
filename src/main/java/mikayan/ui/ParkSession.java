package mikayan.ui;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.function.Supplier;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyLongProperty;
import javafx.beans.property.ReadOnlyLongWrapper;
import javafx.beans.property.ReadOnlyStringProperty;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import model.Visitor;
import service.DataStore;
import service.ParkSystem;
import service.ReportService;

/** Shared UI state and the save lifecycle. All calls run on the JavaFX thread. */
public final class ParkSession {
    final ParkSystem park;
    final ReportService reports;
    final ObservableList<Visitor> visitors;
    final ObjectProperty<Visitor> selectedVisitor = new SimpleObjectProperty<>();
    final StringProperty gateTicketId = new SimpleStringProperty("");
    private final Path dataFile;
    private final ReadOnlyLongWrapper revision = new ReadOnlyLongWrapper();
    private final ReadOnlyStringWrapper saveError = new ReadOnlyStringWrapper("");
    private boolean dirty;
    private LocalDate currentDate = LocalDate.now();

    public ParkSession(Path dataFile) throws IOException {
        this.dataFile = dataFile;
        park = DataStore.loadChecked(dataFile.toString());
        reports = new ReportService(park);
        visitors = FXCollections.observableArrayList(park.getVisitors());
    }

    Visitor register(String name, int age, int height) {
        return change(() -> {
            Visitor visitor = park.registerVisitor(name, age, height);
            visitors.add(visitor);
            selectedVisitor.set(visitor);
            return visitor;
        });
    }

    <T> T change(Supplier<T> action) {
        T result = action.get();
        dirty = true;
        revision.set(revision.get() + 1);
        save();
        return result;
    }

    ReadOnlyLongProperty revisionProperty() {
        return revision.getReadOnlyProperty();
    }

    public void refreshParkDate() {
        LocalDate today = LocalDate.now();
        if (!today.equals(currentDate)) {
            currentDate = today;
            revision.set(revision.get() + 1);
        }
    }

    public ReadOnlyStringProperty saveErrorProperty() {
        return saveError.getReadOnlyProperty();
    }

    public boolean save() {
        if (!dirty) {
            return true;
        }
        try {
            DataStore.save(park, dataFile.toString());
            dirty = false;
            saveError.set("");
            return true;
        } catch (IOException ex) {
            saveError.set("Changes are open in Mikayan but could not be saved to parkdata.ser. "
                    + "Check disk space and folder permissions, then retry. " + ex.getMessage());
            return false;
        }
    }
}
