
package com.example.pharmora.controller;

import com.example.pharmora.service.LaporanService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@CrossOrigin(origins = "*")
@RestController
public class LaporanController {

    private final LaporanService service;

    public LaporanController(LaporanService service) {
        this.service = service;
    }

    /** Empat kartu ringkasan dashboard. */
    @GetMapping("/api/dashboard/summary")
    public Map<String, Object> ringkasan() {
        return service.ringkasan();
    }

    @GetMapping("/api/laporan/stok")
    public List<Map<String, Object>> stok() {
        return service.stok();
    }

    @GetMapping("/api/laporan/supplier")
    public List<Map<String, Object>> supplier() {
        return service.supplier();
    }

    @GetMapping("/api/laporan/resep")
    public List<Map<String, Object>> resep() {
        return service.resep();
    }
}
