package com.example.atmbankingsimulator;

import com.example.atmbankingsimulator.controller.LoginController;
import javafx.application.Application;
import javafx.stage.Stage;

public class MainApp extends Application {
    @Override
    public void start(Stage stage) {
        new LoginController(stage).show();
    }
}