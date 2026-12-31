package com.beadweaver.view;

import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.TextArea;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.VBox;

public final class DetailsDialog {
    private DetailsDialog() {}

    public static void show(String text) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("BeadWeaver — Component Details");
        dialog.setHeaderText("Components used in this project");

        TextArea ta = new TextArea(text);
        ta.setEditable(false);
        ta.setWrapText(false);
        ta.setPrefColumnCount(72);
        ta.setPrefRowCount(28);
        ta.setStyle("-fx-font-family: 'Consolas', 'Courier New', monospace; -fx-font-size: 12px;");

        Button copyBtn = new Button("Copy to clipboard");
        copyBtn.setOnAction(e -> {
            Clipboard cb = Clipboard.getSystemClipboard();
            ClipboardContent cc = new ClipboardContent();
            cc.putString(text);
            cb.setContent(cc);
            copyBtn.setText("Copied ✓");
        });

        VBox box = new VBox(8, ta, copyBtn);
        box.setPadding(new Insets(10));

        dialog.getDialogPane().setContent(box);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.getDialogPane().setPrefSize(720, 560);
        dialog.showAndWait();
    }
}