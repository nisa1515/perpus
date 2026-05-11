package com.perpus;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;

import java.awt.Desktop;
import java.net.URI;
import java.net.URL;
import java.sql.*;
import java.time.LocalDate;
import java.util.ResourceBundle;

public class MainController implements Initializable {

    @FXML Label lblWelcome;

    // === SIDEBAR BUTTONS ===
    @FXML Button btnNavBuku, btnNavAnggota, btnNavPeminjaman, btnNavKategori, btnNavRak;

    // === PAGES ===
    @FXML VBox pageBuku, pageAnggota, pagePeminjaman, pageKategori, pageRak;

    // === BUKU ===
    @FXML TableView<ObservableList<String>> tblBuku;
    @FXML TextField tfKodeBuku, tfJudul, tfPengarang, tfPenerbit, tfTahun, tfStokBuku;
    @FXML ComboBox<String> cbKatBuku, cbRak;

    // === ANGGOTA ===
    @FXML TableView<ObservableList<String>> tblAnggota;
    @FXML TextField tfKodeAnggota, tfNamaAnggota, tfAlamat, tfTelp;

    // === PEMINJAMAN ===
    @FXML ComboBox<String> cbAnggota, cbBuku;
    @FXML TextField tfTglKembali;
    @FXML TableView<ObservableList<String>> tblPinjam;

    // === KATEGORI ===
    @FXML TableView<ObservableList<String>> tblKategori;
    @FXML TextField tfNamaKategori;
    @FXML Label lblKategoriInfo;
    private Integer editingIdKategori = null;
    private String editingKodeBuku = null; // null = mode tambah baru (diset di selectBuku, direset di clearBukuForm)

    // === RAK ===
    @FXML TableView<ObservableList<String>> tblRak;
    @FXML TextField tfKodeRak, tfLokasiRak, tfKapasitasRak;
    @FXML Label lblRakInfo;
    private Integer editingIdRak = null;

    // === DENDA ===
    @FXML TableView<ObservableList<String>> tblDenda;
    @FXML TextField tfDendaIdPinjam, tfDendaInfo, tfDendaHari, tfDendaTotal;
    @FXML ComboBox<String> cbStatusBayar;
    @FXML Label lblDendaInfo;
    @FXML Button btnNavDenda;
    @FXML VBox pageDenda;
    private Integer editingIdDenda = null;

    // =========================================================
    @Override
    public void initialize(URL url, ResourceBundle rb) {
        lblWelcome.setText("Halo, " + MainApp.loggedUser + " (" + MainApp.loggedRole + ")");
        loadKategoriBuku(); loadRak();
        loadBuku(); loadAnggota(); loadPeminjaman();
        loadKategoriTable(); loadRakTable();
        cbStatusBayar.setItems(FXCollections.observableArrayList("belum","sudah"));
        loadDendaTable();
        cbAnggota.setItems(FXCollections.observableArrayList()); refreshCbAnggota();
        cbBuku.setItems(FXCollections.observableArrayList());    refreshCbBuku();
        tfTglKembali.setText(LocalDate.now().plusDays(14).toString());
        setActiveNav(btnNavBuku);
    }

    // =========================================================
    // SIDEBAR NAVIGATION
    // =========================================================

    private void showPage(VBox page) {
        for (VBox p : new VBox[]{pageBuku, pageAnggota, pagePeminjaman, pageKategori, pageRak, pageDenda}) {
            p.setVisible(false); p.setManaged(false);
        }
        page.setVisible(true); page.setManaged(true);
    }

    private void setActiveNav(Button active) {
        for (Button b : new Button[]{btnNavBuku, btnNavAnggota, btnNavPeminjaman, btnNavKategori, btnNavRak, btnNavDenda})
            b.getStyleClass().setAll("sidebar-btn");
        active.getStyleClass().setAll("sidebar-btn", "sidebar-btn-active");
    }

    @FXML void showBuku()       { showPage(pageBuku);       setActiveNav(btnNavBuku); }
    @FXML void showAnggota()    { showPage(pageAnggota);    setActiveNav(btnNavAnggota); }
    @FXML void showPeminjaman() { showPage(pagePeminjaman); setActiveNav(btnNavPeminjaman); }
    @FXML void showKategori()   { showPage(pageKategori);   setActiveNav(btnNavKategori); loadKategoriTable(); }
    @FXML void showRak()        { showPage(pageRak);        setActiveNav(btnNavRak);      loadRakTable(); }
    @FXML void showDenda()      { showPage(pageDenda);      setActiveNav(btnNavDenda);    loadDendaTable(); }

    // =========================================================
    // BUKU
    // =========================================================

