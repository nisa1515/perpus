package com.perpus;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.sql.*;

/**
 * Halaman Manajemen Kategori Buku.
 *
 * Fitur:
 *  - Tampilkan semua kategori beserta jumlah buku
 *  - Tambah / Edit / Hapus kategori
 *  - Kategori tidak bisa dihapus jika masih ada buku
 */
public class KategoriView {

    private TableView<ObservableList<String>> tblKategori;
    private TextField tfNama;
    private Label lblInfo;
    private Integer editingId = null;

    public Node buildUI() {
        VBox page = ViewHelper.pageWrapper("🏷 Manajemen Kategori");

        tblKategori = ViewHelper.makeTable(
            new String[]{"ID", "Nama Kategori", "Jumlah Buku"},
            new double[]{ 60,  300,              120}
        );
        tblKategori.setOnMouseClicked(e -> { if (e.getClickCount() == 1) selectRow(); });
        VBox.setVgrow(tblKategori, Priority.ALWAYS);

        tfNama  = ViewHelper.tf("Nama kategori buku", 280);
        lblInfo = new Label("");
        lblInfo.getStyleClass().add("info-label");

        Button btnSimpan = ViewHelper.btn("💾 Simpan", "btn-primary");
        Button btnHapus  = ViewHelper.btn("🗑 Hapus",  "btn-danger");
        Button btnBersih = ViewHelper.btn("✖ Bersih", "btn-outline");
        btnSimpan.setOnAction(e -> saveKategori());
        btnHapus.setOnAction(e  -> deleteKategori());
        btnBersih.setOnAction(e -> clearForm());

        HBox row = new HBox(10, ViewHelper.fieldRow("Nama Kategori *", tfNama));
        HBox buttons = new HBox(8, btnSimpan, btnHapus, btnBersih, lblInfo);
        buttons.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

        VBox formCard = ViewHelper.formCard(row, buttons);
        page.getChildren().addAll(formCard, tblKategori);

        loadKategori();
        return page;
    }

    private void loadKategori() {
        tblKategori.getItems().clear();
        try (Connection c = DB.getConnection();
             ResultSet rs = c.createStatement().executeQuery(
                "SELECT k.id_kategori, k.nama_kategori, COUNT(b.id_buku) AS jml " +
                "FROM kategori_buku k LEFT JOIN buku b ON b.id_kategori=k.id_kategori " +
                "GROUP BY k.id_kategori ORDER BY k.nama_kategori")) {
            while (rs.next())
                tblKategori.getItems().add(FXCollections.observableArrayList(
                    rs.getString(1), rs.getString(2), rs.getString(3) + " buku"));
        } catch (Exception e) { ViewHelper.showError("Error", e.getMessage()); }
    }

    private void saveKategori() {
        String nama = tfNama.getText().trim();
        if (nama.isEmpty()) { setInfo("⚠ Nama kategori wajib diisi!", false); return; }

        try (Connection c = DB.getConnection()) {
            // Cek duplikat nama
            String cekQ = editingId == null
                ? "SELECT id_kategori FROM kategori_buku WHERE UPPER(TRIM(nama_kategori))=UPPER(TRIM('" + nama + "'))"
                : "SELECT id_kategori FROM kategori_buku WHERE UPPER(TRIM(nama_kategori))=UPPER(TRIM('" + nama + "')) AND id_kategori!=" + editingId;
            if (c.createStatement().executeQuery(cekQ).next()) {
                setInfo("❌ Nama '" + nama + "' sudah ada!", false); return;
            }

            if (editingId == null) {
                PreparedStatement ps = c.prepareStatement("INSERT INTO kategori_buku(nama_kategori) VALUES(?)");
                ps.setString(1, nama); ps.executeUpdate();
                setInfo("✅ Kategori berhasil ditambahkan!", true);
            } else {
                PreparedStatement ps = c.prepareStatement("UPDATE kategori_buku SET nama_kategori=? WHERE id_kategori=?");
                ps.setString(1, nama); ps.setInt(2, editingId); ps.executeUpdate();
                setInfo("✅ Kategori diperbarui!", true);
            }
            clearForm(); loadKategori();
        } catch (Exception e) { ViewHelper.showError("Error", e.getMessage()); }
    }

    private void deleteKategori() {
        ObservableList<String> sel = tblKategori.getSelectionModel().getSelectedItem();
        if (sel == null) { setInfo("⚠ Pilih kategori dulu!", false); return; }
        int jml = Integer.parseInt(sel.get(2).replace(" buku", "").trim());
        if (jml > 0) {
            setInfo("❌ Kategori masih dipakai " + jml + " buku!", false); return;
        }
        if (!ViewHelper.konfirmasi("Hapus kategori '" + sel.get(1) + "'?")) return;
        try (Connection c = DB.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM kategori_buku WHERE id_kategori=?")) {
            ps.setInt(1, Integer.parseInt(sel.get(0))); ps.executeUpdate();
            clearForm(); loadKategori();
            setInfo("✅ Kategori dihapus.", true);
        } catch (Exception e) { ViewHelper.showError("Error", e.getMessage()); }
    }

    private void selectRow() {
        ObservableList<String> sel = tblKategori.getSelectionModel().getSelectedItem();
        if (sel == null) return;
        editingId = Integer.parseInt(sel.get(0));
        tfNama.setText(sel.get(1));
        setInfo("✏ Mode edit — ubah lalu klik Simpan.", null);
    }

    private void clearForm() {
        editingId = null;
        tfNama.clear();
        tblKategori.getSelectionModel().clearSelection();
        lblInfo.setText("");
    }

    private void setInfo(String msg, Boolean sukses) {
        lblInfo.setText(msg);
        if (sukses == null)   lblInfo.setStyle("-fx-text-fill:#e65100;");
        else if (sukses)      lblInfo.setStyle("-fx-text-fill:#2e7d32;");
        else                  lblInfo.setStyle("-fx-text-fill:#c62828;");
    }
}
