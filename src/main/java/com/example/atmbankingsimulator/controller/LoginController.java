package com.example.atmbankingsimulator.controller;

import com.example.atmbankingsimulator.model.Account;
import com.example.atmbankingsimulator.service.AtmException;
import com.example.atmbankingsimulator.service.AtmService;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class LoginController {
    private final Stage stage;
    private final AtmService service = new AtmService();

    private final TextField accountField = new TextField();
    private final PasswordField pinField = new PasswordField();
    private final Button loginButton = new Button("Login");
    private final ProgressIndicator progress = new ProgressIndicator();
    private final Label statusLabel = new Label();

    public LoginController(Stage stage) {
        this.stage = stage;
    }

    public void show() {
        Label title = new Label("Campus Bank ATM");
        title.setStyle("-fx-font-size: 24px; -fx-font-weight: bold;");

        accountField.setPromptText("Account number");
        pinField.setPromptText("PIN");
        accountField.setMaxWidth(260);
        pinField.setMaxWidth(260);

        progress.setVisible(false);
        progress.setPrefSize(24, 24);

        loginButton.setDefaultButton(true);          // Enter key triggers login
        loginButton.setOnAction(e -> handleLogin());

        VBox root = new VBox(12, title, accountField, pinField, loginButton, progress, statusLabel);
        root.setAlignment(Pos.CENTER);
        root.setPadding(new Insets(30));

        stage.setTitle("Campus Bank ATM - Login");
        stage.setScene(new Scene(root, 420, 380));
        stage.show();
    }

    private void handleLogin() {
        String accountNumber = accountField.getText();
        String pin = pinField.getText();

        // validation on the UI thread (no database involved)
        if (accountNumber.trim().isEmpty() || pin.isEmpty()) {
            showError("Please enter both account number and PIN.");
            return;
        }

        Task<Account> task = new Task<>() {
            @Override
            protected Account call() throws Exception {
                return service.login(accountNumber, pin);
            }
        };

        setBusy(true);

        task.setOnSucceeded(e -> {
            setBusy(false);
            new DashboardController(stage, task.getValue()).show();
        });
        task.setOnFailed(e -> {
            setBusy(false);
            pinField.clear();
            Throwable ex = task.getException();
            showError(ex instanceof AtmException ? ex.getMessage()
                    : "Something went wrong. Please try again.");
        });

        Thread worker = new Thread(task, "login-worker");
        worker.setDaemon(true);
        worker.start();
    }

    private void setBusy(boolean busy) {
        loginButton.setDisable(busy);
        progress.setVisible(busy);
        statusLabel.setStyle("-fx-text-fill: black;");
        statusLabel.setText(busy ? "Processing..." : "");
    }

    private void showError(String message) {
        statusLabel.setStyle("-fx-text-fill: red;");
        statusLabel.setText(message);
    }
}