    void loadBuku() {
        tblBuku.getColumns().clear(); tblBuku.getItems().clear();
        String[] cols = {"Kode","Judul","Pengarang","Penerbit","Tahun","Kategori","Rak","Stok"};
        for (int i = 0; i < cols.length; i++) {
            final int idx = i;
            TableColumn<ObservableList<String>, String> col = new TableColumn<>(cols[i]);
            col.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().get(idx)));
            col.setPrefWidth(idx==1?200:90);
            tblBuku.getColumns().add(col);
        }
        try (Connection c = DB.getConnection();
             ResultSet rs = c.createStatement().executeQuery(
                "SELECT b.kode_buku,b.judul,b.pengarang,b.penerbit,b.tahun_terbit," +
                "k.nama_kategori,r.kode_rak,b.stok FROM buku b " +
                "JOIN kategori_buku k ON b.id_kategori=k.id_kategori " +
                "JOIN rak r ON b.id_rak=r.id_rak ORDER BY b.judul")) {
            while (rs.next())
                tblBuku.getItems().add(FXCollections.observableArrayList(
                    rs.getString(1),rs.getString(2),rs.getString(3),rs.getString(4),
                    rs.getString(5),rs.getString(6),rs.getString(7),rs.getString(8)));
        } catch (Exception e) { showAlert("Error", e.getMessage()); }
    }

    void loadKategoriBuku() {
        cbKatBuku.getItems().clear();
        try (Connection c = DB.getConnection();
             ResultSet rs = c.createStatement().executeQuery("SELECT id_kategori,nama_kategori FROM kategori_buku ORDER BY nama_kategori")) {
            while (rs.next()) cbKatBuku.getItems().add(rs.getInt(1)+"|"+rs.getString(2));
        } catch (Exception e) {}
    }

    void loadRak() {
        // Tampilkan rak beserta sisa kapasitas supaya user tahu mana yang masih bisa
        cbRak.getItems().clear();
        try (Connection c = DB.getConnection();
             ResultSet rs = c.createStatement().executeQuery(
                "SELECT r.id_rak, r.kode_rak, r.lokasi, r.kapasitas, " +
                "COALESCE(COUNT(b.id_buku),0) AS terisi " +
                "FROM rak r LEFT JOIN buku b ON b.id_rak=r.id_rak " +
                "GROUP BY r.id_rak ORDER BY r.kode_rak")) {
            while (rs.next()) {
                int kapasitas = rs.getInt(4);
                int terisi    = rs.getInt(5);
                int sisa      = kapasitas - terisi;
                String label  = rs.getInt(1)+"|"+rs.getString(2)+" - "+rs.getString(3)+
                                " [Sisa: "+sisa+"/"+kapasitas+"]";
                cbRak.getItems().add(label);
            }
        } catch (Exception e) {}
    }

    @FXML
    void saveBuku() {
        if (tfKodeBuku.getText().isEmpty() || tfJudul.getText().isEmpty()) {
            showAlert("Peringatan","Kode & Judul wajib!"); return;
        }
        if (cbKatBuku.getValue()==null || cbRak.getValue()==null) {
            showAlert("Peringatan","Pilih Kategori dan Rak!"); return;
        }
        // Normalisasi kode: hapus spasi di kiri-kanan, jadikan UPPERCASE
        // Tujuan: "bk-001", "BK-001", " BK-001 " dianggap sama semua
        String kodeBuku = tfKodeBuku.getText().trim().toUpperCase();
        if (kodeBuku.isEmpty()) { showAlert("Peringatan","Kode Buku tidak boleh kosong!"); return; }

        try (Connection c = DB.getConnection()) {
            int idKat = Integer.parseInt(cbKatBuku.getValue().split("\\|")[0]);
            int idRak = Integer.parseInt(cbRak.getValue().split("\\|")[0]);

            // editingKodeBuku = null  → mode TAMBAH BARU
            // editingKodeBuku = "..." → mode EDIT buku yang dipilih dari tabel
            boolean isEdit = editingKodeBuku != null;

            // Cek duplikat kode menggunakan UPPER() di SQL supaya case-insensitive
            // Contoh: "BK-001" dan "bk-001" dan "Bk-001" semuanya dianggap sama
            PreparedStatement cekPs = c.prepareStatement(
                "SELECT id_buku FROM buku WHERE UPPER(TRIM(kode_buku)) = ?");
            cekPs.setString(1, kodeBuku);
            ResultSet cekKode = cekPs.executeQuery();
            if (cekKode.next()) {
                // Ada buku dengan kode yang sama di DB
                // Kalau mode EDIT dan kode yang sama adalah milik buku ini sendiri → boleh lanjut
                // Kalau mode TAMBAH BARU atau kode milik buku LAIN → tolak!
                boolean kodeMilikSendiri = isEdit && editingKodeBuku.toUpperCase().equals(kodeBuku);
                if (!kodeMilikSendiri) {
                    showAlert("❌ Kode Sudah Dipakai!",
                        "Kode Buku '" + kodeBuku + "' sudah digunakan buku lain!\n\n" +
                        "Gunakan kode yang berbeda.\n" +
                        "Jika ingin mengedit buku ini, klik dulu barisnya di tabel.");
                    return;
                }
            }

            if (!isEdit) {
                // Cek kapasitas rak sebelum INSERT baru
                ResultSet rsKap = c.createStatement().executeQuery(
                    "SELECT r.kapasitas, COALESCE(COUNT(b.id_buku),0) AS terisi " +
                    "FROM rak r LEFT JOIN buku b ON b.id_rak=r.id_rak " +
                    "WHERE r.id_rak="+idRak+" GROUP BY r.id_rak");
                if (rsKap.next()) {
                    int kapasitas = rsKap.getInt(1);
                    int terisi    = rsKap.getInt(2);
                    if (terisi >= kapasitas) {
                        showAlert("Rak Penuh!",
                            "Rak ini sudah penuh ("+terisi+"/"+kapasitas+" buku).\n" +
                            "Silakan pilih rak lain atau tambah kapasitas rak.");
                        return;
                    }
                }
                // INSERT buku baru — kode sudah dipastikan unik di atas
                PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO buku(id_kategori,id_rak,kode_buku,judul,pengarang,penerbit,tahun_terbit,stok) " +
                    "VALUES(?,?,?,?,?,?,?,?)");
                ps.setInt(1,idKat); ps.setInt(2,idRak);
                ps.setString(3,kodeBuku); ps.setString(4,tfJudul.getText().trim());
                ps.setString(5,tfPengarang.getText().trim()); ps.setString(6,tfPenerbit.getText().trim());
                ps.setString(7,tfTahun.getText().trim().isEmpty()?"2024":tfTahun.getText().trim());
                ps.setInt(8,tfStokBuku.getText().trim().isEmpty()?1:Integer.parseInt(tfStokBuku.getText().trim()));
                ps.executeUpdate();
                showInfo("✅ Buku berhasil ditambahkan!");
            } else {
                // UPDATE buku yang sudah ada — pakai editingKodeBuku sebagai kunci pencarian
                PreparedStatement ps = c.prepareStatement(
                    "UPDATE buku SET id_kategori=?,id_rak=?,kode_buku=?,judul=?," +
                    "pengarang=?,penerbit=?,tahun_terbit=?,stok=? " +
                    "WHERE UPPER(TRIM(kode_buku))=?");
                ps.setInt(1,idKat); ps.setInt(2,idRak);
                ps.setString(3,kodeBuku); ps.setString(4,tfJudul.getText().trim());
                ps.setString(5,tfPengarang.getText().trim()); ps.setString(6,tfPenerbit.getText().trim());
                ps.setString(7,tfTahun.getText().trim().isEmpty()?"2024":tfTahun.getText().trim());
                ps.setInt(8,tfStokBuku.getText().trim().isEmpty()?1:Integer.parseInt(tfStokBuku.getText().trim()));
                ps.setString(9,editingKodeBuku.toUpperCase());
                ps.executeUpdate();
                showInfo("✅ Data buku berhasil diperbarui!");
            }
            clearBukuForm(); loadBuku(); loadRak(); refreshCbBuku();
        } catch (Exception e) { showAlert("Error", e.getMessage()); }
    }

    @FXML
    void deleteBuku() {
        ObservableList<String> sel = tblBuku.getSelectionModel().getSelectedItem();
        if (sel==null) { showAlert("Peringatan","Pilih buku dulu!"); return; }
        if (!konfirmasi("Hapus buku \""+sel.get(1)+"\"?")) return;
        try (Connection c = DB.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM buku WHERE kode_buku=?")) {
            ps.setString(1,sel.get(0)); ps.executeUpdate();
            loadBuku(); loadRak(); refreshCbBuku();
        } catch (Exception e) { showAlert("Error",e.getMessage()); }
    }

    @FXML
    void selectBuku() {
        ObservableList<String> sel = tblBuku.getSelectionModel().getSelectedItem();
        if (sel==null) return;
        editingKodeBuku = sel.get(0); // tandai mode EDIT dengan kode buku yang dipilih
        tfKodeBuku.setText(sel.get(0)); tfJudul.setText(sel.get(1));
        tfPengarang.setText(sel.get(2)); tfPenerbit.setText(sel.get(3));
        tfTahun.setText(sel.get(4)); tfStokBuku.setText(sel.get(7));
        for (String k : cbKatBuku.getItems()) if (k.contains(sel.get(5))) { cbKatBuku.setValue(k); break; }
        for (String r : cbRak.getItems())    if (r.contains(sel.get(6))) { cbRak.setValue(r);    break; }
    }

    void clearBukuForm() {
        editingKodeBuku = null; // kembali ke mode tambah baru
        tfKodeBuku.clear(); tfJudul.clear(); tfPengarang.clear();
        tfPenerbit.clear(); tfTahun.clear(); tfStokBuku.clear();
        cbKatBuku.setValue(null); cbRak.setValue(null);
        tblBuku.getSelectionModel().clearSelection();
    }
    @FXML void clearBukuForm2() { clearBukuForm(); }

    // =========================================================
    // ANGGOTA
    // =========================================================

    void loadAnggota() {
        tblAnggota.getColumns().clear(); tblAnggota.getItems().clear();
        String[] cols = {"Kode","Nama","Alamat","No. Telp","Tgl Daftar"};
        for (int i = 0; i < cols.length; i++) {
            final int idx = i;
            TableColumn<ObservableList<String>, String> col = new TableColumn<>(cols[i]);
            col.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().get(idx)));
            col.setPrefWidth(idx==2?200:120);
            tblAnggota.getColumns().add(col);
        }
        try (Connection c = DB.getConnection();
             ResultSet rs = c.createStatement().executeQuery(
                "SELECT kode_anggota,nama,alamat,no_telp,tgl_daftar FROM anggota ORDER BY nama")) {
            while (rs.next()) tblAnggota.getItems().add(FXCollections.observableArrayList(
                rs.getString(1),rs.getString(2),rs.getString(3),rs.getString(4),rs.getString(5)));
        } catch (Exception e) { showAlert("Error",e.getMessage()); }
    }

    @FXML
    void saveAnggota() {
        if (tfKodeAnggota.getText().isEmpty()||tfNamaAnggota.getText().isEmpty()) {
            showAlert("Peringatan","Kode & Nama wajib!"); return;
        }
        // Cek kode duplikat saat INSERT baru
        try (Connection c = DB.getConnection()) {
            ResultSet cek = c.createStatement().executeQuery(
                "SELECT kode_anggota FROM anggota WHERE kode_anggota='"+tfKodeAnggota.getText()+"'");
            // Hanya blok jika bukan dari pilihan tabel (edit)
            boolean isEdit = tblAnggota.getSelectionModel().getSelectedItem()!=null &&
                tblAnggota.getSelectionModel().getSelectedItem().get(0).equals(tfKodeAnggota.getText());
            if (cek.next() && !isEdit) {
                showAlert("Kode Duplikat","Kode Anggota '"+tfKodeAnggota.getText()+"' sudah dipakai!"); return;
            }
            PreparedStatement ps = c.prepareStatement(
                "INSERT INTO anggota(kode_anggota,nama,alamat,no_telp,tgl_daftar) VALUES(?,?,?,?,?) " +
                "ON DUPLICATE KEY UPDATE nama=VALUES(nama),alamat=VALUES(alamat),no_telp=VALUES(no_telp)");
            ps.setString(1,tfKodeAnggota.getText()); ps.setString(2,tfNamaAnggota.getText());
            ps.setString(3,tfAlamat.getText()); ps.setString(4,tfTelp.getText());
            ps.setString(5,LocalDate.now().toString()); ps.executeUpdate();
            clearAnggotaForm(); loadAnggota(); refreshCbAnggota();
            showInfo("Anggota berhasil disimpan!");
        } catch (Exception e) { showAlert("Error",e.getMessage()); }
    }

    @FXML
    void deleteAnggota() {
        ObservableList<String> sel = tblAnggota.getSelectionModel().getSelectedItem();
        if (sel==null) { showAlert("Peringatan","Pilih anggota!"); return; }
        if (!konfirmasi("Hapus anggota \""+sel.get(1)+"\"?")) return;
        try (Connection c = DB.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM anggota WHERE kode_anggota=?")) {
            ps.setString(1,sel.get(0)); ps.executeUpdate();
            loadAnggota(); refreshCbAnggota();
        } catch (Exception e) { showAlert("Error",e.getMessage()); }
    }

    @FXML
    void selectAnggota() {
        ObservableList<String> sel = tblAnggota.getSelectionModel().getSelectedItem();
        if (sel==null) return;
        tfKodeAnggota.setText(sel.get(0)); tfNamaAnggota.setText(sel.get(1));
        tfAlamat.setText(sel.get(2)); tfTelp.setText(sel.get(3));
    }

    void clearAnggotaForm() {
        tfKodeAnggota.clear(); tfNamaAnggota.clear(); tfAlamat.clear(); tfTelp.clear();
        tblAnggota.getSelectionModel().clearSelection();
    }
    @FXML void clearAnggotaForm2() { clearAnggotaForm(); }

    // =========================================================
    // PEMINJAMAN
    // =========================================================

    void refreshCbAnggota() {
        cbAnggota.getItems().clear();
        try (Connection c = DB.getConnection();
             ResultSet rs = c.createStatement().executeQuery("SELECT id_anggota,kode_anggota,nama FROM anggota ORDER BY nama")) {
            while (rs.next()) cbAnggota.getItems().add(rs.getInt(1)+"|"+rs.getString(2)+" - "+rs.getString(3));
        } catch (Exception e) {}
    }

    void refreshCbBuku() {
        cbBuku.getItems().clear();
        try (Connection c = DB.getConnection();
             ResultSet rs = c.createStatement().executeQuery(
                "SELECT id_buku,kode_buku,judul,stok FROM buku WHERE stok>0 ORDER BY judul")) {
            while (rs.next()) cbBuku.getItems().add(rs.getInt(1)+"|"+rs.getString(2)+" - "+rs.getString(3)+" [Stok:"+rs.getInt(4)+"]");
        } catch (Exception e) {}
    }

    void loadPeminjaman() {
        tblPinjam.getColumns().clear(); tblPinjam.getItems().clear();
        String[] cols = {"ID","Anggota","Buku","Tgl Pinjam","Tgl Kembali","Status","Denda"};
        for (int i = 0; i < cols.length; i++) {
            final int idx = i;
            TableColumn<ObservableList<String>, String> col = new TableColumn<>(cols[i]);
            col.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().get(idx)));
            col.setPrefWidth(idx==1||idx==2?160:90);
            tblPinjam.getColumns().add(col);
        }
        try (Connection c = DB.getConnection();
             ResultSet rs = c.createStatement().executeQuery(
                "SELECT p.id_pinjam,a.nama,b.judul,p.tgl_pinjam,p.tgl_kembali,p.status," +
                "IFNULL(d.total_denda,0) FROM peminjaman p " +
                "JOIN anggota a ON p.id_anggota=a.id_anggota " +
                "JOIN buku b ON p.id_buku=b.id_buku " +
                "LEFT JOIN denda d ON p.id_pinjam=d.id_pinjam ORDER BY p.id_pinjam DESC")) {
            while (rs.next()) tblPinjam.getItems().add(FXCollections.observableArrayList(
                rs.getString(1),rs.getString(2),rs.getString(3),rs.getString(4),
                rs.getString(5),rs.getString(6),"Rp "+String.format("%,.0f",rs.getDouble(7))));
        } catch (Exception e) { showAlert("Error",e.getMessage()); }
    }

    @FXML
    void pinjamBuku() {
        if (cbAnggota.getValue()==null||cbBuku.getValue()==null) {
            showAlert("Peringatan","Pilih anggota & buku!"); return;
        }
        try (Connection c = DB.getConnection()) {
            int idAnggota = Integer.parseInt(cbAnggota.getValue().split("\\|")[0]);
            int idBuku    = Integer.parseInt(cbBuku.getValue().split("\\|")[0]);
            PreparedStatement ps = c.prepareStatement(
                "INSERT INTO peminjaman(id_anggota,id_buku,id_user,tgl_pinjam,tgl_kembali,status) VALUES(?,?,?,?,?,?)");
            ps.setInt(1,idAnggota); ps.setInt(2,idBuku); ps.setInt(3,MainApp.loggedId);
            ps.setString(4,LocalDate.now().toString());
            ps.setString(5,tfTglKembali.getText()); ps.setString(6,"dipinjam");
            ps.executeUpdate();
            c.prepareStatement("UPDATE buku SET stok=stok-1 WHERE id_buku="+idBuku).executeUpdate();
            loadPeminjaman(); refreshCbBuku();
            showInfo("Peminjaman berhasil dicatat!");
        } catch (Exception e) { showAlert("Error",e.getMessage()); }
    }

    @FXML
    void kembalikanBuku() {
        ObservableList<String> sel = tblPinjam.getSelectionModel().getSelectedItem();
        if (sel==null) { showAlert("Peringatan","Pilih data peminjaman!"); return; }
        if ("dikembalikan".equals(sel.get(5))) { showAlert("Info","Buku sudah dikembalikan."); return; }
        int idPinjam = Integer.parseInt(sel.get(0));
        try (Connection c = DB.getConnection()) {
            LocalDate tglKembaliRencana = LocalDate.parse(sel.get(4));
            LocalDate today = LocalDate.now();
            String status = today.isAfter(tglKembaliRencana) ? "terlambat" : "dikembalikan";
            PreparedStatement ps = c.prepareStatement(
                "UPDATE peminjaman SET tgl_kembali_aktual=?,status=? WHERE id_pinjam=?");
            ps.setString(1,today.toString()); ps.setString(2,status); ps.setInt(3,idPinjam);
            ps.executeUpdate();
            PreparedStatement psStok = c.prepareStatement(
                "UPDATE buku b JOIN peminjaman p ON b.id_buku=p.id_buku SET b.stok=b.stok+1 WHERE p.id_pinjam=?");
            psStok.setInt(1,idPinjam); psStok.executeUpdate();
            if ("terlambat".equals(status)) {
                long hari = today.toEpochDay() - tglKembaliRencana.toEpochDay();
                double denda = hari * 1000;
                PreparedStatement psDenda = c.prepareStatement(
                    "INSERT INTO denda(id_pinjam,jumlah_hari,total_denda,status_bayar) VALUES(?,?,?,'belum') " +
                    "ON DUPLICATE KEY UPDATE jumlah_hari=VALUES(jumlah_hari),total_denda=VALUES(total_denda)");
                psDenda.setInt(1,idPinjam); psDenda.setLong(2,hari); psDenda.setDouble(3,denda);
                psDenda.executeUpdate();
                showInfo("Buku dikembalikan TERLAMBAT "+hari+" hari.\nDenda: Rp "+String.format("%,.0f",denda));
            } else {
                showInfo("Buku berhasil dikembalikan tepat waktu!");
            }
            loadPeminjaman(); refreshCbBuku();
        } catch (Exception e) { showAlert("Error",e.getMessage()); }
    }

    // =========================================================
    // KATEGORI BUKU — CRUD LENGKAP
    // =========================================================

    void loadKategoriTable() {
        tblKategori.getColumns().clear(); tblKategori.getItems().clear();
        String[] cols = {"ID","Nama Kategori","Jumlah Buku"};
        for (int i = 0; i < cols.length; i++) {
            final int idx = i;
            TableColumn<ObservableList<String>, String> col = new TableColumn<>(cols[i]);
            col.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().get(idx)));
            col.setPrefWidth(idx==1?300 : 120);
            tblKategori.getColumns().add(col);
        }
        try (Connection c = DB.getConnection();
             ResultSet rs = c.createStatement().executeQuery(
                "SELECT k.id_kategori, k.nama_kategori, COUNT(b.id_buku) AS jml " +
                "FROM kategori_buku k LEFT JOIN buku b ON b.id_kategori=k.id_kategori " +
                "GROUP BY k.id_kategori ORDER BY k.nama_kategori")) {
            while (rs.next())
                tblKategori.getItems().add(FXCollections.observableArrayList(
                    rs.getString(1), rs.getString(2), rs.getString(3)+" buku"));
        } catch (Exception e) { showAlert("Error",e.getMessage()); }
    }

    @FXML
    void saveKategori() {
        String nama = tfNamaKategori.getText().trim();
        if (nama.isEmpty()) {
            lblKategoriInfo.setText("⚠ Nama kategori wajib diisi!");
            lblKategoriInfo.setStyle("-fx-text-fill:#c62828;");
            return;
        }
        try (Connection c = DB.getConnection()) {
            // Cek nama duplikat (kecuali saat edit baris yang sama)
            String cekQuery = editingIdKategori == null
                ? "SELECT id_kategori FROM kategori_buku WHERE UPPER(TRIM(nama_kategori))=UPPER(TRIM('"+nama+"'))"
                : "SELECT id_kategori FROM kategori_buku WHERE UPPER(TRIM(nama_kategori))=UPPER(TRIM('"+nama+"')) AND id_kategori!="+editingIdKategori;
            ResultSet cek = c.createStatement().executeQuery(cekQuery);
            if (cek.next()) {
                lblKategoriInfo.setText("❌ Nama kategori '"+nama+"' sudah ada!");
                lblKategoriInfo.setStyle("-fx-text-fill:#c62828;"); return;
            }

            if (editingIdKategori == null) {
                PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO kategori_buku(nama_kategori) VALUES(?)");
                ps.setString(1,nama); ps.executeUpdate();
                lblKategoriInfo.setText("✅ Kategori '"+nama+"' berhasil ditambahkan!");
            } else {
                PreparedStatement ps = c.prepareStatement(
                    "UPDATE kategori_buku SET nama_kategori=? WHERE id_kategori=?");
                ps.setString(1,nama); ps.setInt(2,editingIdKategori);
                ps.executeUpdate();
                lblKategoriInfo.setText("✅ Kategori berhasil diperbarui!");
            }
            lblKategoriInfo.setStyle("-fx-text-fill:#2e7d32;");
            clearKategoriForm(); loadKategoriTable(); loadKategoriBuku();
        } catch (Exception e) { showAlert("Error",e.getMessage()); }
    }

    @FXML
    void deleteKategori() {
        ObservableList<String> sel = tblKategori.getSelectionModel().getSelectedItem();
        if (sel==null) { showAlert("Peringatan","Pilih kategori dulu!"); return; }
        int jumlahBuku = Integer.parseInt(sel.get(2).replace(" buku","").trim());
        if (jumlahBuku > 0) {
            showAlert("Tidak Bisa Dihapus",
                "Kategori '"+sel.get(2)+"' masih digunakan oleh "+jumlahBuku+" buku.\n" +
                "Pindahkan atau hapus buku tersebut terlebih dahulu.");
            return;
        }
        if (!konfirmasi("Hapus kategori '"+sel.get(2)+"'?")) return;
        try (Connection c = DB.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM kategori_buku WHERE id_kategori=?")) {
            ps.setInt(1,Integer.parseInt(sel.get(0))); ps.executeUpdate();
            loadKategoriTable(); loadKategoriBuku();
            lblKategoriInfo.setText("✅ Kategori berhasil dihapus.");
            lblKategoriInfo.setStyle("-fx-text-fill:#2e7d32;");
        } catch (Exception e) { showAlert("Error",e.getMessage()); }
    }

    @FXML
    void selectKategori() {
        ObservableList<String> sel = tblKategori.getSelectionModel().getSelectedItem();
        if (sel==null) return;
        editingIdKategori = Integer.parseInt(sel.get(0));
        tfNamaKategori.setText(sel.get(1));
        lblKategoriInfo.setText("✏ Mode edit — klik Simpan untuk menyimpan perubahan.");
        lblKategoriInfo.setStyle("-fx-text-fill:#e65100;");
    }

    @FXML
    void clearKategoriForm() {
        editingIdKategori = null;
        tfNamaKategori.clear();
        tblKategori.getSelectionModel().clearSelection();
        lblKategoriInfo.setText("");
    }

    // =========================================================
    // RAK — CRUD LENGKAP + VALIDASI KAPASITAS
    // =========================================================

    void loadRakTable() {
        tblRak.getColumns().clear(); tblRak.getItems().clear();
        String[] cols = {"ID","Kode Rak","Lokasi","Kapasitas","Terisi","Sisa","Status"};
        for (int i = 0; i < cols.length; i++) {
            final int idx = i;
            TableColumn<ObservableList<String>, String> col = new TableColumn<>(cols[i]);
            col.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().get(idx)));
            col.setPrefWidth(idx==2?200:100);
            tblRak.getColumns().add(col);
        }
        try (Connection c = DB.getConnection();
             ResultSet rs = c.createStatement().executeQuery(
                "SELECT r.id_rak, r.kode_rak, r.lokasi, r.kapasitas, " +
                "COALESCE(COUNT(b.id_buku),0) AS terisi " +
                "FROM rak r LEFT JOIN buku b ON b.id_rak=r.id_rak " +
                "GROUP BY r.id_rak ORDER BY r.kode_rak")) {
            while (rs.next()) {
                int kapasitas = rs.getInt(4);
                int terisi    = rs.getInt(5);
                int sisa      = kapasitas - terisi;
                String status = sisa == 0 ? "🔴 PENUH" : sisa <= kapasitas * 0.2 ? "🟡 Hampir Penuh" : "🟢 Tersedia";
                tblRak.getItems().add(FXCollections.observableArrayList(
                    rs.getString(1), rs.getString(2), rs.getString(3),
                    String.valueOf(kapasitas), String.valueOf(terisi),
                    String.valueOf(sisa), status));
            }
        } catch (Exception e) { showAlert("Error",e.getMessage()); }
    }

    @FXML
    void saveRak() {
        String kode   = tfKodeRak.getText().trim();
        String lokasi = tfLokasiRak.getText().trim();
        String kapStr = tfKapasitasRak.getText().trim();
        if (kode.isEmpty() || lokasi.isEmpty() || kapStr.isEmpty()) {
            lblRakInfo.setText("⚠ Kode, Lokasi, dan Kapasitas wajib diisi!");
            lblRakInfo.setStyle("-fx-text-fill:#c62828;"); return;
        }
        int kapasitas;
        try { kapasitas = Integer.parseInt(kapStr);
            if (kapasitas <= 0) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            lblRakInfo.setText("⚠ Kapasitas harus berupa angka positif!");
            lblRakInfo.setStyle("-fx-text-fill:#c62828;"); return;
        }

        try (Connection c = DB.getConnection()) {
            // Cek kode duplikat
            String cekQuery = editingIdRak == null
                ? "SELECT id_rak FROM rak WHERE kode_rak='"+kode+"'"
                : "SELECT id_rak FROM rak WHERE kode_rak='"+kode+"' AND id_rak!="+editingIdRak;
            ResultSet cek = c.createStatement().executeQuery(cekQuery);
            if (cek.next()) {
                lblRakInfo.setText("❌ Kode Rak '"+kode+"' sudah digunakan!");
                lblRakInfo.setStyle("-fx-text-fill:#c62828;"); return;
            }

            // Kalau edit & kapasitas dikurangi, pastikan tidak kurang dari jumlah buku yg sdh ada
            if (editingIdRak != null) {
                ResultSet rsTerisi = c.createStatement().executeQuery(
                    "SELECT COUNT(*) FROM buku WHERE id_rak="+editingIdRak);
                rsTerisi.next();
                int terisi = rsTerisi.getInt(1);
                if (kapasitas < terisi) {
                    lblRakInfo.setText("❌ Kapasitas tidak boleh kurang dari jumlah buku yang sudah ada ("+terisi+" buku)!");
                    lblRakInfo.setStyle("-fx-text-fill:#c62828;"); return;
                }
            }

            if (editingIdRak == null) {
                PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO rak(kode_rak,lokasi,kapasitas) VALUES(?,?,?)");
                ps.setString(1,kode); ps.setString(2,lokasi); ps.setInt(3,kapasitas);
                ps.executeUpdate();
                lblRakInfo.setText("✅ Rak '"+kode+"' berhasil ditambahkan!");
            } else {
                PreparedStatement ps = c.prepareStatement(
                    "UPDATE rak SET kode_rak=?,lokasi=?,kapasitas=? WHERE id_rak=?");
                ps.setString(1,kode); ps.setString(2,lokasi); ps.setInt(3,kapasitas); ps.setInt(4,editingIdRak);
                ps.executeUpdate();
                lblRakInfo.setText("✅ Rak berhasil diperbarui!");
            }
            lblRakInfo.setStyle("-fx-text-fill:#2e7d32;");
            clearRakForm(); loadRakTable(); loadRak();
        } catch (Exception e) { showAlert("Error",e.getMessage()); }
    }

    @FXML
    void deleteRak() {
        ObservableList<String> sel = tblRak.getSelectionModel().getSelectedItem();
        if (sel==null) { showAlert("Peringatan","Pilih rak dulu!"); return; }
        int terisi = Integer.parseInt(sel.get(4));
        if (terisi > 0) {
            showAlert("Tidak Bisa Dihapus",
                "Rak '"+sel.get(1)+"' masih berisi "+terisi+" buku.\n" +
                "Pindahkan atau hapus buku tersebut terlebih dahulu.");
            return;
        }
        if (!konfirmasi("Hapus rak '"+sel.get(1)+"' ("+sel.get(2)+")?")) return;
        try (Connection c = DB.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM rak WHERE id_rak=?")) {
            ps.setInt(1,Integer.parseInt(sel.get(0))); ps.executeUpdate();
            loadRakTable(); loadRak();
            lblRakInfo.setText("✅ Rak berhasil dihapus.");
            lblRakInfo.setStyle("-fx-text-fill:#2e7d32;");
        } catch (Exception e) { showAlert("Error",e.getMessage()); }
    }

    @FXML
    void selectRak() {
        ObservableList<String> sel = tblRak.getSelectionModel().getSelectedItem();
        if (sel==null) return;
        editingIdRak = Integer.parseInt(sel.get(0));
        tfKodeRak.setText(sel.get(1));
        tfLokasiRak.setText(sel.get(2));
        tfKapasitasRak.setText(sel.get(3));
        lblRakInfo.setText("✏ Mode edit — klik Simpan untuk menyimpan perubahan.");
        lblRakInfo.setStyle("-fx-text-fill:#e65100;");
    }

    @FXML
    void clearRakForm() {
        editingIdRak = null;
        tfKodeRak.clear(); tfLokasiRak.clear(); tfKapasitasRak.clear();
        tblRak.getSelectionModel().clearSelection();
        lblRakInfo.setText("");
    }

    // =========================================================
    // LAPORAN
    // =========================================================

    @FXML void laporanBuku()       { openBrowser("http://localhost/perpus_laporan/buku.php"); }
    @FXML void laporanAnggota()    { openBrowser("http://localhost/perpus_laporan/anggota.php"); }
    @FXML void laporanPeminjaman() { openBrowser("http://localhost/perpus_laporan/peminjaman.php"); }

    void openBrowser(String url) {
        try { Desktop.getDesktop().browse(new URI(url)); }
        catch (Exception e) { showAlert("Error","Gagal buka browser: " + e.getMessage()); }
    }

    // =========================================================
    // HELPER
    // =========================================================

    boolean konfirmasi(String pesan) {
        Alert a = new Alert(Alert.AlertType.CONFIRMATION);
        a.setTitle("Konfirmasi"); a.setHeaderText(null); a.setContentText(pesan);
        return a.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK;
    }
    void showAlert(String t, String m) {
        Alert a = new Alert(Alert.AlertType.ERROR); a.setTitle(t); a.setContentText(m); a.showAndWait();
    }
    void showInfo(String m) {
        Alert a = new Alert(Alert.AlertType.INFORMATION); a.setTitle("Info"); a.setContentText(m); a.showAndWait();
    }
    // =========================================================
    // DENDA — CRUD LENGKAP
    // =========================================================

    @FXML
    void loadDendaTable() {
        tblDenda.getColumns().clear(); tblDenda.getItems().clear();
        // Kolom tampil: 0=ID Denda, 1=ID Pinjam, 2=Anggota, 3=Buku,
        //               4=Tgl Pinjam, 5=Tgl Kembali, 6=Hari, 7=Total, 8=Status (tampil)
        // Kolom tersembunyi: 9=status_bayar asli ("belum"/"sudah") — untuk cek di bayarDenda()
        String[] cols = {"ID Denda","ID Pinjam","Anggota","Buku","Tgl Pinjam","Tgl Kembali Rencana",
                         "Hari Terlambat","Total Denda","Status"};
        for (int i = 0; i < cols.length; i++) {
            final int idx = i;
            TableColumn<ObservableList<String>, String> col = new TableColumn<>(cols[i]);
            col.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().get(idx)));
            col.setPrefWidth(idx==2||idx==3 ? 150 : idx==4||idx==5 ? 120 : 90);
            tblDenda.getColumns().add(col);
        }
        try (Connection c = DB.getConnection();
             ResultSet rs = c.createStatement().executeQuery(
                "SELECT d.id_denda, d.id_pinjam, a.nama, b.judul, " +
                "p.tgl_pinjam, p.tgl_kembali, d.jumlah_hari, d.total_denda, d.status_bayar " +
                "FROM denda d " +
                "JOIN peminjaman p ON d.id_pinjam = p.id_pinjam " +
                "JOIN anggota a ON p.id_anggota = a.id_anggota " +
                "JOIN buku b ON p.id_buku = b.id_buku " +
                "ORDER BY d.id_denda DESC")) {
            while (rs.next()) {
                String statusRaw  = rs.getString(9);              // "belum" atau "sudah"
                String statusIcon = "sudah".equals(statusRaw) ? "Sudah Bayar" : "Belum Bayar";
                tblDenda.getItems().add(FXCollections.observableArrayList(
                    rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4),
                    rs.getString(5), rs.getString(6), rs.getString(7)+" hari",
                    "Rp "+String.format("%,.0f", rs.getDouble(8)),
                    statusIcon,   // index 8 — tampil di tabel
                    statusRaw));  // index 9 — nilai asli untuk logika program
            }
        } catch (Exception e) { showAlert("Error", e.getMessage()); }
    }

    @FXML
    void selectDenda() {
        ObservableList<String> sel = tblDenda.getSelectionModel().getSelectedItem();
        if (sel == null) return;
        editingIdDenda = Integer.parseInt(sel.get(0));
        tfDendaIdPinjam.setText(sel.get(1));
        tfDendaInfo.setText(sel.get(2) + " — " + sel.get(3));
        tfDendaHari.setText(sel.get(6).replace(" hari", ""));
        tfDendaTotal.setText(sel.get(7).replace("Rp ", "").replace(",", ""));
        cbStatusBayar.setValue(sel.get(9)); // ambil nilai asli dari index 9
        lblDendaInfo.setText("✏ Mode edit — ubah data lalu klik Simpan.");
        lblDendaInfo.setStyle("-fx-text-fill:#e65100;");
    }

    @FXML
    void saveDenda() {
        if (tfDendaIdPinjam.getText().isEmpty()) {
            lblDendaInfo.setText("⚠ Pilih data denda dari tabel terlebih dahulu!");
            lblDendaInfo.setStyle("-fx-text-fill:#c62828;"); return;
        }
        String hariStr  = tfDendaHari.getText().trim();
        String totalStr = tfDendaTotal.getText().trim().replace(",", "").replace("Rp", "").trim();
        if (hariStr.isEmpty() || totalStr.isEmpty()) {
            lblDendaInfo.setText("⚠ Hari terlambat dan total denda wajib diisi!");
            lblDendaInfo.setStyle("-fx-text-fill:#c62828;"); return;
        }
        try {
            int hari = Integer.parseInt(hariStr);
            double total = Double.parseDouble(totalStr);
            String status = cbStatusBayar.getValue() != null ? cbStatusBayar.getValue() : "belum";
            int idPinjam = Integer.parseInt(tfDendaIdPinjam.getText());

            try (Connection c = DB.getConnection()) {
                if (editingIdDenda == null) {
                    // INSERT denda baru manual
                    PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO denda(id_pinjam,jumlah_hari,total_denda,status_bayar) VALUES(?,?,?,?)");
                    ps.setInt(1, idPinjam); ps.setInt(2, hari);
                    ps.setDouble(3, total); ps.setString(4, status);
                    ps.executeUpdate();
                    lblDendaInfo.setText("✅ Denda berhasil ditambahkan!");
                } else {
                    // UPDATE denda yang dipilih
                    PreparedStatement ps = c.prepareStatement(
                        "UPDATE denda SET jumlah_hari=?,total_denda=?,status_bayar=? WHERE id_denda=?");
                    ps.setInt(1, hari); ps.setDouble(2, total);
                    ps.setString(3, status); ps.setInt(4, editingIdDenda);
                    ps.executeUpdate();
                    lblDendaInfo.setText("✅ Denda berhasil diperbarui!");
                }
                lblDendaInfo.setStyle("-fx-text-fill:#2e7d32;");
                clearDendaForm(); loadDendaTable(); loadPeminjaman();
            }
        } catch (NumberFormatException e) {
            lblDendaInfo.setText("⚠ Hari dan total denda harus berupa angka!");
            lblDendaInfo.setStyle("-fx-text-fill:#c62828;");
        } catch (Exception e) { showAlert("Error", e.getMessage()); }
    }

    @FXML
    void deleteDenda() {
        ObservableList<String> sel = tblDenda.getSelectionModel().getSelectedItem();
        if (sel == null) { showAlert("Peringatan","Pilih data denda dulu!"); return; }
        if (!konfirmasi("Hapus denda untuk anggota '" + sel.get(2) + "'?")) return;
        try (Connection c = DB.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM denda WHERE id_denda=?")) {
            ps.setInt(1, Integer.parseInt(sel.get(0))); ps.executeUpdate();
            clearDendaForm(); loadDendaTable(); loadPeminjaman();
            lblDendaInfo.setText("✅ Data denda berhasil dihapus.");
            lblDendaInfo.setStyle("-fx-text-fill:#2e7d32;");
        } catch (Exception e) { showAlert("Error", e.getMessage()); }
    }

    @FXML
    void bayarDenda() {
        ObservableList<String> sel = tblDenda.getSelectionModel().getSelectedItem();
        if (sel == null) { showAlert("Peringatan","Pilih data denda dulu!"); return; }
        if ("sudah".equals(sel.get(9))) { showAlert("Info","Denda ini sudah lunas."); return; }
        String nama  = sel.get(2);
        String total = sel.get(7);
        if (!konfirmasi("Tandai denda " + total + " milik '" + nama + "' sebagai LUNAS?")) return;
        try (Connection c = DB.getConnection();
             PreparedStatement ps = c.prepareStatement(
                "UPDATE denda SET status_bayar='sudah' WHERE id_denda=?")) {
            ps.setInt(1, Integer.parseInt(sel.get(0))); ps.executeUpdate();
            clearDendaForm(); loadDendaTable(); loadPeminjaman();
            lblDendaInfo.setText("✅ Denda " + total + " berhasil ditandai LUNAS!");
            lblDendaInfo.setStyle("-fx-text-fill:#2e7d32;");
        } catch (Exception e) { showAlert("Error", e.getMessage()); }
    }

    @FXML
    void clearDendaForm() {
        editingIdDenda = null;
        tfDendaIdPinjam.clear(); tfDendaInfo.clear();
        tfDendaHari.clear(); tfDendaTotal.clear();
        cbStatusBayar.setValue(null);
        tblDenda.getSelectionModel().clearSelection();
        if (lblDendaInfo != null) lblDendaInfo.setText("");
    }
}
