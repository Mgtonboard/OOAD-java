package com.bank.view;

import com.bank.controller.LoginController;
import com.bank.model.Customer;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

/**
 * Boundary class: the login screen for customers AND the bank administrator.
 * It only shows information and collects input; every decision is made by LoginController.
 */
public class LoginView {
    private final StackPane root = new StackPane();
    private final TextField idField = new TextField();
    private final PasswordField pinField = new PasswordField();
    private final Label message = new Label();

    public LoginView(LoginController controller, Consumer<Customer> onLoginSuccess,
                     Runnable onAdminLogin) {
        Label title = new Label("Ramotswa Bank");
        title.setStyle("-fx-font-size: 28px; -fx-font-weight: bold; -fx-text-fill: #0b3d66;");
        Label subtitle = new Label("Sign in to your accounts");
        subtitle.setStyle("-fx-text-fill: #555555;");

        idField.setPromptText("Customer ID (for example C001)");
        pinField.setPromptText("PIN");

        Button loginButton = new Button("Log in");
        loginButton.setDefaultButton(true);
        loginButton.setMaxWidth(Double.MAX_VALUE);
        loginButton.setStyle("-fx-background-color: #0b3d66; -fx-text-fill: white; -fx-font-weight: bold;");

        Button registerButton = new Button("New customer? Register");
        registerButton.setMaxWidth(Double.MAX_VALUE);

        message.setStyle("-fx-text-fill: #b00020;");
        message.setWrapText(true);

        Label hint = new Label("Sample customers: C001 to C010, PIN 1234\nBank administrator: ID ADMIN");
        hint.setStyle("-fx-text-fill: #888888; -fx-font-size: 11px;");

        loginButton.setOnAction(e -> {
            try {
                if (controller.isAdminId(idField.getText())) {
                    controller.adminLogin(idField.getText(), pinField.getText());
                    pinField.clear();
                    message.setText("");
                    onAdminLogin.run();
                } else {
                    Customer customer = controller.login(idField.getText(), pinField.getText());
                    pinField.clear();
                    message.setText("");
                    onLoginSuccess.accept(customer);
                }
            } catch (RuntimeException ex) {
                message.setText(ex.getMessage());
            }
        });
        registerButton.setOnAction(e -> openRegisterDialog(controller));

        // The form is narrow and centred; the card behind it fills the whole window.
        VBox form = new VBox(12, title, subtitle, idField, pinField, loginButton, registerButton,
                message, hint);
        form.setMaxWidth(420);
        form.setAlignment(Pos.CENTER_LEFT);

        StackPane card = new StackPane(form);
        card.setPadding(new Insets(28));
        card.setAlignment(Pos.CENTER);
        card.setStyle("-fx-background-color: white;");

        root.getChildren().add(card);
        root.setStyle("-fx-background-color: #eef2f7;");
    }

    private void openRegisterDialog(LoginController controller) {
        TextField id = new TextField();
        TextField name = new TextField();
        TextField phone = new TextField();
        PasswordField pin = new PasswordField();
        PasswordField confirm = new PasswordField();
        id.setPromptText("Optional (leave blank for automatic)");
        name.setPromptText("Full name");
        phone.setPromptText("e.g. 71234567");
        pin.setPromptText("4 digits");
        confirm.setPromptText("Repeat PIN");

        AtomicReference<Customer> created = new AtomicReference<>();
        boolean ok = new FormDialog("Register a new customer", "Register", () ->
                created.set(controller.register(id.getText(), name.getText(), phone.getText(),
                        pin.getText(), confirm.getText())))
                .addRow("Customer ID", id)
                .addRow("Full name", name)
                .addRow("Phone number", phone)
                .addRow("PIN", pin)
                .addRow("Confirm PIN", confirm)
                .showAndWait();

        if (ok && created.get() != null) {
            idField.setText(created.get().getCustomerId());
            pinField.clear();
            message.setText("");
            Alert info = new Alert(Alert.AlertType.INFORMATION,
                    "Registration successful.\nYour customer ID is " + created.get().getCustomerId()
                            + ". Use it with your PIN to log in.\n"
                            + "The bank administrator will open your accounts.");
            info.setHeaderText("Welcome, " + created.get().getCustomerName());
            info.showAndWait();
        }
    }

    public Parent getRoot() {
        return root;
    }
}
