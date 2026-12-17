package com.example.pharmora.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Repository
public class ResepRepository {

    public record ObatStok(String nama, int stok) {}

    private final JdbcTemplate jdbc;

    public ResepRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Map<String, Object>> daftarObat() {
        return jdbc.queryForList("SELECT IdObat AS \"IdObat\", NamaObat AS \"NamaObat\", (SELECT COALESCE(SUM(b.stok), 0) FROM batch_obat b WHERE b.idobat = obat.idobat AND b.tglexpired >= CURRENT_DATE) AS \"Stok\" FROM obat ORDER BY IdObat");
    }

    public String cariIdPasien(String nama) {
        List<String> hasil = jdbc.queryForList(
            "SELECT IdPasien FROM pasien WHERE NamaPasien = ? LIMIT 1", String.class, nama);
        return hasil.isEmpty() ? null : hasil.get(0);
    }

    public ObatStok cariObat(String idObat) {
        List<ObatStok> hasil = jdbc.query(
            "SELECT NamaObat, (SELECT COALESCE(SUM(b.stok), 0) FROM batch_obat b WHERE b.idobat = obat.idobat AND b.tglexpired >= CURRENT_DATE) AS Stok FROM obat WHERE IdObat = ?",
            (rs, i) -> new ObatStok(rs.getString("NamaObat"), rs.getInt("Stok")),
            idObat);
        return hasil.isEmpty() ? null : hasil.get(0);
    }

    public String buatIdBaru() {
        Integer terakhir = jdbc.queryForObject(
            "SELECT COALESCE(MAX(CAST(SUBSTRING(IdResep, 3) AS INTEGER)), 0) FROM resep",
            Integer.class);
        return String.format("RS%03d", (terakhir == null ? 0 : terakhir) + 1);
    }

    public void simpanResep(String idResep, String idPasien, String idAdmin, LocalDate tgl, String status) {
        jdbc.update(
            "INSERT INTO resep (IdResep, IdPasien, IdAdmin, TglResep, Status) VALUES (?, ?, ?, ?, ?)",
            idResep, idPasien, idAdmin, java.sql.Date.valueOf(tgl), status);
    }

    public void simpanDetail(String idResep, String idObat, int jumlah) {
        jdbc.update(
            "INSERT INTO detail_resep (IdResep, IdObat, Jumlah) VALUES (?, ?, ?)",
            idResep, idObat, jumlah);
    }

    // ambil dari batch yang paling cepat kedaluwarsa, batch kedaluwarsa tidak dipakai
    public void kurangiStok(String idObat, int jumlah) {
        int sisa = jumlah;
        for (Map<String, Object> b : jdbc.queryForList(
                "SELECT idbatch AS \"id\", stok AS \"stok\" FROM batch_obat WHERE idobat = ? AND stok > 0 " +
                "AND tglexpired >= CURRENT_DATE ORDER BY tglexpired, tglmasuk, idbatch", idObat)) {
            if (sisa <= 0) break;
            int ambil = Math.min(sisa, ((Number) b.get("stok")).intValue());
            jdbc.update("UPDATE batch_obat SET stok = stok - ? WHERE idbatch = ?", ambil, b.get("id"));
            sisa -= ambil;
        }
        jdbc.update(
            "UPDATE obat SET Stok = Stok - ?, JumlahKeluar = JumlahKeluar + ?, TanggalObatKeluar = (NOW() AT TIME ZONE 'Asia/Jakarta') WHERE IdObat = ?",
            jumlah, jumlah, idObat);
        jdbc.update("UPDATE obat SET TanggalExpired = (SELECT MIN(tglexpired) FROM batch_obat WHERE idobat = ? AND stok > 0) " +
            "WHERE IdObat = ? AND EXISTS (SELECT 1 FROM batch_obat WHERE idobat = ? AND stok > 0)", idObat, idObat, idObat);
    }
        public List<Map<String, Object>> daftarResep() {
        return jdbc.queryForList(
            "SELECT r.IdResep AS \"IdResep\", p.NamaPasien AS \"NamaPasien\", " +
            "TO_CHAR(r.TglResep, 'YYYY-MM-DD') AS \"TglResep\", r.Status AS \"Status\" " +
            "FROM resep r JOIN pasien p ON p.IdPasien = r.IdPasien ORDER BY r.IdResep");
    }

    public int hapusResep(String idResep) {
        // kembalikan stok ke batch yang paling akhir masuk
        for (Map<String, Object> d : jdbc.queryForList("SELECT IdObat AS \"id\", Jumlah AS \"jumlah\" FROM detail_resep WHERE IdResep = ?", idResep)) {
            jdbc.update("UPDATE batch_obat SET stok = stok + ? WHERE idbatch = (SELECT idbatch FROM batch_obat WHERE idobat = ? ORDER BY tglmasuk DESC, idbatch DESC LIMIT 1)",
                d.get("jumlah"), d.get("id"));
        }
        // kembalikan stok obat dari detail resep
        jdbc.update(
            "UPDATE obat SET Stok = obat.Stok + d.Jumlah, JumlahKeluar = GREATEST(obat.JumlahKeluar - d.Jumlah, 0) " +
            "FROM detail_resep d WHERE d.IdObat = obat.IdObat AND d.IdResep = ?", idResep);
        jdbc.update("DELETE FROM detail_resep WHERE IdResep = ?", idResep);
        return jdbc.update("DELETE FROM resep WHERE IdResep = ?", idResep);
    }
}