package com.perpus;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;
import java.sql.*;

public class LoginController {
    @FXML TextField tfUser;
    @FXML PasswordField tfPass;
    @FXML Label lblMsg;

    @FXML
    void doLogin() {
        try (Connection c = DB.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT id_user,nama,role FROM users WHERE username=? AND password=?")) {
            ps.setString(1, tfUser.getText().trim());
            ps.setString(2, tfPass.getText().trim());
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                MainApp.loggedId   = rs.getInt("id_user");
                MainApp.loggedUser = rs.getString("nama");
                MainApp.loggedRole = rs.getString("role");
                FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/perpus/Main.fxml"));
                Stage stage = (Stage) tfUser.getScene().getWindow();
                stage.setScene(new Scene(loader.load(), 1000, 640));
                stage.setTitle("Sistem Perpustakaan - " + MainApp.loggedUser);
                stage.setResizable(true);
            } else {
                lblMsg.setText("Username / password salah!");
            }
        } catch (Exception e) {
            lblMsg.setText("Koneksi DB gagal: " + e.getMessage());
        }
    }
}
