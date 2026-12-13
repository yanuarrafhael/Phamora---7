package com.example.pharmora.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "ADMIN_STOK")
public class AdminStok {

    // Bagian atribut diisikan private
    @Id
    @Column(name = "IdAdmin")
    private String idAdmin;

    @Column(name = "NamaAdmin")
    private String namaAdmin;

    @Column(name = "Email")
    private String email;

    @Column(name = "Username")
    private String username;

    @Column(name = "Password")
    private String password;

    // Bagian Constructor
    public AdminStok() {
    }

    // Constructor dengan semua atribut
    public AdminStok(String idAdmin, String namaAdmin, String email,
                     String username, String password) {
        this.idAdmin = idAdmin;
        this.namaAdmin = namaAdmin;
        this.email = email;
        this.username = username;
        this.password = password;
    }

    // Bagian get dan set
    public String getIdAdmin() {
        return idAdmin;
    }

    public void setIdAdmin(String idAdmin) {
        this.idAdmin = idAdmin;
    }

    public String getNamaAdmin() {
        return namaAdmin;
    }

    public void setNamaAdmin(String namaAdmin) {
        this.namaAdmin = namaAdmin;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    // Bagian method (yang belum dikerjakan)
    public void login() {
        // TODO
    }

    public void logout() {
        // TODO
    }

    public void kelolaStok() {
        // TODO
    }

    public void buatLaporan() {
        // TODO
    }
}