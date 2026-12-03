package service;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Saves and loads the same serialized ParkSystem used by the console. */
public final class DataStore {
    private DataStore() {
    }

    public static void save(ParkSystem park, String fileName) throws IOException {
        Path target = Path.of(fileName).toAbsolutePath();
        Path temporary = Files.createTempFile(target.getParent(), ".parkdata-", ".tmp");
        try {
            try (ObjectOutputStream out = new ObjectOutputStream(Files.newOutputStream(temporary))) {
                out.writeObject(park);
            }
            try {
                Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    /** Opens an existing save, creates a fresh system only when the file is absent. */
    public static ParkSystem loadChecked(String fileName) throws IOException {
        try (var bytes = Files.newInputStream(Path.of(fileName));
             var in = new ObjectInputStream(bytes)) {
            if (in.readObject() instanceof ParkSystem park) {
                return park;
            }
            throw new IOException("The file does not contain a park system.");
        } catch (NoSuchFileException ex) {
            return new ParkSystem();
        } catch (ClassNotFoundException ex) {
            throw new IOException("The save uses an unavailable class.", ex);
        }
    }

    /** Original console entry point, which starts fresh when the save cannot be read. */
    public static ParkSystem load(String fileName) {
        try {
            return loadChecked(fileName);
        } catch (IOException ex) {
            System.out.println("Could not read saved data (" + ex.getMessage() + "). Starting with a fresh system.");
            return new ParkSystem();
        }
    }
}
