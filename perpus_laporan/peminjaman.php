<?php require 'koneksi.php'; ?>
<!DOCTYPE html>
<html lang="id">

<head>
    <meta charset="UTF-8">
    <title>Laporan Peminjaman</title><?= $css ?>
</head>

<body>

    <div class="page-header">
        <div>
            <h1>📋 Laporan Peminjaman & Denda</h1>
            <div class="sub">Sistem Perpustakaan — <?= date('d-m-Y H:i') ?></div>
        </div>
        <div class="logo">📝</div>
    </div>

    <nav>
        <a href="buku.php">Buku</a>
        <a href="anggota.php">Anggota</a>
        <a href="peminjaman.php" class="active">Peminjaman</a>
    </nav>

    <form method="GET" class="filter-bar">
        <label>Status:</label>
        <select name="status">
            <option value="">Semua</option>
            <option value="dipinjam" <?= ($_GET['status'] ?? '') === 'dipinjam'     ? 'selected' : '' ?>>Dipinjam</option>
            <option value="dikembalikan" <?= ($_GET['status'] ?? '') === 'dikembalikan' ? 'selected' : '' ?>>Dikembalikan</option>
            <option value="terlambat" <?= ($_GET['status'] ?? '') === 'terlambat'    ? 'selected' : '' ?>>Terlambat</option>
        </select>
        <button type="submit" class="btn btn-filter" style="margin-bottom:0;">Filter</button>
        <button type="button" class="btn btn-secondary" style="margin-bottom:0;" onclick="window.print()">🖨 Print</button>
    </form>

    <?php
    $where = "";
    $params = [];
    $types = "";
    if (!empty($_GET['status'])) {
        $where = "WHERE p.status=?";
        $params[] = $_GET['status'];
        $types = "s";
    }

    $sql = "SELECT p.id_pinjam,a.nama AS anggota,b.judul,p.tgl_pinjam,p.tgl_kembali,
               p.tgl_kembali_aktual,p.status,
               IFNULL(d.jumlah_hari,0) AS hari_telat,
               IFNULL(d.total_denda,0) AS denda,
               IFNULL(d.status_bayar,'') AS bayar
        FROM peminjaman p
        JOIN anggota a ON p.id_anggota=a.id_anggota
        JOIN buku b ON p.id_buku=b.id_buku
        LEFT JOIN denda d ON p.id_pinjam=d.id_pinjam
        $where ORDER BY p.id_pinjam DESC";
    $stmt = $conn->prepare($sql);
    if ($params) $stmt->bind_param($types, ...$params);
    $stmt->execute();
    $res = $stmt->get_result();
    $totalDenda = 0;
    ?>

    <div class="table-wrap">
        <table>
            <tr>
                <th>#</th>
                <th>Anggota</th>
                <th>Buku</th>
                <th>Tgl Pinjam</th>
                <th>Tgl Kembali</th>
                <th>Dikembalikan</th>
                <th>Status</th>
                <th>Denda</th>
                <th>Bayar</th>
            </tr>
            <?php while ($r = $res->fetch_assoc()):
                $totalDenda += $r['denda'];
                $dendaText = $r['denda'] > 0
                    ? '<span style="color:#c0392b;font-weight:bold;">Rp ' . number_format($r['denda'], 0, ',', '.') . ' (' . $r['hari_telat'] . ' hr)</span>'
                    : '<span style="color:#aaa;">-</span>';
                $bayarBadge = $r['bayar']
                    ? '<span class="badge ' . $r['bayar'] . '">' . strtoupper($r['bayar']) . '</span>'
                    : '-';
            ?>
                <tr>
                    <td><?= $r['id_pinjam'] ?></td>
                    <td><?= $r['anggota'] ?></td>
                    <td><?= $r['judul'] ?></td>
                    <td><?= $r['tgl_pinjam'] ?></td>
                    <td><?= $r['tgl_kembali'] ?></td>
                    <td><?= $r['tgl_kembali_aktual'] ?? '-' ?></td>
                    <td><span class="badge <?= $r['status'] ?>"><?= strtoupper($r['status']) ?></span></td>
                    <td><?= $dendaText ?></td>
                    <td><?= $bayarBadge ?></td>
                </tr>
            <?php endwhile; ?>
        </table>
    </div>

</body>

</html>