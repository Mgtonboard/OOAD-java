package com.bank.view;

import com.bank.controller.AdminController;
import com.bank.model.Account;
import com.bank.model.AccountType;
import com.bank.model.Customer;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.function.Function;

/**
 * Boundary class: the Bank Administrator screen.
 * Shows all customers and their accounts, opens accounts and pays monthly interest.
 * It contains no business rules: AdminController and the model enforce them.
 */
public class AdminView {
    private final BorderPane root = new BorderPane();
    private final TableView<Customer> customerTable = new TableView<>();
    private final TableView<Account> accountTable = new TableView<>();
    private final Label message = new Label();
    private final AdminController controller;

    public AdminView(AdminController controller, Runnable onLogout) {
        this.controller = controller;
        root.setTop(buildHeader(onLogout));
        root.setCenter(buildCentre());
        root.setBottom(buildFooter());
        refresh();
    }

    private Parent buildHeader(Runnable onLogout) {
        Label title = new Label("Bank Administrator");
        title.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: white;");
        Label sub = new Label("Open accounts and pay monthly interest");
        sub.setStyle("-fx-text-fill: #cfe3f5;");
        Button logout = new Button("Log out");
        logout.setOnAction(e -> onLogout.run());
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox header = new HBox(12, new VBox(2, title, sub), spacer, logout);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(16));
        header.setStyle("-fx-background-color: #0b3d66;");
        return header;
    }

    private Parent buildCentre() {
        customerTable.getColumns().add(customerColumn("Customer ID", 100, Customer::getCustomerId, false));
        customerTable.getColumns().add(customerColumn("Name", 200, Customer::getCustomerName, false));
        customerTable.getColumns().add(customerColumn("Phone", 130, Customer::getCustomerPhoneNumber, false));
        customerTable.getColumns().add(customerColumn("Accounts", 80,
                c -> String.valueOf(c.viewAccounts().size()), true));
        customerTable.getColumns().add(customerColumn("Total balance", 150,
                c -> Format.money(c.getTotalBalance()), true));
        customerTable.setPlaceholder(new Label("No customers yet."));
        customerTable.getSelectionModel().selectedItemProperty()
                .addListener((obs, old, now) -> showAccountsOf(now));
        VBox.setVgrow(customerTable, Priority.ALWAYS);

        accountTable.getColumns().add(accountColumn("Account no.", 110, a -> String.valueOf(a.getAccountNumber()), false));
        accountTable.getColumns().add(accountColumn("Type", 120, Account::getAccountType, false));
        accountTable.getColumns().add(accountColumn("Balance", 150, a -> Format.money(a.getBalance()), true));
        accountTable.getColumns().add(accountColumn("Date opened", 120, a -> Format.date(a.getDateOpened()), false));
        accountTable.setPlaceholder(new Label("Select a customer to see their accounts."));
        accountTable.setPrefHeight(170);

        Button open = new Button("Open account for selected customer");
        open.setStyle("-fx-background-color: #0b3d66; -fx-text-fill: white; -fx-font-weight: bold;");
        Button payOne = new Button("Pay interest: selected customer");
        Button payAll = new Button("Pay monthly interest: ALL customers");
        open.disableProperty().bind(customerTable.getSelectionModel().selectedItemProperty().isNull());
        payOne.disableProperty().bind(customerTable.getSelectionModel().selectedItemProperty().isNull());
        open.setOnAction(e -> doOpenAccount());
        payOne.setOnAction(e -> doPayOne());
        payAll.setOnAction(e -> doPayAll());

        HBox buttons = new HBox(8, open, payOne, payAll);
        buttons.setAlignment(Pos.CENTER_LEFT);

        Label rules = new Label("Rules enforced: a customer may hold several accounts. Investment needs "
                + "an opening deposit of at least P 500.00. Cheque accounts need employer details "
                + "(working people only). Investment earns 5% and Savings 0.05% interest per month. "
                + "Savings accounts do not allow withdrawals.");
        rules.setWrapText(true);
        rules.setStyle("-fx-text-fill: #555555; -fx-font-size: 11px;");

        Label customersLabel = new Label("Customers");
        customersLabel.setStyle("-fx-font-weight: bold;");
        Label accountsLabel = new Label("Accounts of the selected customer");
        accountsLabel.setStyle("-fx-font-weight: bold;");

        VBox centre = new VBox(8, customersLabel, customerTable, accountsLabel, accountTable,
                buttons, rules);
        centre.setPadding(new Insets(16));
        return centre;
    }

    private Parent buildFooter() {
        message.setWrapText(true);
        HBox footer = new HBox(message);
        footer.setPadding(new Insets(0, 16, 14, 16));
        return footer;
    }

    private TableColumn<Customer, String> customerColumn(String title, double width,
                                                         Function<Customer, String> value, boolean right) {
        TableColumn<Customer, String> col = new TableColumn<>(title);
        col.setPrefWidth(width);
        col.setCellValueFactory(d -> new SimpleStringProperty(value.apply(d.getValue())));
        if (right) {
            col.setStyle("-fx-alignment: CENTER-RIGHT;");
        }
        return col;
    }

    private TableColumn<Account, String> accountColumn(String title, double width,
                                                       Function<Account, String> value, boolean right) {
        TableColumn<Account, String> col = new TableColumn<>(title);
        col.setPrefWidth(width);
        col.setCellValueFactory(d -> new SimpleStringProperty(value.apply(d.getValue())));
        if (right) {
            col.setStyle("-fx-alignment: CENTER-RIGHT;");
        }
        return col;
    }

    // ---------- actions ----------

    private void doOpenAccount() {
        Customer selected = customerTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            return;
        }
        ChoiceBox<AccountType> type = new ChoiceBox<>(
                FXCollections.observableArrayList(AccountType.values()));
        type.setValue(AccountType.SAVINGS);
        TextField deposit = new TextField();
        deposit.setPromptText("Opening deposit (BWP)");
        TextField employer = new TextField();
        employer.setPromptText("Cheque accounts only");
        TextField employerAddress = new TextField();
        employerAddress.setPromptText("Cheque accounts only");
        employer.disableProperty().bind(type.valueProperty().isNotEqualTo(AccountType.CHEQUE));
        employerAddress.disableProperty().bind(type.valueProperty().isNotEqualTo(AccountType.CHEQUE));

        boolean ok = new FormDialog("Open an account", "Open account", () ->
                controller.openAccount(selected.getCustomerId(), type.getValue(), deposit.getText(),
                        employer.getText(), employerAddress.getText()))
                .addRow("Customer", new Label(selected.getCustomerId() + " - " + selected.getCustomerName()))
                .addRow("Account type", type)
                .addRow("Opening deposit", deposit)
                .addRow("Employer name", employer)
                .addRow("Employer address", employerAddress)
                .showAndWait();
        if (ok) {
            refresh(selected.getCustomerId());
            showSuccess("Account opened for " + selected.getCustomerName() + ".");
        }
    }

    private void doPayOne() {
        Customer selected = customerTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            return;
        }
        try {
            double paid = controller.payInterestForCustomer(selected.getCustomerId());
            refresh(selected.getCustomerId());
            showSuccess(paid > 0
                    ? "Interest of " + Format.money(paid) + " paid to " + selected.getCustomerName() + "."
                    : "Nothing to pay: no Savings/Investment account due for interest this month.");
        } catch (RuntimeException ex) {
            showError(ex.getMessage());
        }
    }

    private void doPayAll() {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Pay this month's interest (5% Investment, 0.05% Savings) to every customer?",
                ButtonType.OK, ButtonType.CANCEL);
        confirm.setHeaderText("Pay monthly interest");
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) {
            return;
        }
        try {
            double total = controller.payInterestForAllCustomers();
            Customer selected = customerTable.getSelectionModel().getSelectedItem();
            refresh(selected == null ? null : selected.getCustomerId());
            showSuccess(total > 0 ? "Total interest paid: " + Format.money(total) + "."
                    : "Nothing to pay: interest was already paid this month.");
        } catch (RuntimeException ex) {
            showError(ex.getMessage());
        }
    }

    // ---------- helpers ----------

    private void showAccountsOf(Customer customer) {
        accountTable.setItems(customer == null ? FXCollections.observableArrayList()
                : FXCollections.observableArrayList(customer.viewAccounts()));
    }

    private void refresh() {
        refresh(null);
    }

    /** Reloads all customers and re-selects the given customer if there is one. */
    private void refresh(String selectId) {
        List<Customer> all = controller.listCustomers();
        customerTable.setItems(FXCollections.observableArrayList(all));
        for (Customer c : all) {
            if (c.getCustomerId().equals(selectId)) {
                customerTable.getSelectionModel().select(c);
                showAccountsOf(c);
                return;
            }
        }
        showAccountsOf(null);
    }

    private void showSuccess(String text) {
        message.setStyle("-fx-text-fill: #1b6e2d;");
        message.setText(text);
    }

    private void showError(String text) {
        message.setStyle("-fx-text-fill: #b00020;");
        message.setText(text);
    }

    public Parent getRoot() {
        return root;
    }
}
