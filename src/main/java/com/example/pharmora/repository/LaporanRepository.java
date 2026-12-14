package com.example.pharmora.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Date;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Repository
public class LaporanRepository {

    private final JdbcTemplate jdbc;

    public LaporanRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public long totalObat() {
        return hitung("SELECT COUNT(*) FROM obat");
    }

    /** Obat yang masuk pada atau setelah tanggal tertentu. */
    public long obatMasukSejak(LocalDate tgl) {
        return hitung("SELECT COUNT(*) FROM obat WHERE TanggalObatMasuk >= ?",
            Timestamp.valueOf(tgl.atStartOfDay()));
    }

    /** Stok habis (0) juga dihitung, sama seperti kartu di dashboard. */
    public long stokSampai(int batas) {
        return hitung("SELECT COUNT(*) FROM obat WHERE Stok <= ?", batas);
    }

    /** Obat yang sudah atau akan kedaluwarsa paling lambat pada tanggal batas. */
    public long kedaluwarsaSampai(LocalDate batas) {
        return hitung("SELECT COUNT(*) FROM obat WHERE TanggalExpired <= ?", Date.valueOf(batas));
    }

    public long totalResep() {
        return hitung("SELECT COUNT(*) FROM resep");
    }

    public long resepBelumSelesai() {
        return hitung("SELECT COUNT(*) FROM resep WHERE LOWER(Status) = 'belum'");
    }

    // ---------- Laporan bulanan: rentang [dari, sampai) ----------

    /** Obat yang keluar lewat resep, dijumlahkan per obat. */
    public List<Map<String, Object>> obatKeluar(LocalDate dari, LocalDate sampai) {
        return jdbc.queryForList(
            "SELECT o.IdObat AS \"IdObat\", o.NamaObat AS \"NamaObat\", " +
            "COALESCE(k.NamaKategori, '-') AS \"NamaKategori\", " +
            "SUM(d.Jumlah) AS \"Jumlah\", COUNT(DISTINCT r.IdResep) AS \"JumlahResep\", " +
            "TO_CHAR(MAX(r.TglResep), 'DD/MM/YYYY') AS \"TglTerakhir\" " +
            "FROM detail_resep d " +
            "JOIN resep r ON r.IdResep = d.IdResep " +
            "JOIN obat o ON o.IdObat = d.IdObat " +
            "LEFT JOIN kategori k ON k.IdKategori = o.IdKategori " +
            "WHERE r.TglResep >= ? AND r.TglResep < ? " +
            "GROUP BY o.IdObat, o.NamaObat, k.NamaKategori " +
            "ORDER BY SUM(d.Jumlah) DESC, o.NamaObat",
            Date.valueOf(dari), Date.valueOf(sampai));
    }

    /** Pemesanan ke supplier pada bulan itu (satu baris per obat yang dipesan). */
    public List<Map<String, Object>> pemesananBulan(LocalDate dari, LocalDate sampai) {
        return jdbc.queryForList(
            "SELECT p.IdPemesanan AS \"Id\", TO_CHAR(p.TglPemesanan, 'DD/MM/YYYY') AS \"Tanggal\", " +
            "s.NamaSupplier AS \"NamaSupplier\", COALESCE(d.NamaObat, '-') AS \"NamaObat\", " +
            "COALESCE(d.JumlahMasuk, 0) AS \"Jumlah\", p.Status AS \"Status\" " +
            "FROM pemesanan p " +
            "JOIN supplier s ON s.IdSupplier = p.IdSupplier " +
            "LEFT JOIN detail_pemesanan d ON d.IdPemesanan = p.IdPemesanan " +
            "WHERE p.TglPemesanan >= ? AND p.TglPemesanan < ? " +
            "ORDER BY p.TglPemesanan, p.IdPemesanan",
            Date.valueOf(dari), Date.valueOf(sampai));
    }

    /** Resep pada bulan itu beserta total obat yang dikeluarkan. */
    public List<Map<String, Object>> resepBulan(LocalDate dari, LocalDate sampai) {
        return jdbc.queryForList(
            "SELECT r.IdResep AS \"IdResep\", TO_CHAR(r.TglResep, 'DD/MM/YYYY') AS \"Tanggal\", " +
            "p.NamaPasien AS \"NamaPasien\", COALESCE(SUM(d.Jumlah), 0) AS \"JumlahObat\", " +
            "r.Status AS \"Status\" " +
            "FROM resep r " +
            "JOIN pasien p ON p.IdPasien = r.IdPasien " +
            "LEFT JOIN detail_resep d ON d.IdResep = r.IdResep " +
            "WHERE r.TglResep >= ? AND r.TglResep < ? " +
            "GROUP BY r.IdResep, r.TglResep, p.NamaPasien, r.Status " +
            "ORDER BY r.TglResep, r.IdResep",
            Date.valueOf(dari), Date.valueOf(sampai));
    }

    /** Jumlah pasien berbeda yang dilayani (punya resep) pada bulan itu. */
    public long pasienDilayani(LocalDate dari, LocalDate sampai) {
        return hitung("SELECT COUNT(DISTINCT IdPasien) FROM resep WHERE TglResep >= ? AND TglResep < ?",
            Date.valueOf(dari), Date.valueOf(sampai));
    }

    private long hitung(String sql, Object... args) {
        Long n = jdbc.queryForObject(sql, Long.class, args);
        return n == null ? 0 : n;
    }
}