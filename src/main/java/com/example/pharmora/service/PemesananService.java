package com.example.pharmora.service;

import com.example.pharmora.model.Pemesanan;
import com.example.pharmora.repository.PemesananRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.List;
import java.util.Map;

// IllegalArgumentException = pesan untuk pengguna, transaksi ikut dibatalkan
@Service
public class PemesananService {

    private static final DateTimeFormatter TGL =
        DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);
    private final PemesananRepository repo;

    public PemesananService(PemesananRepository repo) {
        this.repo = repo;
    }

    public List<Map<String, Object>> daftar() {
        return repo.daftar();
    }

    public Map<String, Object> pilihan() {
        return Map.of("supplier", repo.supplier(), "obat", repo.namaObat());
    }

    @Transactional
    public void simpan(String id, Pemesanan data) {
        LocalDate tgl;
        int jumlah;
        try {
            tgl = LocalDate.parse(data.tanggal(), TGL);
            jumlah = Integer.parseInt(data.jumlah());
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Tanggal harus dd/mm/yyyy dan jumlah harus angka");
        }
        if (jumlah <= 0) throw new IllegalArgumentException("Jumlah harus lebih dari 0");

        List<Map<String, Object>> obat = repo.cariObat(data.obat());
        if (obat.isEmpty()) throw new IllegalArgumentException("Obat belum terdaftar, tambahkan dulu di Data Obat");

        if (id == null) {
            id = repo.idBaru();
            repo.simpan(id, tgl, data.supplier());
        } else {
            pastikanBelum(id);
            if (repo.detail(id).size() > 1) throw new IllegalArgumentException("Pesanan berisi beberapa obat, tidak bisa diedit di sini");
            repo.ubah(id, tgl, data.supplier());
            repo.hapusDetail(id);
        }
        repo.simpanDetail(id, obat.get(0).get("nama"), obat.get(0).get("kategori"), jumlah);
        if ("Diterima".equals(data.status())) terima(id, tanggalExpired(data.expired()));
    }

    @Transactional
    public void terima(String id, LocalDate expired) {
        if (expired == null || !expired.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Tanggal kedaluwarsa harus setelah hari ini");
        }
        if (!repo.tandaiDiterima(id)) throw new IllegalArgumentException("Pesanan sudah diterima atau tidak ditemukan");
        for (Map<String, Object> d : repo.detail(id)) {
            repo.terimaBatch(String.valueOf(d.get("idobat")), ((Number) d.get("jumlah")).intValue(), expired, id);
        }
        repo.sinkronKategori();
    }

    private LocalDate tanggalExpired(String teks) {
        try {
            return LocalDate.parse(teks == null ? "" : teks, TGL);
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Tanggal kedaluwarsa wajib diisi (dd/mm/yyyy) kalau status Sudah");
        }
    }

    @Transactional
    public void hapus(String id) {
        // riwayat yang sudah diterima boleh dihapus, stok tidak berubah
        repo.hapusDetail(id);
        repo.hapus(id);
    }

    private void pastikanBelum(String id) {
        if (!repo.masihBelum(id)) throw new IllegalArgumentException("Pesanan yang sudah diterima tidak bisa diubah atau dihapus");
    }
}