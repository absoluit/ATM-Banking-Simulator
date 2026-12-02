package com.example.atmbankingsimulator.controller;

import com.example.atmbankingsimulator.model.Account;
import com.example.atmbankingsimulator.model.BankTransaction;
import com.example.atmbankingsimulator.service.AtmException;
import com.example.atmbankingsimulator.service.AtmService;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

public class DashboardController {
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final Stage stage;
    private final Account account;
    private final AtmService service = new AtmService();

    private final Label balanceLabel = new Label();
    private final TextField amountField = new TextField();
    private final Button depositButton = new Button("Deposit");
    private final Button withdrawButton = new Button("Withdraw");
    private final Button refreshButton = new Button("Refresh Balance");
    private final Button historyButton = new Button("Transaction History");
    private final Button logoutButton = new Button("Logout");
    private final ProgressIndicator progress = new ProgressIndicator();
    private final Label statusLabel = new Label("Ready");

    private Stage historyStage;   // so we can close it on logout

    public DashboardController(Stage stage, Account account) {
        this.stage = stage;
        this.account = account;
    }

    public void show() {
        Label welcome = new Label("Welcome, " + account.getCustomerName());
        welcome.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");
        Label acctLabel = new Label("Account: " + account.getMaskedAccountNumber());

        balanceLabel.setStyle("-fx-font-size: 28px; -fx-font-weight: bold;");
        showBalance(account.getBalance());

        amountField.setPromptText("Amount (e.g. 20.00)");
        amountField.setMaxWidth(200);

        depositButton.setOnAction(e -> handleTransaction(true));
        withdrawButton.setOnAction(e -> handleTransaction(false));
        refreshButton.setOnAction(e -> handleRefresh());
        historyButton.setOnAction(e -> openHistory());
        logoutButton.setOnAction(e -> logout());

        progress.setVisible(false);
        progress.setPrefSize(24, 24);

        HBox actions = new HBox(10, depositButton, withdrawButton);
        actions.setAlignment(Pos.CENTER);
        HBox others = new HBox(10, refreshButton, historyButton, logoutButton);
        others.setAlignment(Pos.CENTER);
        HBox statusRow = new HBox(8, progress, statusLabel);
        statusRow.setAlignment(Pos.CENTER);

        VBox root = new VBox(14, welcome, acctLabel, new Label("Current balance:"), balanceLabel,
                amountField, actions, others, statusRow);
        root.setAlignment(Pos.CENTER);
        root.setPadding(new Insets(25));

        stage.setTitle("Campus Bank ATM - Dashboard");
        stage.setScene(new Scene(root, 520, 460));
    }

    // ---------- Actions ----------

    private void handleTransaction(boolean isDeposit) {
        BigDecimal amount;
        try {
            amount = AtmService.parseAmount(amountField.getText());   // no DB; safe on UI thread
        } catch (AtmException ex) {
            setStatus("Failed: " + ex.getMessage(), Color.FAIL);
            return;
        }

        String verb = isDeposit ? "Deposit" : "Withdrawal";
        runAsync("Processing " + verb.toLowerCase() + "...",
                () -> isDeposit ? service.deposit(account.getAccountId(), amount)
                        : service.withdraw(account.getAccountId(), amount),
                newBalance -> {
                    showBalance(newBalance);
                    amountField.clear();
                    setStatus("Successful: " + verb + " of " + String.format("$%,.2f", amount)
                            + " completed.", Color.OK);
                });
    }

    private void handleRefresh() {
        runAsync("Processing refresh...",
                () -> service.refreshAccount(account.getAccountId()),
                fresh -> {
                    showBalance(fresh.getBalance());
                    setStatus("Successful: Balance refreshed.", Color.OK);
                });
    }

    private void logout() {
        if (historyStage != null) historyStage.close();
        new LoginController(stage).show();
    }

    // ---------- Transaction history window ----------

