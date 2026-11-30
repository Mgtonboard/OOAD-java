package com.bank;

import com.bank.controller.AccountController;
import com.bank.controller.AdminController;
import com.bank.controller.InterestController;
import com.bank.controller.LoginController;
import com.bank.controller.TransactionController;
import com.bank.dao.AccountDAO;
import com.bank.dao.CustomerDAO;
import com.bank.dao.DataSeeder;
import com.bank.dao.Database;
import com.bank.dao.TransactionDAO;
import com.bank.model.Customer;
import com.bank.view.AccountView;
import com.bank.view.AdminView;
import com.bank.view.LoginView;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * The JavaFX application. It wires the layers together:
 * View (boundary) -> Controller -> DAO (JDBC) -> Database, with the model classes in the middle.
 */
public class BankApp extends Application {
    private Scene scene;
    private LoginController loginController;
    private AccountController accountController;
    private TransactionController transactionController;
    private AdminController adminController;

    @Override
    public void start(Stage stage) {
        Database db = Database.file("./data/bank");
        db.initSchema();
        DataSeeder.seedIfEmpty(db);          // inserts the 10 sample customers on first run

        CustomerDAO customerDAO = new CustomerDAO(db);
        AccountDAO accountDAO = new AccountDAO(db);
        TransactionDAO transactionDAO = new TransactionDAO(db);

        loginController = new LoginController(customerDAO);
        accountController = new AccountController(accountDAO, transactionDAO);
        transactionController = new TransactionController(accountDAO);
        InterestController interestController = new InterestController(accountDAO);
        adminController = new AdminController(customerDAO, accountController, interestController);

        scene = new Scene(newLoginView().getRoot(), 960, 620);
        stage.setTitle("BANK OF RAMOTSWA Banking System");
        stage.setScene(scene);
        stage.show();
    }

    private LoginView newLoginView() {
        return new LoginView(loginController, this::showAccounts, this::showAdmin);
    }

    private void showLogin() {
        scene.setRoot(newLoginView().getRoot());
    }

    private void showAccounts(Customer customer) {
        scene.setRoot(new AccountView(customer, accountController, transactionController,
                this::showLogin).getRoot());
    }

    private void showAdmin() {
        scene.setRoot(new AdminView(adminController, this::showLogin).getRoot());
    }
}
