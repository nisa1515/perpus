package com.perpus;

import java.sql.Connection;
import java.sql.DriverManager;

/**
 * Kelas utilitas untuk koneksi database MySQL.
 * Konfigurasi: ubah URL, USER, dan PASS sesuai setup lokal.
 */
public class DB {
    private static final String URL  = "jdbc:mysql://localhost:3306/sistem_perpustakaan?useSSL=false&serverTimezone=UTC";
    private static final String USER = "root";
    private static final String PASS = "";

    public static Connection getConnection() throws Exception {
        return DriverManager.getConnection(URL, USER, PASS);
    }
}
