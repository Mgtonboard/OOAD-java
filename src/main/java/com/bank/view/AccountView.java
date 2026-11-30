package com.bank.view;

import com.bank.controller.AccountController;
import com.bank.controller.TransactionController;
import com.bank.model.Account;
import com.bank.model.AccountType;
import com.bank.model.Customer;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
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
 * Boundary class: the screen a customer sees after logging in.
 * It displays data and collects input. It talks ONLY to the controllers and contains
 * no business rules (the controllers and the model enforce every rule).
 */
public class AccountView {
    private final BorderPane root = new BorderPane();
    private final TableView<Account> table = new TableView<>();
    private final Label message = new Label();
    private final Label totalLabel = new Label();

    private final Customer customer;
    private final AccountController accountController;
    private final TransactionController transactionController;

    public AccountView(Customer customer, AccountController accountController,
                       TransactionController transactionController,
                       Runnable onLogout) {
        this.customer = customer;
        this.accountController = accountController;
        this.transactionController = transactionController;

        root.setTop(buildHeader(onLogout));
        root.setCenter(buildCentre());
        root.setBottom(buildFooter());
        refresh();
    }

    // ---------- layout ----------

    private Parent buildHeader(Runnable onLogout) {
        Label welcome = new Label("Welcome, " + customer.getCustomerName());
        welcome.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: white;");
        Label id = new Label("Customer ID: " + customer.getCustomerId());
        id.setStyle("-fx-text-fill: #cfe3f5;");

        Button logout = new Button("Log out");
        logout.setOnAction(e -> onLogout.run());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox header = new HBox(12, new VBox(2, welcome, id), spacer, logout);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(16));
        header.setStyle("-fx-background-color: #0b3d66;");
        return header;
    }

    private Parent buildCentre() {
        table.getColumns().add(column("Account no.", 110, a -> String.valueOf(a.getAccountNumber()), false));
        table.getColumns().add(column("Type", 130, Account::getAccountType, false));
        table.getColumns().add(column("Balance", 160, a -> Format.money(a.getBalance()), true));
        table.getColumns().add(column("Date opened", 130, a -> Format.date(a.getDateOpened()), false));
        table.setPlaceholder(new Label("You have no accounts yet. Click \"Open account\"."));
        VBox.setVgrow(table, Priority.ALWAYS);

        Button deposit = new Button("Deposit");
        Button withdraw = new Button("Withdraw");
        Button statement = new Button("Statement");
        Button open = new Button("Open account");
        open.setStyle("-fx-background-color: #0b3d66; -fx-text-fill: white; -fx-font-weight: bold;");

        // These need an account to be selected in the table.
        for (Button b : new Button[] {deposit, withdraw, statement}) {
            b.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        }
        deposit.setOnAction(e -> doDeposit());
        withdraw.setOnAction(e -> doWithdraw());
        statement.setOnAction(e -> doStatement());
        open.setOnAction(e -> doOpenAccount());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox buttons = new HBox(8, deposit, withdraw, statement, spacer, open);
        buttons.setAlignment(Pos.CENTER_LEFT);

        VBox centre = new VBox(12, totalLabel, table, buttons);
        centre.setPadding(new Insets(16));
        totalLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");
        return centre;
    }

    private Parent buildFooter() {
        message.setWrapText(true);
        HBox footer = new HBox(message);
        footer.setPadding(new Insets(0, 16, 14, 16));
        return footer;
    }

    private TableColumn<Account, String> column(String title, double width,
                                                Function<Account, String> value, boolean alignRight) {
        TableColumn<Account, String> col = new TableColumn<>(title);
        col.setPrefWidth(width);
        col.setCellValueFactory(d -> new SimpleStringProperty(value.apply(d.getValue())));
        if (alignRight) {
            col.setStyle("-fx-alignment: CENTER-RIGHT;");
        }
        return col;
    }

    // ---------- actions (each one just calls a controller) ----------

    private void doDeposit() {
        Account account = table.getSelectionModel().getSelectedItem();
        if (account == null) {
            return;
        }
        TextField amount = new TextField();
        amount.setPromptText("e.g. 250.00");
        TextField reference = new TextField();
        reference.setPromptText("optional");

        boolean ok = new FormDialog("Deposit", "Deposit", () ->
                transactionController.deposit(customer.getCustomerId(), account.getAccountNumber(),
                        amount.getText(), reference.getText()))
                .addRow("Account", new Label(account.getAccountType() + " " + account.getAccountNumber()))
                .addRow("Amount (BWP)", amount)
                .addRow("Reference", reference)
                .showAndWait();
        if (ok) {
            refresh();
            showSuccess("Deposit successful.");
        }
    }

    private void doWithdraw() {
        Account account = table.getSelectionModel().getSelectedItem();
        if (account == null) {
            return;
        }
        TextField amount = new TextField();
        amount.setPromptText("e.g. 100.00");
        TextField reference = new TextField();
        reference.setPromptText("optional");

        boolean ok = new FormDialog("Withdraw", "Withdraw", () ->
                transactionController.withdraw(customer.getCustomerId(), account.getAccountNumber(),
                        amount.getText(), reference.getText()))
                .addRow("Account", new Label(account.getAccountType() + " " + account.getAccountNumber()))
                .addRow("Amount (BWP)", amount)
                .addRow("Reference", reference)
                .showAndWait();
        if (ok) {
            refresh();
            showSuccess("Withdrawal successful.");
        }
    }

    private void doStatement() {
        Account account = table.getSelectionModel().getSelectedItem();
        if (account == null) {
            return;
        }
        try {
            StatementView.show(account,
                    accountController.getStatement(customer.getCustomerId(), account.getAccountNumber()));
        } catch (RuntimeException ex) {
            showError(ex.getMessage());
        }
    }

    private void doOpenAccount() {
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

        boolean ok = new FormDialog("Open a new account", "Open account", () ->
                accountController.openAccount(customer.getCustomerId(), type.getValue(),
                        deposit.getText(), employer.getText(), employerAddress.getText()))
                .addRow("Account type", type)
                .addRow("Opening deposit", deposit)
                .addRow("Employer name", employer)
                .addRow("Employer address", employerAddress)
                .showAndWait();
        if (ok) {
            refresh();
            showSuccess("Account opened.");
        }
    }

    // ---------- helpers ----------

    /** Reloads the accounts from the controller and keeps the same row selected. */
    private void refresh() {
        Account selected = table.getSelectionModel().getSelectedItem();
        int selectedNumber = selected == null ? -1 : selected.getAccountNumber();

        List<Account> accounts = accountController.getAccounts(customer.getCustomerId());
        table.setItems(FXCollections.observableArrayList(accounts));
        totalLabel.setText("Total balance: "
                + Format.money(accountController.getTotalBalance(customer.getCustomerId())));

        for (Account a : accounts) {
            if (a.getAccountNumber() == selectedNumber) {
                table.getSelectionModel().select(a);
                break;
            }
        }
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
