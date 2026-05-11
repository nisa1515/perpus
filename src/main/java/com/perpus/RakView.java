package com.perpus;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.sql.*;

/**
 * Halaman Manajemen Rak Buku.
 *
 * Fitur:
 *  - Tampilkan rak beserta kapasitas, jumlah terisi, sisa, dan status
 *  - Tambah / Edit / Hapus rak
 *  - Validasi: kapasitas tidak boleh < jumlah buku yang sudah ada
 *  - Rak tidak bisa dihapus jika masih berisi buku
 */
public class RakView {

    private TableView<ObservableList<String>> tblRak;
    private TextField tfKode, tfLokasi, tfKapasitas;
    private Label lblInfo;
    private Integer editingId = null;

    public Node buildUI() {
        VBox page = ViewHelper.pageWrapper("🗄 Manajemen Rak");

        tblRak = ViewHelper.makeTable(
            new String[]{"ID", "Kode Rak", "Lokasi", "Kapasitas", "Terisi", "Sisa", "Status"},
            new double[]{ 50,  90,         200,       90,          80,       70,     130}
        );
        tblRak.setOnMouseClicked(e -> { if (e.getClickCount() == 1) selectRow(); });
        VBox.setVgrow(tblRak, Priority.ALWAYS);

        tfKode     = ViewHelper.tf("mis. RAK-A1", 130);
        tfLokasi   = ViewHelper.tf("Deskripsi lokasi rak", 240);
        tfKapasitas = ViewHelper.tf("Jumlah buku maks.", 100);
        lblInfo    = new Label("");
        lblInfo.getStyleClass().add("info-label");

        HBox row1 = new HBox(10,
            ViewHelper.fieldRow("Kode Rak *", tfKode),
            ViewHelper.fieldRow("Lokasi *", tfLokasi),
            ViewHelper.fieldRow("Kapasitas *", tfKapasitas)
        );

        Button btnSimpan = ViewHelper.btn("💾 Simpan", "btn-primary");
        Button btnHapus  = ViewHelper.btn("🗑 Hapus",  "btn-danger");
        Button btnBersih = ViewHelper.btn("✖ Bersih", "btn-outline");
        btnSimpan.setOnAction(e -> saveRak());
        btnHapus.setOnAction(e  -> deleteRak());
        btnBersih.setOnAction(e -> clearForm());

        HBox buttons = new HBox(8, btnSimpan, btnHapus, btnBersih, lblInfo);
        buttons.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

        VBox formCard = ViewHelper.formCard(row1, buttons);
        page.getChildren().addAll(formCard, tblRak);

        loadRak();
        return page;
    }

    private void loadRak() {
        tblRak.getItems().clear();
        try (Connection c = DB.getConnection();
             ResultSet rs = c.createStatement().executeQuery(
                "SELECT r.id_rak, r.kode_rak, r.lokasi, r.kapasitas, " +
                "COALESCE(COUNT(b.id_buku),0) AS terisi " +
                "FROM rak r LEFT JOIN buku b ON b.id_rak=r.id_rak " +
                "GROUP BY r.id_rak ORDER BY r.kode_rak")) {
            while (rs.next()) {
                int kap   = rs.getInt(4);
                int terisi = rs.getInt(5);
                int sisa   = kap - terisi;
                String status = sisa == 0 ? "🔴 PENUH"
                    : sisa <= kap * 0.2   ? "🟡 Hampir Penuh"
                    :                       "🟢 Tersedia";
                tblRak.getItems().add(FXCollections.observableArrayList(
                    rs.getString(1), rs.getString(2), rs.getString(3),
                    String.valueOf(kap), String.valueOf(terisi), String.valueOf(sisa), status));
            }
        } catch (Exception e) { ViewHelper.showError("Error", e.getMessage()); }
    }

