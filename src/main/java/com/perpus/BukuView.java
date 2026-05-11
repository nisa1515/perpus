package com.perpus;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.sql.*;

/**
 * Halaman Manajemen Buku.
 *
 * Fitur:
 *  - Tampilkan daftar buku dalam tabel (Kode, Judul, Pengarang, Penerbit, Tahun, Kategori, Rak, Stok)
 *  - Tambah buku baru dengan validasi kode unik & kapasitas rak
 *  - Edit buku (klik baris tabel → isi form)
 *  - Hapus buku yang dipilih
 *  - Bersihkan form (reset ke mode tambah baru)
 */
public class BukuView {

    // ---- State edit ----
    /** null = mode tambah baru; non-null = kode buku yang sedang diedit */
    private String editingKodeBuku = null;

    // ---- Komponen UI ----
    private TableView<ObservableList<String>> tblBuku;
    private TextField tfKode, tfJudul, tfPengarang, tfPenerbit, tfTahun, tfStok;
    private ComboBox<String> cbKategori, cbRak;
    private Label lblInfo;

    // -------------------------------------------------------------------------
    // Build UI
    // -------------------------------------------------------------------------

    public Node buildUI() {
        VBox page = ViewHelper.pageWrapper("📖 Manajemen Buku");

        // ---- Tabel ----
        tblBuku = ViewHelper.makeTable(
            new String[]{"Kode","Judul","Pengarang","Penerbit","Tahun","Kategori","Rak","Stok"},
            new double[]{ 90,   200,    130,        130,       70,     120,       80,   60}
        );
        tblBuku.setOnMouseClicked(e -> { if (e.getClickCount() == 1) selectRow(); });
        VBox.setVgrow(tblBuku, Priority.ALWAYS);

        // ---- Form ----
        tfKode      = ViewHelper.tf("mis. BK-001", 120);
        tfJudul     = ViewHelper.tf("Judul buku", 260);
        tfPengarang = ViewHelper.tf("Nama pengarang", 180);
        tfPenerbit  = ViewHelper.tf("Nama penerbit", 180);
        tfTahun     = ViewHelper.tf("2024", 80);
        tfStok      = ViewHelper.tf("1", 80);
        cbKategori  = ViewHelper.combo(180);
        cbRak       = ViewHelper.combo(220);

        lblInfo = new Label("");
        lblInfo.getStyleClass().add("info-label");

        // Baris pertama
        HBox row1 = new HBox(10,
            ViewHelper.fieldRow("Kode Buku *", tfKode),
            ViewHelper.fieldRow("Judul *", tfJudul),
            ViewHelper.fieldRow("Pengarang", tfPengarang)
        );
        // Baris kedua
        HBox row2 = new HBox(10,
            ViewHelper.fieldRow("Penerbit", tfPenerbit),
            ViewHelper.fieldRow("Tahun", tfTahun),
            ViewHelper.fieldRow("Stok", tfStok),
            ViewHelper.fieldRow("Kategori *", cbKategori),
            ViewHelper.fieldRow("Rak *", cbRak)
        );
        row2.setAlignment(javafx.geometry.Pos.BOTTOM_LEFT);

        // Tombol aksi
        Button btnSimpan = ViewHelper.btn("💾 Simpan", "btn-primary");
        Button btnHapus  = ViewHelper.btn("🗑 Hapus",  "btn-danger");
        Button btnBersih = ViewHelper.btn("✖ Bersih", "btn-outline");
        btnSimpan.setOnAction(e -> saveBuku());
        btnHapus.setOnAction(e  -> deleteBuku());
        btnBersih.setOnAction(e -> clearForm());

        HBox buttons = new HBox(8, btnSimpan, btnHapus, btnBersih, lblInfo);
        buttons.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

        VBox formCard = ViewHelper.formCard(row1, row2, buttons);

        page.getChildren().addAll(formCard, tblBuku);
        VBox.setVgrow(tblBuku, Priority.ALWAYS);

        // Muat data awal
        loadKategori();
        loadRak();
        loadBuku();

        return page;
    }

    // -------------------------------------------------------------------------
    // Load Data
    // -------------------------------------------------------------------------

