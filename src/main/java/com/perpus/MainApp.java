package com.perpus;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class MainApp extends Application {
    public static String loggedUser = "";
    public static String loggedRole = "";
    public static int    loggedId   = 0;

    @Override
    public void start(Stage stage) throws Exception {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/perpus/Login.fxml"));
        stage.setScene(new Scene(loader.load()));
        stage.setTitle("Sistem Perpustakaan - Login");
        stage.setResizable(false);
        stage.show();
    }

    public static void main(String[] args) { launch(args); }
}
