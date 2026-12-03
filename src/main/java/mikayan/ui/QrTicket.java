package mikayan.ui;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;
import javafx.print.PrinterJob;
import javafx.scene.Scene;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.image.ImageView;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import model.Ticket;

final class QrTicket {
    private static final int SIZE = 216;

    private QrTicket() {}

    static void show(Ticket ticket, Scene owner) {
        BitMatrix matrix;
        try {
            matrix = new QRCodeWriter().encode(ticket.getScanCode(), BarcodeFormat.QR_CODE, SIZE, SIZE);
        } catch (WriterException ex) {
            var alert = new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.WARNING,
                    "Use this ticket ID at the gate: " + ticket.getTicketId());
            alert.initOwner(owner.getWindow());
            alert.setHeaderText("QR image unavailable");
            alert.getDialogPane().getStylesheets().setAll(owner.getStylesheets());
            alert.show();
            return;
        }
        WritableImage image = new WritableImage(SIZE, SIZE);
        BufferedImage png = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                int color = matrix.get(x, y) ? 0xff000000 : 0xffffffff;
                image.getPixelWriter().setArgb(x, y, color);
                png.setRGB(x, y, color);
            }
        }
        Dialog<Void> dialog = new Dialog<>();
        dialog.initOwner(owner.getWindow());
        dialog.setTitle("Mikayan ticket");
        dialog.setHeaderText(ticket.getTicketId() + " · " + ticket.getTypeName());
        dialog.getDialogPane().getStylesheets().setAll(owner.getStylesheets());
        dialog.getDialogPane().getButtonTypes().add(new ButtonType("Close", ButtonBar.ButtonData.CANCEL_CLOSE));
        dialog.getDialogPane().setPrefWidth(310);
        var feedback = Ui.feedback();
        var save = Ui.button("Save QR as PNG", "secondary", () -> {
            FileChooser chooser = new FileChooser();
            chooser.setTitle("Save Mikayan QR ticket");
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PNG image", "*.png"));
            chooser.setInitialFileName("Mikayan-" + ticket.getTicketId() + ".png");
            File file = chooser.showSaveDialog(dialog.getDialogPane().getScene().getWindow());
            if (file != null) {
                Ui.perform(feedback, () -> {
                    try {
                        ImageIO.write(png, "png", file);
                        return Ui.Result.success("QR saved as " + file.getName() + ".");
                    } catch (IOException ex) {
                        throw new IllegalStateException("Could not save the QR image.", ex);
                    }
                });
            }
        });
        var print = Ui.button("Print ticket", "secondary", () -> Ui.perform(feedback, () -> {
            PrinterJob job = PrinterJob.createPrinterJob();
            if (job == null) {
                return new Ui.Result("No printer is available.", false);
            }
            if (!job.showPrintDialog(dialog.getDialogPane().getScene().getWindow())) {
                job.cancelJob();
                return new Ui.Result("", true);
            }
            VBox content = new VBox(10, new javafx.scene.text.Text("Mikayan · " + ticket.getTicketId()),
                    new javafx.scene.text.Text(ticket.getTypeName() + " · " + ticket.getAdmissionDate()),
                    new ImageView(image));
            content.autosize();
            content.layout();
            if (job.printPage(content) && job.endJob()) {
                return Ui.Result.success("Ticket sent to the printer.");
            }
            job.cancelJob();
            return new Ui.Result("The ticket could not be printed.", false);
        }));
        ImageView qr = new ImageView(image);
        qr.setAccessibleText("QR code for " + ticket.getTicketId());
        dialog.getDialogPane().setContent(Ui.column(10,
                Ui.text(ticket.getValidityDescription(), "muted"), qr, save, print, feedback));
        dialog.show();
    }
}
