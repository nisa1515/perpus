package com.perpus;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;

/**
 * Tampilan utama aplikasi setelah login berhasil.
 *
 * Struktur layout:
 *   ┌─────────────────────────────────────────────┐
 *   │  TOP BAR  (judul + info user)               │
 *   ├──────────┬──────────────────────────────────┤
 *   │ SIDEBAR  │  CONTENT AREA (halaman aktif)     │
 *   │ - Buku   │                                   │
 *   │ - Anggota│                                   │
 *   │ - Pinjam │                                   │
 *   │ - Kat.   │                                   │
 *   │ - Rak    │                                   │
 *   │ - Denda  │                                   │
 *   │ - Laporan│                                   │
 *   └──────────┴──────────────────────────────────┘
 *
 * Setiap halaman adalah kelas terpisah yang mengembalikan Node.
 */
public class MainView {

    private final Stage stage;

    // Area konten yang berubah saat navigasi
    private StackPane contentArea;

    // Tombol sidebar (disimpan untuk highlight aktif)
    private Button[] navButtons;

    public MainView(Stage stage) {
        this.stage = stage;
    }

    // -------------------------------------------------------------------------
    // Bangun UI Utama
    // -------------------------------------------------------------------------

    /** Mengembalikan root node layout utama. */
    public BorderPane buildUI() {
        BorderPane root = new BorderPane();

        // Top bar
        root.setTop(buildTopBar());

        // Sidebar kiri
        root.setLeft(buildSidebar());

        // Area konten (default: halaman Buku)
        contentArea = new StackPane();
        contentArea.setPadding(new Insets(20));
        contentArea.setStyle("-fx-background-color: #f4f6f9;");
        root.setCenter(contentArea);

        // Muat halaman awal
        showPage(0);

        return root;
    }

    // -------------------------------------------------------------------------
    // Top Bar
    // -------------------------------------------------------------------------

    private HBox buildTopBar() {
        HBox bar = new HBox();
        bar.getStyleClass().add("top-bar");
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setSpacing(12);

        Label title = new Label("📚 Sistem Perpustakaan");
        title.getStyleClass().add("top-bar-title");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label userInfo = new Label(
            "👤 " + MainApp.loggedUser + "  |  🔑 " + MainApp.loggedRole.toUpperCase());
        userInfo.getStyleClass().add("top-bar-user");

        bar.getChildren().addAll(title, spacer, userInfo);
        return bar;
    }

    // -------------------------------------------------------------------------
    // Sidebar
    // -------------------------------------------------------------------------

    private VBox buildSidebar() {
        VBox sidebar = new VBox(4);
        sidebar.getStyleClass().add("sidebar");
        sidebar.setPadding(new Insets(10, 8, 10, 8));

        Label secMenu = new Label("MENU UTAMA");
        secMenu.getStyleClass().add("sidebar-section-label");

        // Definisi menu: [label, indeks halaman]
        String[][] menus = {
            {"📖  Buku",        "0"},
            {"👥  Anggota",     "1"},
            {"🔄  Peminjaman",  "2"},
            {"🏷  Kategori",    "3"},
            {"🗄  Rak",         "4"},
            {"💰  Denda",       "5"},
        };

        navButtons = new Button[menus.length + 1]; // +1 untuk laporan
        for (int i = 0; i < menus.length; i++) {
            final int idx = i;
            Button btn = new Button(menus[i][0]);
            btn.getStyleClass().add("sidebar-btn");
            btn.setOnAction(e -> showPage(idx));
            navButtons[i] = btn;
            sidebar.getChildren().add(btn);
        }

        // Separator + Laporan
        Separator sep = new Separator();
        sep.setPadding(new Insets(8, 0, 4, 0));

        Button btnLaporan = new Button("📄  Laporan");
        btnLaporan.getStyleClass().add("sidebar-btn");
        btnLaporan.setOnAction(e -> showPage(6));
        navButtons[menus.length] = btnLaporan;

        sidebar.getChildren().addAll(secMenu, sep, btnLaporan);
        return sidebar;
    }

    // -------------------------------------------------------------------------
    // Navigasi Halaman
    // -------------------------------------------------------------------------

    /**
     * Menampilkan halaman berdasarkan indeks dan meng-highlight tombol aktif.
     *
     * @param idx 0=Buku, 1=Anggota, 2=Peminjaman, 3=Kategori, 4=Rak, 5=Denda, 6=Laporan
     */
    private void showPage(int idx) {
        // Highlight tombol aktif
        for (Button b : navButtons) {
            if (b != null) b.getStyleClass().setAll("sidebar-btn");
        }
        if (idx < navButtons.length && navButtons[idx] != null) {
            navButtons[idx].getStyleClass().setAll("sidebar-btn", "sidebar-btn-active");
        }

        // Muat konten halaman
        contentArea.getChildren().clear();
        switch (idx) {
            case 0 -> contentArea.getChildren().add(new BukuView().buildUI());
            case 1 -> contentArea.getChildren().add(new AnggotaView().buildUI());
            case 2 -> contentArea.getChildren().add(new PeminjamanView().buildUI());
            case 3 -> contentArea.getChildren().add(new KategoriView().buildUI());
            case 4 -> contentArea.getChildren().add(new RakView().buildUI());
            case 5 -> contentArea.getChildren().add(new DendaView().buildUI());
            case 6 -> contentArea.getChildren().add(new LaporanView().buildUI());
        }
    }
}
