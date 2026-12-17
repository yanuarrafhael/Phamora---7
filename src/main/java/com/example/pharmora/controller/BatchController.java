package com.example.pharmora.controller;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@CrossOrigin(origins = "*")
@RestController
public class BatchController {

    private final JdbcTemplate jdbc;

    public BatchController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // Baru = batch yang paling akhir masuk untuk obat itu, selebihnya Lama
    @GetMapping("/api/batch")
    public List<Map<String, Object>> daftar() {
        return jdbc.queryForList(
            "SELECT b.idbatch AS \"Kode\", o.NamaObat AS \"NamaObat\", " +
            "TO_CHAR(b.tglmasuk, 'DD/MM/YYYY') AS \"TglMasuk\", TO_CHAR(b.tglexpired, 'DD/MM/YYYY') AS \"TglExpired\", " +
            "b.stok AS \"Stok\", " +
            "CASE WHEN b.tglmasuk = MAX(b.tglmasuk) OVER (PARTITION BY b.idobat) THEN 'Baru' ELSE 'Lama' END AS \"Penanda\", " +
            "CASE WHEN b.stok = 0 THEN 'Habis' WHEN b.tglexpired < CURRENT_DATE THEN 'Kedaluwarsa' " +
            "WHEN b.tglexpired <= CURRENT_DATE + 90 THEN 'Mau kedaluwarsa' ELSE 'Tersedia' END AS \"Status\" " +
            "FROM batch_obat b JOIN obat o ON o.IdObat = b.idobat ORDER BY o.NamaObat, b.tglmasuk");
    }
}