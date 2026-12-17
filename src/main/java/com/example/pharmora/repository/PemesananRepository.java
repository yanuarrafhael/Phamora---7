package com.example.pharmora.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Date;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Repository
public class PemesananRepository {

    private final JdbcTemplate jdbc;

    public PemesananRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Map<String, Object>> daftar() {
        return jdbc.queryForList(
            "SELECT p.IdPemesanan AS \"Id\", p.IdSupplier AS \"IdSupplier\", s.NamaSupplier AS \"NamaSupplier\", " +
            "TO_CHAR(p.TglPemesanan, 'DD/MM/YYYY') AS \"Tanggal\", d.NamaObat AS \"NamaObat\", " +
            "d.JumlahMasuk AS \"Jumlah\", p.Status AS \"Status\" FROM pemesanan p " +
            "JOIN supplier s ON s.IdSupplier = p.IdSupplier " +
            "LEFT JOIN detail_pemesanan d ON d.IdPemesanan = p.IdPemesanan ORDER BY p.IdPemesanan");
    }

    public List<Map<String, Object>> supplier() {
        return jdbc.queryForList("SELECT IdSupplier AS \"Id\", NamaSupplier AS \"Nama\" FROM supplier ORDER BY 2");
    }

    public List<Map<String, Object>> namaObat() {
        return jdbc.queryForList("SELECT NamaObat AS \"Nama\" FROM obat ORDER BY 1");
    }

    public List<Map<String, Object>> cariObat(String nama) {
        return jdbc.queryForList(
            "SELECT o.NamaObat AS \"nama\", k.NamaKategori AS \"kategori\" FROM obat o " +
            "JOIN kategori k ON k.IdKategori = o.IdKategori WHERE LOWER(o.NamaObat) = LOWER(?)", nama);
    }

    public void simpan(String id, LocalDate tgl, String supplier) {
        jdbc.update("INSERT INTO pemesanan (IdPemesanan, TglPemesanan, IdSupplier, IdAdmin, Status) " +
            "VALUES (?, ?, ?, 'AD001', 'Belum')", id, Date.valueOf(tgl), supplier);
    }

    public void ubah(String id, LocalDate tgl, String supplier) {
        jdbc.update("UPDATE pemesanan SET TglPemesanan = ?, IdSupplier = ? WHERE IdPemesanan = ?",
            Date.valueOf(tgl), supplier, id);
    }

    public void simpanDetail(String id, Object nama, Object kategori, int jumlah) {
        jdbc.update("INSERT INTO detail_pemesanan (IdPemesanan, IdObat, NamaObat, KategoriObat, JumlahMasuk) " +
            "VALUES (?, (SELECT IdObat FROM obat WHERE NamaObat = ? LIMIT 1), ?, ?, ?)",
            id, nama, nama, kategori, jumlah);
    }

    public List<Map<String, Object>> detail(String id) {
        return jdbc.queryForList(
            "SELECT IdObat AS \"idobat\", NamaObat AS \"nama\", JumlahMasuk AS \"jumlah\" FROM detail_pemesanan WHERE IdPemesanan = ?", id);
    }

    public void hapusDetail(String id) {
        jdbc.update("DELETE FROM detail_pemesanan WHERE IdPemesanan = ?", id);
    }

    public void hapus(String id) {
        jdbc.update("DELETE FROM pemesanan WHERE IdPemesanan = ?", id);
    }

    public boolean tandaiDiterima(String id) {
        return jdbc.update("UPDATE pemesanan SET Status = 'Diterima' WHERE IdPemesanan = ? AND Status = 'Belum'", id) > 0;
    }

    // tiap barang yang diterima menjadi batch baru dengan kode IdObat-DDMMYY
    public void terimaBatch(String idObat, int jumlah, LocalDate expired, String idPemesanan) {
        String dasar = idObat.trim() + "-" + LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("ddMMyy"));
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM batch_obat WHERE idbatch LIKE ?", Integer.class, dasar + "%");
        String id = (n == null || n == 0) ? dasar : dasar + "-" + (n + 1);
        jdbc.update("INSERT INTO batch_obat (idbatch, idobat, tglmasuk, tglexpired, stok, idpemesanan) VALUES (?, ?, CURRENT_DATE, ?, ?, ?)",
            id, idObat, Date.valueOf(expired), jumlah, idPemesanan);
        jdbc.update("UPDATE obat SET Stok = Stok + ? WHERE IdObat = ?", jumlah, idObat);
        jdbc.update("UPDATE obat SET TanggalExpired = (SELECT MIN(tglexpired) FROM batch_obat WHERE idobat = ? AND stok > 0) WHERE IdObat = ?", idObat, idObat);
    }

    public void sinkronKategori() {
        jdbc.update("UPDATE kategori k SET Jumlah = (SELECT COALESCE(SUM(o.Stok), 0) FROM obat o WHERE o.IdKategori = k.IdKategori)");
    }

    // meneruskan format ID yang sudah ada, misalnya XX005 menjadi XX006
    public String idBaru() {
        List<String> ids = jdbc.queryForList("SELECT TRIM(IdPemesanan) FROM pemesanan ORDER BY IdPemesanan DESC LIMIT 1", String.class);
        if (ids.isEmpty()) return "PM001";
        String huruf = ids.get(0).replaceAll("[0-9]", "");
        String angka = ids.get(0).replaceAll("[^0-9]", "");
        return huruf + String.format("%0" + angka.length() + "d", Integer.parseInt(angka) + 1);
    }

    public boolean masihBelum(String id) {
        Integer n = jdbc.queryForObject(
            "SELECT COUNT(*) FROM pemesanan WHERE IdPemesanan = ? AND Status = 'Belum'", Integer.class, id);
        return n != null && n > 0;
    }
}