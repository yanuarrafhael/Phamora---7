package com.example.pharmora.repository;

import com.example.pharmora.model.AdminStok;
import org.springframework.data.jpa.repository.JpaRepository;

// Penghubung ke tabel ADMIN_STOK (String = tipe data primary key)
public interface AdminStokRepository extends JpaRepository<AdminStok, String> {

    // Cari admin berdasarkan username ATAU email (untuk login)
    AdminStok findByUsernameOrEmail(String username, String email);

    // Cari admin berdasarkan email (untuk lupa password)
    AdminStok findByEmail(String email);
}