    private void loadBuku() {
        tblBuku.getItems().clear();
        try (Connection c = DB.getConnection();
             ResultSet rs = c.createStatement().executeQuery(
                "SELECT b.kode_buku,b.judul,b.pengarang,b.penerbit,b.tahun_terbit," +
                "k.nama_kategori,r.kode_rak,b.stok FROM buku b " +
                "JOIN kategori_buku k ON b.id_kategori=k.id_kategori " +
                "JOIN rak r ON b.id_rak=r.id_rak ORDER BY b.judul")) {
            while (rs.next())
                tblBuku.getItems().add(FXCollections.observableArrayList(
                    rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4),
                    rs.getString(5), rs.getString(6), rs.getString(7), rs.getString(8)));
        } catch (Exception e) { ViewHelper.showError("Error", e.getMessage()); }
    }

    private void loadKategori() {
        cbKategori.getItems().clear();
        try (Connection c = DB.getConnection();
             ResultSet rs = c.createStatement().executeQuery(
                "SELECT id_kategori, nama_kategori FROM kategori_buku ORDER BY nama_kategori")) {
            while (rs.next())
                cbKategori.getItems().add(rs.getInt(1) + "|" + rs.getString(2));
        } catch (Exception ignored) {}
    }

    private void loadRak() {
        cbRak.getItems().clear();
        try (Connection c = DB.getConnection();
             ResultSet rs = c.createStatement().executeQuery(
                "SELECT r.id_rak, r.kode_rak, r.lokasi, r.kapasitas, " +
                "COALESCE(COUNT(b.id_buku),0) AS terisi " +
                "FROM rak r LEFT JOIN buku b ON b.id_rak=r.id_rak " +
                "GROUP BY r.id_rak ORDER BY r.kode_rak")) {
            while (rs.next()) {
                int sisa = rs.getInt(4) - rs.getInt(5);
                cbRak.getItems().add(rs.getInt(1) + "|" + rs.getString(2) +
                    " - " + rs.getString(3) + " [Sisa: " + sisa + "/" + rs.getInt(4) + "]");
            }
        } catch (Exception ignored) {}
    }

    // -------------------------------------------------------------------------
    // CRUD
    // -------------------------------------------------------------------------

    private void saveBuku() {
        String kode  = tfKode.getText().trim().toUpperCase();
        String judul = tfJudul.getText().trim();
        if (kode.isEmpty() || judul.isEmpty()) {
            setInfo("⚠ Kode & Judul wajib diisi!", false); return;
        }
        if (cbKategori.getValue() == null || cbRak.getValue() == null) {
            setInfo("⚠ Pilih Kategori dan Rak!", false); return;
        }

        try (Connection c = DB.getConnection()) {
            int idKat = Integer.parseInt(cbKategori.getValue().split("\\|")[0]);
            int idRak = Integer.parseInt(cbRak.getValue().split("\\|")[0]);
            boolean isEdit = editingKodeBuku != null;

            // Cek kode duplikat
            PreparedStatement cekPs = c.prepareStatement(
                "SELECT id_buku FROM buku WHERE UPPER(TRIM(kode_buku))=?");
            cekPs.setString(1, kode);
            ResultSet cek = cekPs.executeQuery();
            if (cek.next()) {
                boolean milikSendiri = isEdit && editingKodeBuku.toUpperCase().equals(kode);
                if (!milikSendiri) {
                    setInfo("❌ Kode '" + kode + "' sudah dipakai buku lain!", false); return;
                }
            }

            if (!isEdit) {
                // Cek kapasitas rak
                ResultSet rsKap = c.createStatement().executeQuery(
                    "SELECT r.kapasitas, COALESCE(COUNT(b.id_buku),0) " +
                    "FROM rak r LEFT JOIN buku b ON b.id_rak=r.id_rak " +
                    "WHERE r.id_rak=" + idRak + " GROUP BY r.id_rak");
                if (rsKap.next() && rsKap.getInt(2) >= rsKap.getInt(1)) {
                    setInfo("❌ Rak penuh! Pilih rak lain.", false); return;
                }

                PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO buku(id_kategori,id_rak,kode_buku,judul,pengarang," +
                    "penerbit,tahun_terbit,stok) VALUES(?,?,?,?,?,?,?,?)");
                ps.setInt(1, idKat); ps.setInt(2, idRak);
                ps.setString(3, kode); ps.setString(4, judul);
                ps.setString(5, tfPengarang.getText().trim());
                ps.setString(6, tfPenerbit.getText().trim());
                ps.setString(7, tfTahun.getText().trim().isEmpty() ? "2024" : tfTahun.getText().trim());
                ps.setInt(8, tfStok.getText().trim().isEmpty() ? 1 : Integer.parseInt(tfStok.getText().trim()));
                ps.executeUpdate();
                setInfo("✅ Buku berhasil ditambahkan!", true);
            } else {
                PreparedStatement ps = c.prepareStatement(
                    "UPDATE buku SET id_kategori=?,id_rak=?,kode_buku=?,judul=?," +
                    "pengarang=?,penerbit=?,tahun_terbit=?,stok=? WHERE UPPER(TRIM(kode_buku))=?");
                ps.setInt(1, idKat); ps.setInt(2, idRak);
                ps.setString(3, kode); ps.setString(4, judul);
                ps.setString(5, tfPengarang.getText().trim());
                ps.setString(6, tfPenerbit.getText().trim());
                ps.setString(7, tfTahun.getText().trim().isEmpty() ? "2024" : tfTahun.getText().trim());
                ps.setInt(8, tfStok.getText().trim().isEmpty() ? 1 : Integer.parseInt(tfStok.getText().trim()));
                ps.setString(9, editingKodeBuku.toUpperCase());
                ps.executeUpdate();
                setInfo("✅ Data buku berhasil diperbarui!", true);
            }
            clearForm();
            loadBuku();
            loadRak();
        } catch (Exception e) { ViewHelper.showError("Error", e.getMessage()); }
    }

    private void deleteBuku() {
        ObservableList<String> sel = tblBuku.getSelectionModel().getSelectedItem();
        if (sel == null) { setInfo("⚠ Pilih buku dulu!", false); return; }
        if (!ViewHelper.konfirmasi("Hapus buku \"" + sel.get(1) + "\"?")) return;
        try (Connection c = DB.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM buku WHERE kode_buku=?")) {
            ps.setString(1, sel.get(0)); ps.executeUpdate();
            clearForm(); loadBuku(); loadRak();
            setInfo("✅ Buku berhasil dihapus.", true);
        } catch (Exception e) { ViewHelper.showError("Error", e.getMessage()); }
    }

    private void selectRow() {
        ObservableList<String> sel = tblBuku.getSelectionModel().getSelectedItem();
        if (sel == null) return;
        editingKodeBuku = sel.get(0);
        tfKode.setText(sel.get(0));
        tfJudul.setText(sel.get(1));
        tfPengarang.setText(sel.get(2));
        tfPenerbit.setText(sel.get(3));
        tfTahun.setText(sel.get(4));
        tfStok.setText(sel.get(7));
        for (String k : cbKategori.getItems()) if (k.contains(sel.get(5))) { cbKategori.setValue(k); break; }
        for (String r : cbRak.getItems())      if (r.contains(sel.get(6))) { cbRak.setValue(r);      break; }
        setInfo("✏ Mode edit — ubah data lalu klik Simpan.", null);
    }

    private void clearForm() {
        editingKodeBuku = null;
        tfKode.clear(); tfJudul.clear(); tfPengarang.clear();
        tfPenerbit.clear(); tfTahun.clear(); tfStok.clear();
        cbKategori.setValue(null); cbRak.setValue(null);
        tblBuku.getSelectionModel().clearSelection();
        lblInfo.setText("");
    }

    // -------------------------------------------------------------------------
    // Helper UI
    // -------------------------------------------------------------------------

    /** Boolean: true=hijau sukses, false=merah error, null=oranye info */
    private void setInfo(String msg, Boolean sukses) {
        lblInfo.setText(msg);
        if (sukses == null)   lblInfo.setStyle("-fx-text-fill:#e65100;");
        else if (sukses)      lblInfo.setStyle("-fx-text-fill:#2e7d32;");
        else                  lblInfo.setStyle("-fx-text-fill:#c62828;");
    }
}
