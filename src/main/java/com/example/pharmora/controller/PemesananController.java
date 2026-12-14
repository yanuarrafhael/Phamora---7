package com.example.pharmora.controller;

import com.example.pharmora.model.Pemesanan;
import com.example.pharmora.service.PemesananService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@CrossOrigin(origins = "*")
@RestController
@RequestMapping("/api/pemesanan")
public class PemesananController {

    private final PemesananService service;

    public PemesananController(PemesananService service) {
        this.service = service;
    }

    @GetMapping
    public List<Map<String, Object>> daftar() {
        return service.daftar();
    }

    @GetMapping("/pilihan")
    public Map<String, Object> pilihan() {
        return service.pilihan();
    }

    @PostMapping
    public Map<String, String> tambah(@RequestBody Pemesanan data) {
        service.simpan(null, data);
        return Map.of("pesan", "Data berhasil disimpan");
    }

    @PutMapping("/{id}")
    public Map<String, String> ubah(@PathVariable String id, @RequestBody Pemesanan data) {
        service.simpan(id, data);
        return Map.of("pesan", "Data berhasil diubah");
    }

    @PutMapping("/{id}/terima")
    public Map<String, String> terima(@PathVariable String id) {
        service.terima(id);
        return Map.of("pesan", "Pesanan diterima");
    }

    @DeleteMapping("/{id}")
    public Map<String, String> hapus(@PathVariable String id) {
        service.hapus(id);
        return Map.of("pesan", "Pesanan dihapus");
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> gagal(IllegalArgumentException e) {
        return ResponseEntity.badRequest().body(Map.of("pesan", e.getMessage()));
    }
}