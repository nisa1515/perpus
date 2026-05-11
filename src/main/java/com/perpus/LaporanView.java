package com.perpus;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.*;

import java.awt.Desktop;
import java.net.URI;

/**
 * Halaman Laporan.
 *
 * Menampilkan tombol-tombol untuk membuka laporan PHP di browser.
 * Laporan PHP berada di folder perpus_laporan/ yang dijalankan di server lokal.
 *
 * URL default: http://localhost/perpus_laporan/
 */
public class LaporanView {

    public Node buildUI() {
        VBox page = ViewHelper.pageWrapper("📄 Laporan");

        Label sub = new Label("Buka laporan dalam browser menggunakan halaman PHP:");
        sub.setStyle("-fx-text-fill:#666; -fx-font-size:12px;");

        // Grid tombol laporan
        GridPane grid = new GridPane();
        grid.setHgap(16);
        grid.setVgap(16);
        grid.setPadding(new Insets(10, 0, 0, 0));

        grid.add(laporanCard("📖 Laporan Buku",
            "Seluruh data koleksi buku perpustakaan",
            "http://localhost/perpus_laporan/buku.php"), 0, 0);

        grid.add(laporanCard("👥 Laporan Anggota",
            "Daftar anggota yang terdaftar",
            "http://localhost/perpus_laporan/anggota.php"), 1, 0);

        grid.add(laporanCard("🔄 Laporan Peminjaman",
            "Riwayat peminjaman & pengembalian buku",
            "http://localhost/perpus_laporan/peminjaman.php"), 0, 1);

        Label hint = new Label("⚠ Pastikan server web lokal (mis. XAMPP/Laragon) sudah berjalan " +
            "dan folder perpus_laporan/ tersedia di document root.");
        hint.setStyle("-fx-text-fill:#b0bec5; -fx-font-size:11px; -fx-wrap-text:true;");
        hint.setMaxWidth(600);

        page.getChildren().addAll(sub, grid, hint);
        return page;
    }

    private VBox laporanCard(String judul, String deskripsi, String url) {
        VBox card = new VBox(8);
        card.getStyleClass().add("form-panel");
        card.setPrefWidth(260);
        card.setAlignment(Pos.TOP_LEFT);

        Label lJudul = new Label(judul);
        lJudul.getStyleClass().add("section-label");

        Label lDesc = new Label(deskripsi);
        lDesc.setStyle("-fx-text-fill:#777; -fx-font-size:11px; -fx-wrap-text:true;");
        lDesc.setMaxWidth(240);

        Button btn = ViewHelper.btn("Buka Laporan →", "btn-laporan");
        btn.setOnAction(e -> openBrowser(url));

        card.getChildren().addAll(lJudul, lDesc, btn);
        return card;
    }

    private void openBrowser(String url) {
        try {
            Desktop.getDesktop().browse(new URI(url));
        } catch (Exception e) {
            ViewHelper.showError("Error", "Gagal buka browser:\n" + e.getMessage());
        }
    }
}
