package com.perpus;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.sql.*;
import java.time.LocalDate;

/**
 * Halaman Peminjaman Buku.
 *
 * Fitur:
 *  - Catat peminjaman baru (pilih anggota & buku, set tanggal kembali)
 *  - Proses pengembalian + hitung denda otomatis jika terlambat (Rp 1.000/hari)
 *  - Tabel riwayat peminjaman lengkap
 */
public class PeminjamanView {

    private TableView<ObservableList<String>> tblPinjam;
    private ComboBox<String> cbAnggota, cbBuku;
    private TextField tfTglKembali;
    private Label lblInfo;

    public Node buildUI() {
        VBox page = ViewHelper.pageWrapper("🔄 Peminjaman Buku");

        // Tabel
        tblPinjam = ViewHelper.makeTable(
            new String[]{"ID", "Anggota", "Buku", "Tgl Pinjam", "Tgl Kembali", "Status", "Denda"},
            new double[]{ 50,  160,       180,    100,           100,           100,       90}
        );
        VBox.setVgrow(tblPinjam, Priority.ALWAYS);

        // Form peminjaman
        cbAnggota   = ViewHelper.combo(240);
        cbBuku      = ViewHelper.combo(300);
        tfTglKembali = ViewHelper.tf("YYYY-MM-DD", 130);
        tfTglKembali.setText(LocalDate.now().plusDays(14).toString());

        lblInfo = new Label("");
        lblInfo.getStyleClass().add("info-label");

        HBox row1 = new HBox(10,
            ViewHelper.fieldRow("Anggota *", cbAnggota),
            ViewHelper.fieldRow("Buku *", cbBuku),
            ViewHelper.fieldRow("Tgl Kembali Rencana", tfTglKembali)
        );

        Button btnPinjam     = ViewHelper.btn("📥 Catat Pinjam",      "btn-primary");
        Button btnKembalikan = ViewHelper.btn("📤 Proses Kembali",    "btn-success");
        Button btnRefresh    = ViewHelper.btn("🔄 Refresh",           "btn-outline");
        btnPinjam.setOnAction(e     -> pinjamBuku());
        btnKembalikan.setOnAction(e -> kembalikanBuku());
        btnRefresh.setOnAction(e    -> { loadAnggota(); loadBuku(); loadPinjam(); });

        HBox buttons = new HBox(8, btnPinjam, btnKembalikan, btnRefresh, lblInfo);
        buttons.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

        Label hint = new Label("💡 Klik baris untuk memilih peminjaman, lalu klik Proses Kembali.");
        hint.setStyle("-fx-text-fill:#aaa; -fx-font-size:11px;");

        VBox formCard = ViewHelper.formCard(row1, buttons, hint);
        page.getChildren().addAll(formCard, tblPinjam);

        loadAnggota();
        loadBuku();
        loadPinjam();
        return page;
    }

    // -------------------------------------------------------------------------
    // Load Data
    // -------------------------------------------------------------------------

    void loadAnggota() {
        cbAnggota.getItems().clear();
        try (Connection c = DB.getConnection();
             ResultSet rs = c.createStatement().executeQuery(
                "SELECT id_anggota, kode_anggota, nama FROM anggota ORDER BY nama")) {
            while (rs.next())
                cbAnggota.getItems().add(rs.getInt(1) + "|" + rs.getString(2) + " - " + rs.getString(3));
        } catch (Exception ignored) {}
    }

    void loadBuku() {
        cbBuku.getItems().clear();
        try (Connection c = DB.getConnection();
             ResultSet rs = c.createStatement().executeQuery(
                "SELECT id_buku, kode_buku, judul, stok FROM buku WHERE stok>0 ORDER BY judul")) {
            while (rs.next())
                cbBuku.getItems().add(rs.getInt(1) + "|" + rs.getString(2) + " - " +
                    rs.getString(3) + " [Stok:" + rs.getInt(4) + "]");
        } catch (Exception ignored) {}
    }

