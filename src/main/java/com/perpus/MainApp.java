package com.perpus;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * Entry point aplikasi Sistem Perpustakaan.
 * Memuat halaman Login secara programatik (tanpa FXML).
 */
public class MainApp extends Application {

    /** Username yang sedang login (diset oleh LoginView setelah autentikasi berhasil). */
    public static String loggedUser = "";
    /** Role user yang login: "admin" atau "petugas". */
    public static String loggedRole = "";
    /** ID user yang login. */
    public static int    loggedId   = 0;

    @Override
    public void start(Stage stage) {
        LoginView login = new LoginView(stage);
        Scene scene = new Scene(login.buildUI(), 420, 480);
        scene.getStylesheets().add(
            getClass().getResource("/com/perpus/style.css").toExternalForm());
        stage.setScene(scene);
        stage.setTitle("Sistem Perpustakaan — Login");
        stage.setResizable(false);
        stage.show();
    }

    public static void main(String[] args) { launch(args); }
}
