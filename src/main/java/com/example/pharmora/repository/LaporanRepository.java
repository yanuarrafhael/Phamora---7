package com.example.pharmora.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Date;
import java.sql.Timestamp;
import java.time.LocalDate;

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

    private long hitung(String sql, Object... args) {
        Long n = jdbc.queryForObject(sql, Long.class, args);
        return n == null ? 0 : n;
    }
}