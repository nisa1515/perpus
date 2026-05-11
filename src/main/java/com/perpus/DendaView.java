package com.perpus;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.sql.*;

/**
 * Halaman Manajemen Denda.
 *
 * Fitur:
 *  - Tampilkan semua denda (anggota, buku, hari terlambat, total, status bayar)
 *  - Edit denda yang dipilih dari tabel
 *  - Tandai denda sebagai LUNAS dengan satu klik
 *  - Hapus record denda
 */
public class DendaView {

    private TableView<ObservableList<String>> tblDenda;
    private TextField tfIdPinjam, tfInfo, tfHari, tfTotal;
    private ComboBox<String> cbStatus;
    private Label lblInfo;
    private Integer editingId = null;

    public Node buildUI() {
        VBox page = ViewHelper.pageWrapper("💰 Manajemen Denda");

        // Kolom 0..8 tampil, kolom 9 = status_bayar raw (tersembunyi logika)
        tblDenda = ViewHelper.makeTable(
            new String[]{"ID Denda","ID Pinjam","Anggota","Buku","Tgl Pinjam","Tgl Kembali","Hari","Total","Status"},
            new double[]{ 70,       70,          150,      150,   100,         100,           70,    90,     110}
        );
        tblDenda.setOnMouseClicked(e -> { if (e.getClickCount() == 1) selectRow(); });
        VBox.setVgrow(tblDenda, Priority.ALWAYS);

        tfIdPinjam = ViewHelper.tf("(dari tabel)", 80);
        tfIdPinjam.setEditable(false);
        tfInfo     = ViewHelper.tf("(otomatis)", 240);
        tfInfo.setEditable(false);
        tfHari     = ViewHelper.tf("jumlah hari", 80);
        tfTotal    = ViewHelper.tf("total rupiah", 120);
        cbStatus   = ViewHelper.combo(130);
        cbStatus.getItems().addAll("belum", "sudah");

        lblInfo = new Label("");
        lblInfo.getStyleClass().add("info-label");

        HBox row1 = new HBox(10,
            ViewHelper.fieldRow("ID Pinjam", tfIdPinjam),
            ViewHelper.fieldRow("Anggota — Buku", tfInfo),
            ViewHelper.fieldRow("Hari Terlambat", tfHari),
            ViewHelper.fieldRow("Total Denda (Rp)", tfTotal),
            ViewHelper.fieldRow("Status Bayar", cbStatus)
        );

        Button btnSimpan = ViewHelper.btn("💾 Simpan Denda", "btn-primary");
        Button btnLunas  = ViewHelper.btn("✅ Tandai Lunas", "btn-success");
        Button btnHapus  = ViewHelper.btn("🗑 Hapus",        "btn-danger");
        Button btnBersih = ViewHelper.btn("✖ Bersih",       "btn-outline");
        btnSimpan.setOnAction(e -> saveDenda());
        btnLunas.setOnAction(e  -> bayarDenda());
        btnHapus.setOnAction(e  -> deleteDenda());
        btnBersih.setOnAction(e -> clearForm());

        HBox buttons = new HBox(8, btnSimpan, btnLunas, btnHapus, btnBersih, lblInfo);
        buttons.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

        Label hint = new Label("💡 Klik baris denda untuk memilih, lalu edit atau tandai lunas.");
        hint.setStyle("-fx-text-fill:#aaa; -fx-font-size:11px;");

        VBox formCard = ViewHelper.formCard(row1, buttons, hint);
        page.getChildren().addAll(formCard, tblDenda);

        loadDenda();
        return page;
    }

    // -------------------------------------------------------------------------
    // Data
    // -------------------------------------------------------------------------

