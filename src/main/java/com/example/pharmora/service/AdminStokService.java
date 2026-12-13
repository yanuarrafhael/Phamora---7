package com.example.pharmora.service;

import com.example.pharmora.model.AdminStok;
import com.example.pharmora.repository.AdminStokRepository;
import org.springframework.stereotype.Service;

@Service
public class AdminStokService {

    private final AdminStokRepository adminStokRepository;

    // Constructor injection (Spring otomatis mengisi repository-nya)
    public AdminStokService(AdminStokRepository adminStokRepository) {
        this.adminStokRepository = adminStokRepository;
    }

    // Cek login: kalau cocok, kembalikan data admin. Kalau tidak, kembalikan null
    // Parameter "akun" bisa berisi username ATAU email
    public AdminStok login(String akun, String password) {

        AdminStok admin = adminStokRepository.findByUsernameOrEmail(akun, akun);

        // Akun tidak ditemukan di database
        if (admin == null) {
            return null;
        }

        // Cocokkan password (sementara teks biasa)
        if (admin.getPassword().equals(password)) {
            return admin;
        }

        // Password salah
        return null;
    }

    // Cek apakah email ada di database
    public boolean emailTerdaftar(String email) {
        return adminStokRepository.findByEmail(email) != null;
    }

    // Ganti password berdasarkan email
    // Mengembalikan true kalau berhasil, false kalau email tidak ditemukan
    public boolean resetPassword(String email, String passwordBaru) {

        AdminStok admin = adminStokRepository.findByEmail(email);

        // Email tidak terdaftar
        if (admin == null) {
            return false;
        }

        // Ganti password lalu simpan ke database
        admin.setPassword(passwordBaru);
        adminStokRepository.save(admin);
        return true;
    }
}