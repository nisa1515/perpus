<?php require 'koneksi.php'; ?>
<!DOCTYPE html>
<html lang="id">
<head><meta charset="UTF-8"><title>Laporan Anggota</title><?= $css ?></head>
<body>

<div class="page-header">
    <div>
        <h1>👤 Laporan Anggota</h1>
        <div class="sub">Sistem Perpustakaan — <?= date('d-m-Y H:i') ?></div>
    </div>
    <div class="logo">📚</div>
</div>

<nav>
    <a href="buku.php">Buku</a>
    <a href="anggota.php" class="active">Anggota</a>
    <a href="peminjaman.php">Peminjaman</a>
</nav>

<button class="btn btn-secondary" onclick="window.print()">🖨 Print</button>

<div class="table-wrap">
<table>
    <tr><th>Kode</th><th>Nama</th><th>Alamat</th><th>No. Telp</th><th>Tgl Daftar</th><th>Total Pinjam</th><th>Aktif Pinjam</th></tr>
<?php
$res = $conn->query("SELECT a.kode_anggota,a.nama,a.alamat,a.no_telp,a.tgl_daftar,
                     COUNT(p.id_pinjam) AS total,
                     SUM(p.status='dipinjam') AS aktif
                     FROM anggota a
                     LEFT JOIN peminjaman p ON a.id_anggota=p.id_anggota
                     GROUP BY a.id_anggota ORDER BY a.nama");
while ($r = $res->fetch_assoc()):
    $aktifStyle = $r['aktif'] > 0 ? 'color:#1565c0;font-weight:bold;' : '';
?>
    <tr>
        <td><?= $r['kode_anggota'] ?></td>
        <td><?= $r['nama'] ?></td>
        <td><?= $r['alamat'] ?></td>
        <td><?= $r['no_telp'] ?></td>
        <td><?= $r['tgl_daftar'] ?></td>
        <td><?= $r['total'] ?></td>
        <td style="<?= $aktifStyle ?>"><?= $r['aktif'] ?></td>
    </tr>
<?php endwhile; ?>
</table>
</div>

</body></html>
