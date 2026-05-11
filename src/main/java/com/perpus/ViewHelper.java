package com.perpus;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;

/**
 * Kelas utilitas statis untuk membantu pembuatan komponen UI
 * yang digunakan berulang di berbagai View.
 */
public class ViewHelper {

    // -------------------------------------------------------------------------
    // TableView Generik
    // -------------------------------------------------------------------------

    /**
     * Membuat TableView dengan kolom-kolom sesuai nama dan lebar yang diberikan.
     *
     * @param colNames Nama-nama kolom
     * @param colWidths Lebar masing-masing kolom (index sama dengan colNames)
     * @return TableView siap pakai
     */
    public static TableView<ObservableList<String>> makeTable(String[] colNames, double[] colWidths) {
        TableView<ObservableList<String>> table = new TableView<>();
        table.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);

        for (int i = 0; i < colNames.length; i++) {
            final int idx = i;
            TableColumn<ObservableList<String>, String> col = new TableColumn<>(colNames[i]);
            col.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().get(idx)));
            col.setPrefWidth(colWidths[i]);
            col.setSortable(true);
            table.getColumns().add(col);
        }
        return table;
    }

    // -------------------------------------------------------------------------
    // Komponen Form
    // -------------------------------------------------------------------------

    /**
     * Baris form: label di atas, field di bawah.
     * Mengembalikan VBox [Label, TextField/Node].
     */
    public static VBox fieldRow(String labelText, javafx.scene.Node field) {
        Label lbl = new Label(labelText);
        lbl.getStyleClass().add("field-label");
        VBox box = new VBox(3, lbl, field);
        return box;
    }

    /** Membuat TextField dengan lebar dan prompt. */
    public static TextField tf(String prompt, double width) {
        TextField tf = new TextField();
        tf.setPromptText(prompt);
        tf.setPrefWidth(width);
        return tf;
    }

    /** Membuat ComboBox string dengan lebar tertentu. */
    public static ComboBox<String> combo(double width) {
        ComboBox<String> cb = new ComboBox<>();
        cb.setItems(FXCollections.observableArrayList());
        cb.setPrefWidth(width);
        return cb;
    }

    // -------------------------------------------------------------------------
    // Button Factory
    // -------------------------------------------------------------------------

    /** Tombol dengan style class dan teks. */
    public static Button btn(String text, String styleClass) {
        Button b = new Button(text);
        b.getStyleClass().add(styleClass);
        return b;
    }

    // -------------------------------------------------------------------------
    // Panel Konten Utama
    // -------------------------------------------------------------------------

    /**
     * Wrapper VBox untuk konten halaman dengan judul.
     * Layout vertikal siap pakai.
     */
    public static VBox pageWrapper(String judul) {
        VBox box = new VBox(14);
        box.setPadding(new Insets(0));

        Label title = new Label(judul);
        title.getStyleClass().add("page-title");
        box.getChildren().add(title);

        return box;
    }

    // -------------------------------------------------------------------------
    // Dialog Konfirmasi & Pesan
    // -------------------------------------------------------------------------

    /** Menampilkan dialog konfirmasi. Mengembalikan true jika user klik OK. */
    public static boolean konfirmasi(String pesan) {
        Alert a = new Alert(Alert.AlertType.CONFIRMATION);
        a.setTitle("Konfirmasi");
        a.setHeaderText(null);
        a.setContentText(pesan);
        return a.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK;
    }

    /** Menampilkan dialog error. */
    public static void showError(String judul, String pesan) {
        Alert a = new Alert(Alert.AlertType.ERROR);
        a.setTitle(judul);
        a.setHeaderText(null);
        a.setContentText(pesan);
        a.showAndWait();
    }

    /** Menampilkan dialog informasi. */
    public static void showInfo(String pesan) {
        Alert a = new Alert(Alert.AlertType.INFORMATION);
        a.setTitle("Info");
        a.setHeaderText(null);
        a.setContentText(pesan);
        a.showAndWait();
    }

    // -------------------------------------------------------------------------
    // Form Panel Card
    // -------------------------------------------------------------------------

    /** Membungkus children ke dalam panel kartu putih (form-panel). */
    public static VBox formCard(javafx.scene.Node... children) {
        VBox card = new VBox(10);
        card.getStyleClass().add("form-panel");
        card.getChildren().addAll(children);
        return card;
    }
}
