package com.bank.view;

import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

/**
 * A small reusable pop-up form. When OK is pressed the supplied action runs; if it throws,
 * the message is shown inside the form and the form stays open so the user can fix the input.
 * It contains no business logic: the action it runs is a controller call.
 */
final class FormDialog {
    private final Dialog<ButtonType> dialog = new Dialog<>();
    private final GridPane grid = new GridPane();
    private final Label error = new Label();
    private int row = 0;

    FormDialog(String title, String okText, Runnable onSubmit) {
        dialog.setTitle(title);
        dialog.setHeaderText(title);

        ButtonType ok = new ButtonType(okText, ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(ok, ButtonType.CANCEL);

        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(10, 6, 6, 6));

        error.setStyle("-fx-text-fill: #b00020;");
        error.setWrapText(true);
        error.setMaxWidth(380);

        dialog.getDialogPane().setContent(new VBox(8, grid, error));

        Button okButton = (Button) dialog.getDialogPane().lookupButton(ok);
        okButton.addEventFilter(ActionEvent.ACTION, event -> {
            try {
                onSubmit.run();
                error.setText("");
            } catch (RuntimeException ex) {
                error.setText(ex.getMessage());
                event.consume();   // keep the dialog open
            }
        });
    }

    FormDialog addRow(String labelText, Node field) {
        grid.add(new Label(labelText), 0, row);
        grid.add(field, 1, row);
        row++;
        return this;
    }

    /** @return true if the user pressed OK and the action succeeded. */
    boolean showAndWait() {
        return dialog.showAndWait()
                .filter(b -> b.getButtonData() == ButtonBar.ButtonData.OK_DONE)
                .isPresent();
    }
}
