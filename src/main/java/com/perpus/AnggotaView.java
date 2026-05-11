package com.perpus;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.sql.*;
import java.time.LocalDate;

/**
 * Halaman Manajemen Anggota.
 *
 * Fitur:
 *  - Tampilkan daftar anggota (Kode, Nama, Alamat, No. Telp, Tgl Daftar)
 *  - Tambah / Edit / Hapus anggota
 *  - Klik baris tabel → isi form otomatis (mode edit)
 */
public class AnggotaView {

    private TableView<ObservableList<String>> tblAnggota;
    private TextField tfKode, tfNama, tfAlamat, tfTelp;
    private Label lblInfo;

    public Node buildUI() {
        VBox page = ViewHelper.pageWrapper("👥 Manajemen Anggota");

        // Tabel
        tblAnggota = ViewHelper.makeTable(
            new String[]{"Kode", "Nama", "Alamat", "No. Telp", "Tgl Daftar"},
            new double[]{ 100,   180,    220,       120,        110}
        );
        tblAnggota.setOnMouseClicked(e -> { if (e.getClickCount() == 1) selectRow(); });
        VBox.setVgrow(tblAnggota, Priority.ALWAYS);

        // Form
        tfKode  = ViewHelper.tf("mis. ANG-001", 130);
        tfNama  = ViewHelper.tf("Nama lengkap", 220);
        tfAlamat = ViewHelper.tf("Alamat tempat tinggal", 260);
        tfTelp  = ViewHelper.tf("08xxxxxxxxxx", 150);

        lblInfo = new Label("");
        lblInfo.getStyleClass().add("info-label");

        HBox row1 = new HBox(10,
            ViewHelper.fieldRow("Kode Anggota *", tfKode),
            ViewHelper.fieldRow("Nama *", tfNama),
            ViewHelper.fieldRow("No. Telp", tfTelp)
        );
        HBox row2 = new HBox(10,
            ViewHelper.fieldRow("Alamat", tfAlamat)
        );

        Button btnSimpan = ViewHelper.btn("💾 Simpan", "btn-primary");
        Button btnHapus  = ViewHelper.btn("🗑 Hapus",  "btn-danger");
        Button btnBersih = ViewHelper.btn("✖ Bersih", "btn-outline");
        btnSimpan.setOnAction(e -> saveAnggota());
        btnHapus.setOnAction(e  -> deleteAnggota());
        btnBersih.setOnAction(e -> clearForm());

        HBox buttons = new HBox(8, btnSimpan, btnHapus, btnBersih, lblInfo);
        buttons.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

        VBox formCard = ViewHelper.formCard(row1, row2, buttons);
        page.getChildren().addAll(formCard, tblAnggota);

        loadAnggota();
        return page;
    }

    // -------------------------------------------------------------------------
    // Data
    // -------------------------------------------------------------------------

    void loadAnggota() {
        tblAnggota.getItems().clear();
        try (Connection c = DB.getConnection();
             ResultSet rs = c.createStatement().executeQuery(
                "SELECT kode_anggota, nama, alamat, no_telp, tgl_daftar FROM anggota ORDER BY nama")) {
            while (rs.next())
                tblAnggota.getItems().add(FXCollections.observableArrayList(
                    rs.getString(1), rs.getString(2), rs.getString(3),
                    rs.getString(4), rs.getString(5)));
        } catch (Exception e) { ViewHelper.showError("Error", e.getMessage()); }
    }

    // -------------------------------------------------------------------------
    // CRUD
    // -------------------------------------------------------------------------

    private void saveAnggota() {
        String kode = tfKode.getText().trim();
        String nama = tfNama.getText().trim();
        if (kode.isEmpty() || nama.isEmpty()) {
            setInfo("⚠ Kode & Nama wajib diisi!", false); return;
        }

        try (Connection c = DB.getConnection()) {
            ObservableList<String> sel = tblAnggota.getSelectionModel().getSelectedItem();
            boolean isEdit = sel != null && sel.get(0).equals(kode);

            if (!isEdit) {
                // Cek duplikat kode
                ResultSet cek = c.createStatement().executeQuery(
                    "SELECT kode_anggota FROM anggota WHERE kode_anggota='" + kode + "'");
                if (cek.next()) {
                    setInfo("❌ Kode '" + kode + "' sudah dipakai!", false); return;
                }
            }

            PreparedStatement ps = c.prepareStatement(
                "INSERT INTO anggota(kode_anggota,nama,alamat,no_telp,tgl_daftar) VALUES(?,?,?,?,?) " +
                "ON DUPLICATE KEY UPDATE nama=VALUES(nama),alamat=VALUES(alamat),no_telp=VALUES(no_telp)");
            ps.setString(1, kode); ps.setString(2, nama);
            ps.setString(3, tfAlamat.getText().trim()); ps.setString(4, tfTelp.getText().trim());
            ps.setString(5, LocalDate.now().toString());
            ps.executeUpdate();

            setInfo(isEdit ? "✅ Anggota diperbarui!" : "✅ Anggota ditambahkan!", true);
            clearForm();
            loadAnggota();
        } catch (Exception e) { ViewHelper.showError("Error", e.getMessage()); }
    }

    private void deleteAnggota() {
        ObservableList<String> sel = tblAnggota.getSelectionModel().getSelectedItem();
        if (sel == null) { setInfo("⚠ Pilih anggota dulu!", false); return; }
        if (!ViewHelper.konfirmasi("Hapus anggota \"" + sel.get(1) + "\"?")) return;
        try (Connection c = DB.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM anggota WHERE kode_anggota=?")) {
            ps.setString(1, sel.get(0)); ps.executeUpdate();
            clearForm(); loadAnggota();
            setInfo("✅ Anggota berhasil dihapus.", true);
        } catch (Exception e) { ViewHelper.showError("Error", e.getMessage()); }
    }

    private void selectRow() {
        ObservableList<String> sel = tblAnggota.getSelectionModel().getSelectedItem();
        if (sel == null) return;
        tfKode.setText(sel.get(0)); tfNama.setText(sel.get(1));
        tfAlamat.setText(sel.get(2)); tfTelp.setText(sel.get(3));
        setInfo("✏ Mode edit — ubah data lalu klik Simpan.", null);
    }

    private void clearForm() {
        tfKode.clear(); tfNama.clear(); tfAlamat.clear(); tfTelp.clear();
        tblAnggota.getSelectionModel().clearSelection();
        lblInfo.setText("");
    }

    private void setInfo(String msg, Boolean sukses) {
        lblInfo.setText(msg);
        if (sukses == null)   lblInfo.setStyle("-fx-text-fill:#e65100;");
        else if (sukses)      lblInfo.setStyle("-fx-text-fill:#2e7d32;");
        else                  lblInfo.setStyle("-fx-text-fill:#c62828;");
    }
}
