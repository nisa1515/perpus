<?php
$host = "localhost";
$user = "root";
$pass = "";
$db   = "sistem_perpustakaan";
$conn = new mysqli($host, $user, $pass, $db);
if ($conn->connect_error) die("Koneksi gagal: " . $conn->connect_error);

$css = <<<CSS
<style>
* { box-sizing: border-box; margin: 0; padding: 0; }
body {
    font-family: 'Segoe UI', sans-serif;
    background: #f0f4f8;
    color: #333;
    padding: 24px;
}

/* Header */
.page-header {
    background: linear-gradient(135deg, #1565c0, #1976d2);
    color: white;
    padding: 20px 24px;
    border-radius: 10px;
    margin-bottom: 20px;
    display: flex;
    justify-content: space-between;
    align-items: center;
}
.page-header h1 { font-size: 22px; font-weight: 700; }
.page-header .sub { font-size: 13px; opacity: 0.85; margin-top: 4px; }
.page-header .logo { font-size: 32px; }

/* Nav */
nav {
    background: white;
    border-radius: 8px;
    padding: 10px 16px;
    margin-bottom: 16px;
    display: flex;
    gap: 8px;
    box-shadow: 0 1px 4px rgba(0,0,0,0.08);
}
nav a {
    color: #1565c0;
    text-decoration: none;
    padding: 6px 14px;
    border-radius: 6px;
    font-weight: 600;
    font-size: 14px;
    transition: background 0.2s;
}
nav a:hover, nav a.active { background: #e3f2fd; }

/* Buttons */
.btn {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    padding: 8px 18px;
    border: none;
    border-radius: 6px;
    cursor: pointer;
    font-size: 13px;
    font-weight: 600;
    transition: opacity 0.2s;
    margin-bottom: 16px;
}
.btn:hover { opacity: 0.85; }
.btn-primary { background: #1565c0; color: white; }
.btn-secondary { background: #6c757d; color: white; }
.btn-filter { background: #1565c0; color: white; }

/* Filter bar */
.filter-bar {
    background: white;
    border-radius: 8px;
    padding: 14px 16px;
    margin-bottom: 16px;
    display: flex;
    gap: 12px;
    align-items: center;
    flex-wrap: wrap;
    box-shadow: 0 1px 4px rgba(0,0,0,0.08);
}
.filter-bar label { color: #555; font-size: 13px; font-weight: 600; }
.filter-bar input, .filter-bar select {
    border: 1px solid #ddd;
    background: #fafafa;
    color: #333;
    padding: 7px 10px;
    border-radius: 6px;
    font-size: 13px;
}

/* Table */
.table-wrap {
    background: white;
    border-radius: 10px;
    overflow: hidden;
    box-shadow: 0 2px 8px rgba(0,0,0,0.08);
}
table { width: 100%; border-collapse: collapse; }
th {
    background: #1565c0;
    color: white;
    padding: 11px 14px;
    text-align: left;
    font-size: 13px;
    font-weight: 600;
}
td {
    padding: 10px 14px;
    border-bottom: 1px solid #f0f0f0;
    font-size: 13px;
    color: #444;
}
tr:last-child td { border-bottom: none; }
tr:hover td { background: #f0f7ff; }

/* Badges */
.badge {
    padding: 3px 10px;
    border-radius: 20px;
    font-size: 11px;
    font-weight: 700;
    letter-spacing: 0.3px;
}
.dipinjam     { background: #d6eaf8; color: #1a5276; }
.dikembalikan { background: #d5f5e3; color: #1e8449; }
.terlambat    { background: #fadbd8; color: #922b21; }
.sudah        { background: #d5f5e3; color: #1e8449; }
.belum        { background: #fadbd8; color: #922b21; }

/* Footer row */
.footer-row td {
    background: #fff8f8;
    font-weight: 700;
    color: #c0392b;
    border-top: 2px solid #f0c0b8;
}

@media print {
    body { background: white; padding: 0; }
    nav, .btn, .filter-bar button[type=button] { display: none; }
    .table-wrap { box-shadow: none; }
}
</style>
CSS;
?>
