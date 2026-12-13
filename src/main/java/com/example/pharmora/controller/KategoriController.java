
package com.example.pharmora.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.pharmora.repository.KategoriRepository;

@CrossOrigin(origins = "*")
@RestController
@RequestMapping("/api/kategori")
public class KategoriController {

    private final KategoriRepository kategoriRepository;

    public KategoriController(KategoriRepository kategoriRepository) {
        this.kategoriRepository = kategoriRepository;
    }

    // Menampilkan semua kategori
    @GetMapping
    public List<Map<String, Object>> daftar() {
        return kategoriRepository.daftar();
    }

    // Menambahkan kategori
    @PostMapping
    public ResponseEntity<?> tambah(@RequestBody Map<String, String> data) {
        String nama = data.getOrDefault("namaKategori", "").trim();

        if (nama.isEmpty()) {
            return ResponseEntity.badRequest()
                .body(Map.of("pesan", "Nama kategori tidak boleh kosong."));
        }

        if (nama.length() > 20) {
            return ResponseEntity.badRequest()
                .body(Map.of("pesan", "Nama kategori maksimal 20 karakter."));
        }

        if (kategoriRepository.namaAda(nama, "")) {
            return ResponseEntity.badRequest()
                .body(Map.of("pesan", "Nama kategori sudah digunakan."));
        }

        String id = kategoriRepository.buatIdBaru();
        kategoriRepository.simpan(id, nama);

        return ResponseEntity.ok(
            Map.of("pesan", "Kategori berhasil ditambahkan.")
        );
    }

    // Mengubah nama kategori
    @PutMapping("/{id}")
    public ResponseEntity<?> ubah(
            @PathVariable String id,
            @RequestBody Map<String, String> data) {

        Map<String, Object> kategori = kategoriRepository.cari(id);

        if (kategori == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("pesan", "Kategori tidak ditemukan."));
        }

        String nama = data.getOrDefault("namaKategori", "").trim();

        if (nama.isEmpty()) {
            return ResponseEntity.badRequest()
                .body(Map.of("pesan", "Nama kategori tidak boleh kosong."));
        }

        if (nama.length() > 20) {
            return ResponseEntity.badRequest()
                .body(Map.of("pesan", "Nama kategori maksimal 20 karakter."));
        }

        if (kategoriRepository.namaAda(nama, id)) {
            return ResponseEntity.badRequest()
                .body(Map.of("pesan", "Nama kategori sudah digunakan."));
        }

        kategoriRepository.ubah(id, nama);

        return ResponseEntity.ok(
            Map.of("pesan", "Kategori berhasil diubah.")
        );
    }

    // Menghapus kategori
    @DeleteMapping("/{id}")
    public ResponseEntity<?> hapus(@PathVariable String id) {

        Map<String, Object> kategori = kategoriRepository.cari(id);

        if (kategori == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("pesan", "Kategori tidak ditemukan."));
        }

        if (kategoriRepository.sedangDigunakan(id)) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("pesan",
                    "Kategori tidak dapat dihapus karena masih digunakan oleh obat."));
        }

        String nama = String.valueOf(kategori.get("NamaKategori"));

        if (kategoriRepository.adaDiRiwayat(nama)) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("pesan",
                    "Kategori tidak dapat dihapus karena masih tercatat dalam riwayat pemesanan."));
        }

        kategoriRepository.hapus(id);

        return ResponseEntity.ok(
            Map.of("pesan", "Kategori berhasil dihapus.")
        );
    }
}