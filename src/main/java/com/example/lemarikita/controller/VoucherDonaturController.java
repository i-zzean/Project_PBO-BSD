package com.example.lemarikita.controller;

import java.time.LocalDate;
import java.util.UUID;

import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.example.lemarikita.model.Profil;
import com.example.lemarikita.model.StatusVoucher;
import com.example.lemarikita.model.User;
import com.example.lemarikita.model.Voucher;
import com.example.lemarikita.model.VoucherDonatur;
import com.example.lemarikita.repository.ProfilRepository;
import com.example.lemarikita.repository.UserRepository;
import com.example.lemarikita.repository.VoucherDonaturRepository;
import com.example.lemarikita.repository.VoucherRepository;

import jakarta.servlet.http.HttpSession;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;
import com.example.lemarikita.model.VoucherDonatur;
import com.example.lemarikita.model.StatusVoucher;
import com.example.lemarikita.model.PeranUser;


@Controller
public class VoucherDonaturController {

    private final UserRepository userRepository;
    private final VoucherRepository voucherRepository;
    private final VoucherDonaturRepository voucherDonaturRepository;
    private final ProfilRepository profilRepository;

    public VoucherDonaturController(
            UserRepository userRepository,
            VoucherRepository voucherRepository,
            VoucherDonaturRepository voucherDonaturRepository,
            ProfilRepository profilRepository) {

        this.userRepository = userRepository;
        this.voucherRepository = voucherRepository;
        this.voucherDonaturRepository = voucherDonaturRepository;
        this.profilRepository = profilRepository;
    }

    private boolean isDonatur(HttpSession session) {
        return session.getAttribute("Login") != null
                && PeranUser.DONATUR.equals(session.getAttribute("Peran"));
    }

    @PostMapping("/voucher/tukar")
    @Transactional
    public String tukarVoucher(
            @RequestParam Long idVoucher,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        // Validasi session (tidak diubah)
        Long idUser = (Long) session.getAttribute("Login");

        // Validasi session
        if (!isDonatur(session)) {
            return "redirect:/login";
        }

        // Ambil data pengguna
        User user = userRepository.findById(idUser).orElse(null);

        if (user == null || user.getProfil() == null) {
            redirectAttributes.addFlashAttribute(
                    "error", "Data pengguna tidak ditemukan.");
            return "redirect:/toko";
        }

        // Ambil data voucher
        Voucher voucher = voucherRepository.findById(idVoucher).orElse(null);

        if (voucher == null) {
            redirectAttributes.addFlashAttribute(
                    "error", "Voucher tidak ditemukan.");
            return "redirect:/toko";
        }

        Profil profil = user.getProfil();

        // Cek apakah pengguna sudah memiliki voucher yang sama
        boolean sudahPunya = voucherDonaturRepository.existsByUserAndVoucherAndStatusPenggunaan(
                user,
                voucher,
                StatusVoucher.TERSEDIA
        );

        if (sudahPunya) {
        redirectAttributes.addFlashAttribute(
            "error", "Kamu masih memiliki voucher ini yang belum digunakan.");

        return "redirect:/toko";
        }

        // Cek masa berlaku
        if (voucher.getMasaBerlaku() == null ||
                voucher.getMasaBerlaku().isBefore(LocalDate.now())) {

            redirectAttributes.addFlashAttribute(
                    "error", "Voucher sudah kedaluwarsa.");
            return "redirect:/toko";
        }

        if (voucher.getBatasPenggunaan() == null ||
        voucher.getBatasPenggunaan() <= 0) {

            redirectAttributes.addFlashAttribute(
                    "error", "Kuota voucher sudah habis.");
            return "redirect:/toko";
        }

        // Cek jumlah poin
        if (voucher.getPoinDibutuhkan() == null ||
                voucher.getPoinDibutuhkan() <= 0) {

            redirectAttributes.addFlashAttribute(
                    "error", "Jumlah poin voucher tidak valid.");
            return "redirect:/toko";
        }

        if (profil.getTotalPoin() < voucher.getPoinDibutuhkan()) {
            redirectAttributes.addFlashAttribute(
                    "error", "Poin kamu belum mencukupi untuk menukar voucher ini.");
            return "redirect:/toko";
        }

        // Kurangi poin pengguna
        profil.tambahPoin(-voucher.getPoinDibutuhkan());
        profilRepository.save(profil);

        // Buat kode voucher unik
        String kodeVoucher;

        do {
            kodeVoucher = "LK-" + UUID.randomUUID()
                    .toString()
                    .replace("-", "")
                    .substring(0, 10)
                    .toUpperCase();

        } while (voucherDonaturRepository.findByKodeVoucher(kodeVoucher).isPresent());

        // Simpan voucher milik donatur
        VoucherDonatur voucherDonatur = new VoucherDonatur();

        voucherDonatur.setVoucher(voucher);
        voucherDonatur.setUser(user);
        voucherDonatur.setKodeVoucher(kodeVoucher);
        voucherDonatur.setStatusPenggunaan(StatusVoucher.TERSEDIA);

        // Kurangi kuota voucher
        voucher.setBatasPenggunaan(voucher.getBatasPenggunaan() - 1);
        voucherRepository.save(voucher);
        voucherDonaturRepository.save(voucherDonatur);

        redirectAttributes.addFlashAttribute(
                "success", "Voucher berhasil ditukar! Kode: " + kodeVoucher);

        return "redirect:/toko";
    }
}