    void loadPinjam() {
        tblPinjam.getItems().clear();
        try (Connection c = DB.getConnection();
             ResultSet rs = c.createStatement().executeQuery(
                "SELECT p.id_pinjam, a.nama, b.judul, p.tgl_pinjam, p.tgl_kembali, p.status, " +
                "IFNULL(d.total_denda,0) FROM peminjaman p " +
                "JOIN anggota a ON p.id_anggota=a.id_anggota " +
                "JOIN buku b ON p.id_buku=b.id_buku " +
                "LEFT JOIN denda d ON p.id_pinjam=d.id_pinjam ORDER BY p.id_pinjam DESC")) {
            while (rs.next())
                tblPinjam.getItems().add(FXCollections.observableArrayList(
                    rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4),
                    rs.getString(5), rs.getString(6),
                    "Rp " + String.format("%,.0f", rs.getDouble(7))));
        } catch (Exception e) { ViewHelper.showError("Error", e.getMessage()); }
    }

    // -------------------------------------------------------------------------
    // Aksi
    // -------------------------------------------------------------------------

    private void pinjamBuku() {
        if (cbAnggota.getValue() == null || cbBuku.getValue() == null) {
            setInfo("⚠ Pilih anggota & buku!", false); return;
        }
        if (tfTglKembali.getText().trim().isEmpty()) {
            setInfo("⚠ Isi tanggal kembali rencana!", false); return;
        }

        try (Connection c = DB.getConnection()) {
            int idAnggota = Integer.parseInt(cbAnggota.getValue().split("\\|")[0]);
            int idBuku    = Integer.parseInt(cbBuku.getValue().split("\\|")[0]);

            PreparedStatement ps = c.prepareStatement(
                "INSERT INTO peminjaman(id_anggota,id_buku,id_user,tgl_pinjam,tgl_kembali,status) " +
                "VALUES(?,?,?,?,?,?)");
            ps.setInt(1, idAnggota); ps.setInt(2, idBuku); ps.setInt(3, MainApp.loggedId);
            ps.setString(4, LocalDate.now().toString());
            ps.setString(5, tfTglKembali.getText().trim());
            ps.setString(6, "dipinjam");
            ps.executeUpdate();

            c.createStatement().executeUpdate("UPDATE buku SET stok=stok-1 WHERE id_buku=" + idBuku);

            setInfo("✅ Peminjaman berhasil dicatat!", true);
            tfTglKembali.setText(LocalDate.now().plusDays(14).toString());
            loadBuku(); loadPinjam();
        } catch (Exception e) { ViewHelper.showError("Error", e.getMessage()); }
    }

    private void kembalikanBuku() {
        ObservableList<String> sel = tblPinjam.getSelectionModel().getSelectedItem();
        if (sel == null) { setInfo("⚠ Pilih data peminjaman dari tabel!", false); return; }
        if ("dikembalikan".equals(sel.get(5))) { setInfo("ℹ Buku sudah dikembalikan.", null); return; }

        int idPinjam = Integer.parseInt(sel.get(0));

        try (Connection c = DB.getConnection()) {
            LocalDate tglRencana = LocalDate.parse(sel.get(4));
            LocalDate today      = LocalDate.now();
            String status = today.isAfter(tglRencana) ? "terlambat" : "dikembalikan";

            PreparedStatement ps = c.prepareStatement(
                "UPDATE peminjaman SET tgl_kembali_aktual=?, status=? WHERE id_pinjam=?");
            ps.setString(1, today.toString()); ps.setString(2, status); ps.setInt(3, idPinjam);
            ps.executeUpdate();

            PreparedStatement psStok = c.prepareStatement(
                "UPDATE buku b JOIN peminjaman p ON b.id_buku=p.id_buku SET b.stok=b.stok+1 WHERE p.id_pinjam=?");
            psStok.setInt(1, idPinjam); psStok.executeUpdate();

            if ("terlambat".equals(status)) {
                long hari  = today.toEpochDay() - tglRencana.toEpochDay();
                double denda = hari * 1000;
                PreparedStatement psDenda = c.prepareStatement(
                    "INSERT INTO denda(id_pinjam,jumlah_hari,total_denda,status_bayar) VALUES(?,?,?,'belum') " +
                    "ON DUPLICATE KEY UPDATE jumlah_hari=VALUES(jumlah_hari),total_denda=VALUES(total_denda)");
                psDenda.setInt(1, idPinjam); psDenda.setLong(2, hari); psDenda.setDouble(3, denda);
                psDenda.executeUpdate();
                setInfo("⚠ Terlambat " + hari + " hari. Denda: Rp " + String.format("%,.0f", denda), false);
            } else {
                setInfo("✅ Dikembalikan tepat waktu!", true);
            }

            loadBuku(); loadPinjam();
        } catch (Exception e) { ViewHelper.showError("Error", e.getMessage()); }
    }

    private void setInfo(String msg, Boolean sukses) {
        lblInfo.setText(msg);
        if (sukses == null)   lblInfo.setStyle("-fx-text-fill:#e65100;");
        else if (sukses)      lblInfo.setStyle("-fx-text-fill:#2e7d32;");
        else                  lblInfo.setStyle("-fx-text-fill:#c62828;");
    }
}