    private void openHistory() {
        if (historyStage != null && historyStage.isShowing()) {
            historyStage.toFront();
            return;
        }

        TableView<BankTransaction> table = new TableView<>();
        table.getColumns().add(column("ID", 80, t -> t.getTransactionId()));
        table.getColumns().add(column("Date/Time", 170, t -> t.getTransactionTime().format(TIME_FMT)));
        table.getColumns().add(column("Type", 110, t -> t.getTransactionType()));
        table.getColumns().add(column("Amount", 110, t -> String.format("%,.2f", t.getAmount())));
        table.getColumns().add(column("Balance After", 130, t -> String.format("%,.2f", t.getBalanceAfter())));
        table.setPlaceholder(new Label("No transactions yet."));
        VBox.setVgrow(table, Priority.ALWAYS);

        Label histStatus = new Label();
        ProgressIndicator histProgress = new ProgressIndicator();
        histProgress.setPrefSize(20, 20);
        histProgress.setVisible(false);
        Button reload = new Button("Reload");

        Runnable load = () -> {
            Task<List<BankTransaction>> task = new Task<>() {
                @Override
                protected List<BankTransaction> call() throws Exception {
                    return service.getHistory(account.getAccountId());   // background thread
                }
            };
            reload.setDisable(true);
            histProgress.setVisible(true);
            histStatus.setText("Processing...");
            task.setOnSucceeded(e -> {
                table.setItems(FXCollections.observableArrayList(task.getValue()));
                reload.setDisable(false);
                histProgress.setVisible(false);
                histStatus.setText("Successful: " + task.getValue().size() + " transaction(s) loaded.");
            });
            task.setOnFailed(e -> {
                reload.setDisable(false);
                histProgress.setVisible(false);
                Throwable ex = task.getException();
                histStatus.setText("Failed: " + (ex instanceof AtmException ? ex.getMessage()
                        : "Could not load history."));
            });
            Thread t = new Thread(task, "history-worker");
            t.setDaemon(true);
            t.start();
        };
        reload.setOnAction(e -> load.run());

        HBox bottom = new HBox(10, reload, histProgress, histStatus);
        bottom.setAlignment(Pos.CENTER_LEFT);
        VBox root = new VBox(10, table, bottom);
        root.setPadding(new Insets(15));

        historyStage = new Stage();
        historyStage.setTitle("Transaction History - " + account.getMaskedAccountNumber());
        historyStage.setScene(new Scene(root, 640, 420));
        historyStage.show();
        load.run();
    }

    private TableColumn<BankTransaction, Object> column(String title, double width,
                                                        java.util.function.Function<BankTransaction, Object> getter) {
        TableColumn<BankTransaction, Object> col = new TableColumn<>(title);
        col.setPrefWidth(width);
        col.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(getter.apply(cell.getValue())));
        return col;
    }

    // ---------- Background-thread helper ----------

    /** Runs 'work' off the UI thread, then calls onSuccess/failure handling back ON the UI thread. */
    private <T> void runAsync(String processingMsg, Callable<T> work, Consumer<T> onSuccess) {
        Task<T> task = new Task<>() {
            @Override
            protected T call() throws Exception {
                return work.call();
            }
        };
        setBusy(true, processingMsg);
        task.setOnSucceeded(e -> {
            setBusy(false, null);
            onSuccess.accept(task.getValue());
        });
        task.setOnFailed(e -> {
            setBusy(false, null);
            Throwable ex = task.getException();
            setStatus("Failed: " + (ex instanceof AtmException ? ex.getMessage()
                    : "Something went wrong. Please try again."), Color.FAIL);
        });
        Thread t = new Thread(task, "atm-worker");
        t.setDaemon(true);
        t.start();
    }

    // ---------- UI helpers (call only on the JavaFX thread) ----------

    private enum Color { OK, FAIL, NEUTRAL }

    private void setBusy(boolean busy, String message) {
        depositButton.setDisable(busy);
        withdrawButton.setDisable(busy);
        refreshButton.setDisable(busy);
        historyButton.setDisable(busy);
        logoutButton.setDisable(busy);
        progress.setVisible(busy);
        if (busy) setStatus(message, Color.NEUTRAL);
    }

    private void setStatus(String text, Color color) {
        statusLabel.setText(text);
        statusLabel.setStyle(switch (color) {
            case OK -> "-fx-text-fill: green;";
            case FAIL -> "-fx-text-fill: red;";
            case NEUTRAL -> "-fx-text-fill: black;";
        });
    }

    private void showBalance(BigDecimal balance) {
        balanceLabel.setText(String.format("$%,.2f", balance));
    }
}