    void loadDenda() {
        tblDenda.getItems().clear();
        try (Connection c = DB.getConnection();
             ResultSet rs = c.createStatement().executeQuery(
                "SELECT d.id_denda, d.id_pinjam, a.nama, b.judul, " +
                "p.tgl_pinjam, p.tgl_kembali, d.jumlah_hari, d.total_denda, d.status_bayar " +
                "FROM denda d " +
                "JOIN peminjaman p ON d.id_pinjam=p.id_pinjam " +
                "JOIN anggota a ON p.id_anggota=a.id_anggota " +
                "JOIN buku b ON p.id_buku=b.id_buku " +
                "ORDER BY d.id_denda DESC")) {
            while (rs.next()) {
                String raw  = rs.getString(9);
                String icon = "sudah".equals(raw) ? "✅ Sudah Bayar" : "❌ Belum Bayar";
                ObservableList<String> row = FXCollections.observableArrayList(
                    rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4),
                    rs.getString(5), rs.getString(6), rs.getString(7) + " hari",
                    "Rp " + String.format("%,.0f", rs.getDouble(8)),
                    icon, raw  // index 9 = raw status untuk logika
                );
                tblDenda.getItems().add(row);
            }
        } catch (Exception e) { ViewHelper.showError("Error", e.getMessage()); }
    }

    // -------------------------------------------------------------------------
    // CRUD
    // -------------------------------------------------------------------------

    private void saveDenda() {
        if (tfIdPinjam.getText().isEmpty()) {
            setInfo("⚠ Pilih data denda dari tabel!", false); return;
        }
        String hariStr  = tfHari.getText().trim();
        String totalStr = tfTotal.getText().trim().replace(",", "").replace("Rp", "").trim();
        if (hariStr.isEmpty() || totalStr.isEmpty()) {
            setInfo("⚠ Hari & total denda wajib diisi!", false); return;
        }

        try {
            int    hari   = Integer.parseInt(hariStr);
            double total  = Double.parseDouble(totalStr);
            String status = cbStatus.getValue() != null ? cbStatus.getValue() : "belum";
            int idPinjam  = Integer.parseInt(tfIdPinjam.getText());

            try (Connection c = DB.getConnection()) {
                if (editingId == null) {
                    PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO denda(id_pinjam,jumlah_hari,total_denda,status_bayar) VALUES(?,?,?,?)");
                    ps.setInt(1, idPinjam); ps.setInt(2, hari);
                    ps.setDouble(3, total); ps.setString(4, status);
                    ps.executeUpdate();
                    setInfo("✅ Denda ditambahkan!", true);
                } else {
                    PreparedStatement ps = c.prepareStatement(
                        "UPDATE denda SET jumlah_hari=?,total_denda=?,status_bayar=? WHERE id_denda=?");
                    ps.setInt(1, hari); ps.setDouble(2, total);
                    ps.setString(3, status); ps.setInt(4, editingId);
                    ps.executeUpdate();
                    setInfo("✅ Denda diperbarui!", true);
                }
                clearForm(); loadDenda();
            }
        } catch (NumberFormatException e) {
            setInfo("⚠ Hari & total harus berupa angka!", false);
        } catch (Exception e) { ViewHelper.showError("Error", e.getMessage()); }
    }

    private void bayarDenda() {
        ObservableList<String> sel = tblDenda.getSelectionModel().getSelectedItem();
        if (sel == null) { setInfo("⚠ Pilih data denda dulu!", false); return; }
        if ("sudah".equals(sel.get(9))) { setInfo("ℹ Denda sudah lunas.", null); return; }
        if (!ViewHelper.konfirmasi("Tandai denda " + sel.get(7) + " milik '" + sel.get(2) + "' sebagai LUNAS?")) return;
        try (Connection c = DB.getConnection();
             PreparedStatement ps = c.prepareStatement("UPDATE denda SET status_bayar='sudah' WHERE id_denda=?")) {
            ps.setInt(1, Integer.parseInt(sel.get(0))); ps.executeUpdate();
            clearForm(); loadDenda();
            setInfo("✅ Denda " + sel.get(7) + " ditandai LUNAS!", true);
        } catch (Exception e) { ViewHelper.showError("Error", e.getMessage()); }
    }

    private void deleteDenda() {
        ObservableList<String> sel = tblDenda.getSelectionModel().getSelectedItem();
        if (sel == null) { setInfo("⚠ Pilih data denda dulu!", false); return; }
        if (!ViewHelper.konfirmasi("Hapus denda anggota '" + sel.get(2) + "'?")) return;
        try (Connection c = DB.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM denda WHERE id_denda=?")) {
            ps.setInt(1, Integer.parseInt(sel.get(0))); ps.executeUpdate();
            clearForm(); loadDenda();
            setInfo("✅ Denda dihapus.", true);
        } catch (Exception e) { ViewHelper.showError("Error", e.getMessage()); }
    }

    private void selectRow() {
        ObservableList<String> sel = tblDenda.getSelectionModel().getSelectedItem();
        if (sel == null) return;
        editingId = Integer.parseInt(sel.get(0));
        tfIdPinjam.setText(sel.get(1));
        tfInfo.setText(sel.get(2) + " — " + sel.get(3));
        tfHari.setText(sel.get(6).replace(" hari", ""));
        tfTotal.setText(sel.get(7).replace("Rp ", "").replace(",", ""));
        cbStatus.setValue(sel.get(9));
        setInfo("✏ Mode edit — ubah lalu klik Simpan.", null);
    }

    private void clearForm() {
        editingId = null;
        tfIdPinjam.clear(); tfInfo.clear(); tfHari.clear(); tfTotal.clear();
        cbStatus.setValue(null);
        tblDenda.getSelectionModel().clearSelection();
        lblInfo.setText("");
    }

    private void setInfo(String msg, Boolean sukses) {
        lblInfo.setText(msg);
        if (sukses == null)   lblInfo.setStyle("-fx-text-fill:#e65100;");
        else if (sukses)      lblInfo.setStyle("-fx-text-fill:#2e7d32;");
        else                  lblInfo.setStyle("-fx-text-fill:#c62828;");
    }
}
