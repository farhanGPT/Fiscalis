package com.fiscalis.ui.components;

import com.fiscalis.document.PdfFile;
import com.fiscalis.util.Result;
import javafx.print.PrinterJob;
import javafx.scene.Node;
import javafx.stage.FileChooser;
import javafx.stage.Window;

import java.io.File;
import java.io.IOException;

/**
 * Saves a generated PDF where the user chooses, and prints a node.
 * -Dfiscalis.pdfDir=<folder> skips the dialog (used by the UI test driver).
 */
public final class PdfSaver {

    private PdfSaver() { }

    public static void save(Result<PdfFile> result, Node owner) {
        if (!result.isOk()) {
            Toast.show(result.getMessage(), Variant.DANGER);
            return;
        }
        PdfFile pdf = result.getValue();
        File target;
        String fixedDir = System.getProperty("fiscalis.pdfDir");
        if (fixedDir != null) {
            target = new File(fixedDir, pdf.getSuggestedName());
        } else {
            FileChooser chooser = new FileChooser();
            chooser.setTitle("Save PDF");
            chooser.setInitialFileName(pdf.getSuggestedName());
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF files", "*.pdf"));
            Window window = owner.getScene() == null ? null : owner.getScene().getWindow();
            target = chooser.showSaveDialog(window);
            if (target == null) {
                return;     // user cancelled
            }
        }
        try {
            pdf.writeTo(target);
            Toast.show("Saved " + target.getName(), Variant.SUCCESS);
        } catch (IOException e) {
            Toast.show("Could not save the PDF: " + e.getMessage(), Variant.DANGER);
        }
    }

    public static void print(Node node) {
        PrinterJob job = PrinterJob.createPrinterJob();
        if (job == null) {
            Toast.show("No printer is available. Save as PDF instead.", Variant.WARNING);
            return;
        }
        Window window = node.getScene() == null ? null : node.getScene().getWindow();
        if (job.showPrintDialog(window) && job.printPage(node)) {
            job.endJob();
            Toast.show("Sent to printer", Variant.SUCCESS);
        }
    }
}
