package com.bank.view;

import com.bank.model.Account;
import com.bank.model.Transaction;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

import java.util.List;
import java.util.function.Function;

/** Boundary class: shows the transaction history of one account (read-only). */
final class StatementView {

    private StatementView() { }

    static void show(Account account, List<Transaction> transactions) {
        TableView<Transaction> table = new TableView<>();
        table.getColumns().add(column("Date", 150, t -> Format.dateTime(t.getCreatedAt()), false));
        table.getColumns().add(column("Type", 100, t -> t.getType().name(), false));
        table.getColumns().add(column("Amount", 120, t -> Format.money(t.getAmount()), true));
        table.getColumns().add(column("Balance after", 130, t -> Format.money(t.getBalanceAfter()), true));
        table.getColumns().add(column("Reference", 180, Transaction::getReference, false));
        table.setItems(FXCollections.observableArrayList(transactions));
        table.setPrefSize(700, 380);

        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Statement");
        dialog.setHeaderText(account.getAccountType() + " account " + account.getAccountNumber());
        dialog.getDialogPane().setContent(table);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.showAndWait();
    }

    private static TableColumn<Transaction, String> column(String title, double width,
                                                           Function<Transaction, String> value,
                                                           boolean alignRight) {
        TableColumn<Transaction, String> col = new TableColumn<>(title);
        col.setPrefWidth(width);
        col.setCellValueFactory(d -> new SimpleStringProperty(value.apply(d.getValue())));
        if (alignRight) {
            col.setStyle("-fx-alignment: CENTER-RIGHT;");
        }
        return col;
    }
}
