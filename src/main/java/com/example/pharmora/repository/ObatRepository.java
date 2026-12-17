package com.example.pharmora.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Date;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Repository
public class ObatRepository {

    // Alias diberi tanda kutip supaya nama field JSON tetap PascalCase di PostgreSQL
    private static final String SELECT =
        "SELECT o.IdObat AS \"IdObat\", o.NamaObat AS \"NamaObat\", o.IdKategori AS \"IdKategori\", " +
        "COALESCE(k.NamaKategori, o.IdKategori) AS \"NamaKategori\", " +
        "o.Stok AS \"Stok\", TO_CHAR(o.TanggalObatMasuk, 'DD/MM/YYYY') AS \"TglMasuk\", " +
        "TO_CHAR(o.TanggalObatKeluar, 'DD/MM/YYYY') AS \"TglKeluar\", " +
        "TO_CHAR(o.TanggalExpired, 'DD/MM/YYYY') AS \"TglExpired\", " +
        "TO_CHAR(o.TanggalExpired, 'YYYY-MM-DD') AS \"TglExpiredIso\", o.Deskripsi AS \"Deskripsi\", " +
        // daftar batch (JSON teks) yang masih punya stok, yang paling cepat kedaluwarsa di urutan pertama
        "(SELECT COALESCE(json_agg(json_build_object('kode', b.idbatch, " +
        "'masuk', TO_CHAR(b.tglmasuk, 'DD/MM/YYYY'), 'exp', TO_CHAR(b.tglexpired, 'DD/MM/YYYY'), " +
        "'expIso', TO_CHAR(b.tglexpired, 'YYYY-MM-DD'), 'stok', b.stok) " +
        "ORDER BY b.tglexpired, b.tglmasuk, b.idbatch), '[]'::json)::text " +
        "FROM batch_obat b WHERE b.idobat = o.idobat AND b.stok > 0) AS \"Batch\" " +
        "FROM obat o LEFT JOIN kategori k ON k.IdKategori = o.IdKategori ";

    private final JdbcTemplate jdbc;

    public ObatRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Map<String, Object>> daftar() {
        return jdbc.queryForList(SELECT + "ORDER BY o.IdObat");
    }

    public Map<String, Object> cari(String id) {
        List<Map<String, Object>> h = jdbc.queryForList(SELECT + "WHERE o.IdObat = ?", id);
        return h.isEmpty() ? null : h.get(0);
    }

    public List<Map<String, Object>> daftarKategori() {
        return jdbc.queryForList("SELECT IdKategori AS \"IdKategori\", NamaKategori AS \"NamaKategori\" FROM kategori ORDER BY IdKategori");
    }

    public boolean kategoriAda(String id) {
        Integer n = jdbc.queryForObject(
            "SELECT COUNT(*) FROM kategori WHERE IdKategori = ?",
            Integer.class, id
        );
        return n != null && n > 0;
    }

    public boolean namaAda(String nama, String kecualiId) {
        Integer n = jdbc.queryForObject(
            "SELECT COUNT(*) FROM obat WHERE NamaObat = ? AND IdObat <> ?",
            Integer.class, nama, kecualiId
        );
        return n != null && n > 0;
    }

    public String buatIdBaru() {
        Integer t = jdbc.queryForObject(
            "SELECT COALESCE(MAX(CAST(SUBSTRING(IdObat, 3) AS INTEGER)), 0) FROM obat",
            Integer.class
        );
        return String.format("OB%03d", (t == null ? 0 : t) + 1);
    }

    // Tambah obat
    @Transactional
    public void simpan(String id, String nama, String kat, int stok,
                       LocalDate masuk, LocalDate keluar, LocalDate exp, String desk) {

        jdbc.update(
            "INSERT INTO obat (IdObat, IdKategori, NamaObat, Harga, Stok, TanggalExpired, Deskripsi, " +
            "TanggalObatMasuk, TanggalObatKeluar, JumlahKeluar) VALUES (?, ?, ?, 0, ?, ?, ?, ?, ?, 0)",
            id, kat, nama, stok, Date.valueOf(exp), desk,
            Timestamp.valueOf(masuk.atStartOfDay()),
            keluar == null ? null : Timestamp.valueOf(keluar.atStartOfDay())
        );

        // obat baru otomatis punya satu batch
        jdbc.update("INSERT INTO batch_obat (idbatch, idobat, tglmasuk, tglexpired, stok) VALUES (?, ?, ?, ?, ?)",
            id.trim() + "-" + masuk.format(java.time.format.DateTimeFormatter.ofPattern("ddMMyy")),
            id, Date.valueOf(masuk), Date.valueOf(exp), stok);

        perbaruiJumlahKategori(kat);
    }

    // Edit obat
    @Transactional
    public int ubah(String id, String nama, String kat, int stok,
                    LocalDate masuk, LocalDate keluar, LocalDate exp, String desk) {

        // Ambil kategori lama sebelum data diubah
        List<String> kategoriLama = jdbc.queryForList(
            "SELECT IdKategori FROM obat WHERE IdObat = ?",
            String.class, id
        );

        int hasil = jdbc.update(
            "UPDATE obat SET NamaObat = ?, IdKategori = ?, Stok = ?, TanggalExpired = ?, Deskripsi = ?, " +
            "TanggalObatMasuk = ?, TanggalObatKeluar = ? WHERE IdObat = ?",
            nama, kat, stok, Date.valueOf(exp), desk,
            Timestamp.valueOf(masuk.atStartOfDay()),
            keluar == null ? null : Timestamp.valueOf(keluar.atStartOfDay()),
            id
        );

        if (hasil > 0) {
            // selisih stok dan tanggal kedaluwarsa dari form diterapkan ke batch yang paling baru
            jdbc.update("UPDATE batch_obat SET stok = GREATEST(stok + (? - (SELECT COALESCE(SUM(stok), 0) FROM batch_obat WHERE idobat = ?)), 0), " +
                "tglexpired = ? WHERE idbatch = (SELECT idbatch FROM batch_obat WHERE idobat = ? ORDER BY tglmasuk DESC, idbatch DESC LIMIT 1)",
                stok, id, Date.valueOf(exp), id);

            // Perbarui kategori lama
            if (!kategoriLama.isEmpty()) {
                perbaruiJumlahKategori(kategoriLama.get(0));
            }

            // Perbarui kategori baru
            perbaruiJumlahKategori(kat);
        }

        return hasil;
    }

    // Hapus obat
    @Transactional
    public int hapus(String id) {

        // Ambil kategori obat sebelum dihapus
        List<String> kategoriLama = jdbc.queryForList(
            "SELECT IdKategori FROM obat WHERE IdObat = ?",
            String.class, id
        );

        int hasil = jdbc.update(
            "DELETE FROM obat WHERE IdObat = ?", id
        );

        if (hasil > 0 && !kategoriLama.isEmpty()) {
            perbaruiJumlahKategori(kategoriLama.get(0));
        }

        return hasil;
    }

    // Sinkronisasi jumlah stok kategori dengan total stok obat
    private void perbaruiJumlahKategori(String idKategori) {
        jdbc.update(
            "UPDATE kategori SET Jumlah = (" +
            "SELECT COALESCE(SUM(o.Stok), 0) FROM obat o WHERE o.IdKategori = ?" +
            ") WHERE IdKategori = ?",
            idKategori, idKategori
        );
    }
}