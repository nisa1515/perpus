<?php require 'koneksi.php'; ?>
<!DOCTYPE html>
<html lang="id">
<head><meta charset="UTF-8"><title>Laporan Buku</title><?= $css ?></head>
<body>

<div class="page-header">
    <div>
        <h1>📖 Laporan Koleksi Buku</h1>
        <div class="sub">Sistem Perpustakaan — <?= date('d-m-Y H:i') ?></div>
    </div>
    <div class="logo">📗</div>
</div>

<nav>
    <a href="buku.php" class="active">Buku</a>
    <a href="anggota.php">Anggota</a>
    <a href="peminjaman.php">Peminjaman</a>
</nav>

<button class="btn btn-secondary" onclick="window.print()">🖨 Print</button>

<div class="table-wrap">
<table>
    <tr><th>Kode</th><th>Judul</th><th>Pengarang</th><th>Penerbit</th><th>Tahun</th><th>Kategori</th><th>Rak</th><th>Stok</th></tr>
<?php
$res = $conn->query("SELECT b.kode_buku,b.judul,b.pengarang,b.penerbit,b.tahun_terbit,
                            k.nama_kategori,r.kode_rak,b.stok
                     FROM buku b
                     JOIN kategori_buku k ON b.id_kategori=k.id_kategori
                     JOIN rak r ON b.id_rak=r.id_rak ORDER BY k.nama_kategori,b.judul");
while ($r = $res->fetch_assoc()):
    if ($r['stok'] == 0)         $warna = 'color:#c0392b;font-weight:bold;';
    elseif ($r['stok'] <= 2)     $warna = 'color:#d4ac0d;font-weight:bold;';
    else                         $warna = '';
?>
    <tr>
        <td><?= $r['kode_buku'] ?></td>
        <td><?= $r['judul'] ?></td>
        <td><?= $r['pengarang'] ?></td>
        <td><?= $r['penerbit'] ?></td>
        <td><?= $r['tahun_terbit'] ?></td>
        <td><?= $r['nama_kategori'] ?></td>
        <td><?= $r['kode_rak'] ?></td>
        <td style="<?= $warna ?>"><?= $r['stok'] ?><?= $r['stok'] == 0 ? ' ⚠' : '' ?></td>
    </tr>
<?php endwhile; ?>
</table>
</div>

</body></html>