    private void saveRak() {
        String kode   = tfKode.getText().trim();
        String lokasi = tfLokasi.getText().trim();
        String kapStr = tfKapasitas.getText().trim();

        if (kode.isEmpty() || lokasi.isEmpty() || kapStr.isEmpty()) {
            setInfo("⚠ Semua field wajib diisi!", false); return;
        }
        int kapasitas;
        try {
            kapasitas = Integer.parseInt(kapStr);
            if (kapasitas <= 0) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            setInfo("⚠ Kapasitas harus angka positif!", false); return;
        }

        try (Connection c = DB.getConnection()) {
            // Cek kode duplikat
            String cekQ = editingId == null
                ? "SELECT id_rak FROM rak WHERE kode_rak='" + kode + "'"
                : "SELECT id_rak FROM rak WHERE kode_rak='" + kode + "' AND id_rak!=" + editingId;
            if (c.createStatement().executeQuery(cekQ).next()) {
                setInfo("❌ Kode rak '" + kode + "' sudah dipakai!", false); return;
            }

            // Validasi kapasitas saat edit
            if (editingId != null) {
                ResultSet rs2 = c.createStatement().executeQuery(
                    "SELECT COUNT(*) FROM buku WHERE id_rak=" + editingId);
                rs2.next();
                int terisi = rs2.getInt(1);
                if (kapasitas < terisi) {
                    setInfo("❌ Kapasitas tidak boleh < " + terisi + " (buku sudah ada)!", false); return;
                }
            }

            if (editingId == null) {
                PreparedStatement ps = c.prepareStatement("INSERT INTO rak(kode_rak,lokasi,kapasitas) VALUES(?,?,?)");
                ps.setString(1, kode); ps.setString(2, lokasi); ps.setInt(3, kapasitas);
                ps.executeUpdate();
                setInfo("✅ Rak ditambahkan!", true);
            } else {
                PreparedStatement ps = c.prepareStatement("UPDATE rak SET kode_rak=?,lokasi=?,kapasitas=? WHERE id_rak=?");
                ps.setString(1, kode); ps.setString(2, lokasi); ps.setInt(3, kapasitas); ps.setInt(4, editingId);
                ps.executeUpdate();
                setInfo("✅ Rak diperbarui!", true);
            }
            clearForm(); loadRak();
        } catch (Exception e) { ViewHelper.showError("Error", e.getMessage()); }
    }

    private void deleteRak() {
        ObservableList<String> sel = tblRak.getSelectionModel().getSelectedItem();
        if (sel == null) { setInfo("⚠ Pilih rak dulu!", false); return; }
        int terisi = Integer.parseInt(sel.get(4));
        if (terisi > 0) {
            setInfo("❌ Rak masih berisi " + terisi + " buku!", false); return;
        }
        if (!ViewHelper.konfirmasi("Hapus rak '" + sel.get(1) + "'?")) return;
        try (Connection c = DB.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM rak WHERE id_rak=?")) {
            ps.setInt(1, Integer.parseInt(sel.get(0))); ps.executeUpdate();
            clearForm(); loadRak();
            setInfo("✅ Rak dihapus.", true);
        } catch (Exception e) { ViewHelper.showError("Error", e.getMessage()); }
    }

    private void selectRow() {
        ObservableList<String> sel = tblRak.getSelectionModel().getSelectedItem();
        if (sel == null) return;
        editingId = Integer.parseInt(sel.get(0));
        tfKode.setText(sel.get(1));
        tfLokasi.setText(sel.get(2));
        tfKapasitas.setText(sel.get(3));
        setInfo("✏ Mode edit — ubah lalu klik Simpan.", null);
    }

    private void clearForm() {
        editingId = null;
        tfKode.clear(); tfLokasi.clear(); tfKapasitas.clear();
        tblRak.getSelectionModel().clearSelection();
        lblInfo.setText("");
    }

    private void setInfo(String msg, Boolean sukses) {
        lblInfo.setText(msg);
        if (sukses == null)   lblInfo.setStyle("-fx-text-fill:#e65100;");
        else if (sukses)      lblInfo.setStyle("-fx-text-fill:#2e7d32;");
        else                  lblInfo.setStyle("-fx-text-fill:#c62828;");
    }
}
