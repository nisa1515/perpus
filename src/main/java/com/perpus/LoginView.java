package com.perpus;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;

import java.sql.*;

/**
 * Tampilan halaman Login — dibangun secara programatik (tanpa FXML).
 *
 * Alur:
 *   1. User memasukkan username & password.
 *   2. doLogin() memvalidasi ke tabel `users` di database.
 *   3. Jika berhasil, muat MainView dan ganti Scene.
 */
public class LoginView {

    private final Stage stage;

    // Komponen form
    private TextField     tfUser;
    private PasswordField tfPass;
    private Label         lblMsg;

    public LoginView(Stage stage) {
        this.stage = stage;
    }

    // -------------------------------------------------------------------------
    // Bangun UI Login
    // -------------------------------------------------------------------------

    /** Mengembalikan root node halaman login. */
    public VBox buildUI() {
        VBox root = new VBox();
        root.getStyleClass().add("login-root");
        root.setAlignment(Pos.CENTER);
        root.setSpacing(0);

        // ---- Card ----
        VBox card = new VBox(14);
        card.getStyleClass().add("login-card");
        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(36, 40, 36, 40));
        card.setMaxWidth(360);

        // Judul
        Label title = new Label("📚 Perpustakaan");
        title.getStyleClass().add("login-title");

        Label subtitle = new Label("Sistem Manajemen Perpustakaan");
        subtitle.getStyleClass().add("login-subtitle");

        Separator sep = new Separator();
        sep.setPadding(new Insets(4, 0, 4, 0));

        // Form username
        Label lUser = new Label("Username");
        lUser.getStyleClass().add("field-label");
        tfUser = new TextField();
        tfUser.setPromptText("Masukkan username");
        tfUser.setPrefWidth(280);
        tfUser.setOnAction(e -> tfPass.requestFocus());

        // Form password
        Label lPass = new Label("Password");
        lPass.getStyleClass().add("field-label");
        tfPass = new PasswordField();
        tfPass.setPromptText("Masukkan password");
        tfPass.setPrefWidth(280);
        tfPass.setOnAction(e -> doLogin());

        // Pesan error
        lblMsg = new Label("");
        lblMsg.getStyleClass().add("lbl-error");

        // Tombol login
        Button btnLogin = new Button("Masuk");
        btnLogin.getStyleClass().add("btn-primary");
        btnLogin.setPrefWidth(280);
        btnLogin.setOnAction(e -> doLogin());

        card.getChildren().addAll(
            title, subtitle, sep,
            lUser, tfUser,
            lPass, tfPass,
            lblMsg, btnLogin
        );

        root.getChildren().add(card);
        VBox.setVgrow(card, Priority.NEVER);

        return root;
    }

    // -------------------------------------------------------------------------
    // Logika Login
    // -------------------------------------------------------------------------

    /**
     * Memvalidasi kredensial ke database.
     * Jika valid → simpan data user di MainApp dan buka MainView.
     * Jika gagal → tampilkan pesan error di lblMsg.
     */
    private void doLogin() {
        lblMsg.setText("");
        String username = tfUser.getText().trim();
        String password = tfPass.getText().trim();

        if (username.isEmpty() || password.isEmpty()) {
            lblMsg.setText("Username dan password tidak boleh kosong!");
            return;
        }

        try (Connection c = DB.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT id_user, nama, role FROM users WHERE username=? AND password=?")) {

            ps.setString(1, username);
            ps.setString(2, password);
            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                // Simpan data sesi
                MainApp.loggedId   = rs.getInt("id_user");
                MainApp.loggedUser = rs.getString("nama");
                MainApp.loggedRole = rs.getString("role");

                // Buka MainView
                MainView mainView = new MainView(stage);
                Scene scene = new Scene(mainView.buildUI(), 1100, 680);
                scene.getStylesheets().add(
                    getClass().getResource("/com/perpus/style.css").toExternalForm());
                stage.setScene(scene);
                stage.setTitle("Sistem Perpustakaan — " + MainApp.loggedUser);
                stage.setResizable(true);
            } else {
                lblMsg.setText("Username / password salah!");
            }

        } catch (Exception e) {
            lblMsg.setText("Koneksi DB gagal: " + e.getMessage());
        }
    }
}
