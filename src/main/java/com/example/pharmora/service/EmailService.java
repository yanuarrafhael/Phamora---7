package com.example.pharmora.service;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private final JavaMailSender mailSender;

    // Alamat pengirim dari application.properties / application-secret.properties
    // (kosong kalau tidak diisi)
    @Value("${spring.mail.username:}")
    private String pengirim;

    // Constructor injection
    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    // Dijalankan sekali saat aplikasi menyala: cek apakah email pengirim terbaca
    @PostConstruct
    public void cekKonfigurasi() {
        if (emailAktif()) {
            System.out.println("=== Email pengirim terbaca: '" + pengirim + "' (OTP dikirim ke email asli) ===");
        } else {
            System.out.println("=== Email pengirim KOSONG (MODE DEMO: OTP hanya dicetak di terminal) ===");
        }
    }

    // Cek apakah email pengirim sudah diatur
    // true = OTP dikirim ke email asli, false = mode demo (OTP dicetak di terminal)
    public boolean emailAktif() {
        return pengirim != null && !pengirim.isBlank();
    }

    // Kirim kode OTP ke email tujuan
    // Kalau gagal (misalnya password email salah), method ini melempar exception
    public void kirimOtp(String tujuan, String otp) {

        // MODE DEMO: email pengirim belum diatur, kode cukup dicetak di terminal
        if (!emailAktif()) {
            System.out.println("=== [MODE DEMO] OTP untuk " + tujuan + " : " + otp + " ===");
            return;
        }

        // MODE EMAIL: kirim kode ke inbox
        SimpleMailMessage pesan = new SimpleMailMessage();
        pesan.setFrom(pengirim);
        pesan.setTo(tujuan);
        pesan.setSubject("Kode OTP Pharmora");
        pesan.setText("Halo,\n\n"
                + "Kode OTP untuk mengatur ulang password akun Pharmora Anda adalah:\n\n"
                + otp + "\n\n"
                + "Kode berlaku selama 5 menit. Jangan berikan kode ini kepada siapa pun.\n\n"
                + "Jika Anda tidak merasa meminta kode ini, abaikan email ini.\n\n"
                + "Pharmora - Obat Terkelola, Pasien Terlayani");

        mailSender.send(pesan);
    }
}