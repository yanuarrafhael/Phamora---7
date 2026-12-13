package com.example.pharmora.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Repository
public class KategoriRepository {

    private final JdbcTemplate jdbc;

    public KategoriRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // Mengambil semua kategori beserta jumlah obat
    // Alias diberi tanda kutip supaya nama field JSON tetap PascalCase di PostgreSQL
    public List<Map<String, Object>> daftar() {
        return jdbc.queryForList(
            "SELECT k.IdKategori AS \"IdKategori\", k.NamaKategori AS \"NamaKategori\", " +
            "COALESCE(SUM(o.Stok), 0) AS \"JumlahObat\" " +
            "FROM kategori k " +
            "LEFT JOIN obat o ON o.IdKategori = k.IdKategori " +
            "GROUP BY k.IdKategori, k.NamaKategori " +
            "ORDER BY k.IdKategori"
        );
    }

    // Mencari kategori berdasarkan ID
    public Map<String, Object> cari(String id) {
        List<Map<String, Object>> hasil = jdbc.queryForList(
            "SELECT k.IdKategori AS \"IdKategori\", k.NamaKategori AS \"NamaKategori\", " +
            "COALESCE(SUM(o.Stok), 0) AS \"JumlahObat\" " +
            "FROM kategori k " +
            "LEFT JOIN obat o ON o.IdKategori = k.IdKategori " +
            "WHERE k.IdKategori = ? " +
            "GROUP BY k.IdKategori, k.NamaKategori",
            id
        );

        return hasil.isEmpty() ? null : hasil.get(0);
    }

    // Memeriksa nama kategori
    public boolean namaAda(String nama, String kecualiId) {
        Integer jumlah = jdbc.queryForObject(
            "SELECT COUNT(*) FROM kategori " +
            "WHERE LOWER(NamaKategori) = LOWER(?) " +
            "AND IdKategori <> ?",
            Integer.class, nama, kecualiId
        );

        return jumlah != null && jumlah > 0;
    }

    // Membuat ID kategori baru
    public String buatIdBaru() {
        Integer terakhir = jdbc.queryForObject(
            "SELECT COALESCE(MAX(CAST(SUBSTRING(IdKategori, 3) " +
            "AS INTEGER)), 0) FROM kategori",
            Integer.class
        );

        return String.format("KT%03d",
            (terakhir == null ? 0 : terakhir) + 1);
    }

    // Menambahkan kategori
    public void simpan(String id, String nama) {
        jdbc.update(
            "INSERT INTO kategori (IdKategori, NamaKategori, Jumlah) " +
            "VALUES (?, ?, 0)",
            id, nama
        );
    }

    // Mengubah nama kategori dan riwayat pemesanan
    @Transactional
    public int ubah(String id, String nama) {
        String namaLama = jdbc.queryForObject(
            "SELECT NamaKategori FROM kategori WHERE IdKategori = ?",
            String.class, id
        );

        int hasil = jdbc.update(
            "UPDATE kategori SET NamaKategori = ? WHERE IdKategori = ?",
            nama, id
        );

        if (hasil > 0) {
            jdbc.update(
                "UPDATE detail_pemesanan SET KategoriObat = ? " +
                "WHERE KategoriObat = ?",
                nama, namaLama
            );
        }

        return hasil;
    }

    // Memeriksa apakah kategori masih digunakan obat
    public boolean sedangDigunakan(String id) {
        Integer jumlah = jdbc.queryForObject(
            "SELECT COUNT(*) FROM obat WHERE IdKategori = ?",
            Integer.class, id
        );

        return jumlah != null && jumlah > 0;
    }

    // Memeriksa apakah kategori ada di riwayat
    public boolean adaDiRiwayat(String nama) {
        Integer jumlah = jdbc.queryForObject(
            "SELECT COUNT(*) FROM detail_pemesanan WHERE KategoriObat = ?",
            Integer.class, nama
        );

        return jumlah != null && jumlah > 0;
    }

    // Menghapus kategori
    public int hapus(String id) {
        return jdbc.update(
            "DELETE FROM kategori WHERE IdKategori = ?",
            id
        );
    }
}