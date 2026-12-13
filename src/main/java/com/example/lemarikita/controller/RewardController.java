package com.example.lemarikita.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.transaction.annotation.Transactional;

import jakarta.servlet.http.HttpSession;

import com.example.lemarikita.model.*;
import com.example.lemarikita.repository.*;

@Controller
public class RewardController {

    private final RewardRepository rewardRepository;
    private final UserRepository userRepository;
    private final ProfilRepository profilRepository;
    private final DonasiRepository donasiRepository;

    public RewardController(
            RewardRepository rewardRepository,
            UserRepository userRepository,
            ProfilRepository profilRepository,
            DonasiRepository donasiRepository) {

        this.rewardRepository = rewardRepository;
        this.userRepository = userRepository;
        this.profilRepository = profilRepository;
        this.donasiRepository = donasiRepository;
    }

    private boolean isAdmin(HttpSession session) {
        return session.getAttribute("Login") != null
                && PeranUser.ADMIN.equals(session.getAttribute("Peran"));
    }

    // READ
    @GetMapping("/admin/reward")
    public String tampilkanReward(HttpSession session, Model model) {
    
        if (!isAdmin(session)) {
            return "redirect:/admin";
        }
    
        model.addAttribute("daftarReward", rewardRepository.findAll());
        model.addAttribute("daftarUser", userRepository.findAll());
        model.addAttribute("daftarDonasi", donasiRepository.findAll());
        model.addAttribute("daftarJenisReward", JenisReward.values());
    
        return "adminReward";
    }

    // CREATE
    @PostMapping("/admin/reward/tambah")
@Transactional
public String tambahReward(
        HttpSession session,
        @RequestParam Long idUser,
        @RequestParam Long idDonasi,
        @RequestParam Integer poin,
        @RequestParam JenisReward jenisReward,
        RedirectAttributes redirect) {

    if (!isAdmin(session)) {
        return "redirect:/admin";
    }

    try {
        if (poin == null || poin <= 0) {
            throw new RuntimeException("Poin harus lebih dari 0");
        }

        User user = userRepository.findById(idUser)
                .orElseThrow(() ->
                        new RuntimeException("User tidak ditemukan"));

        Donasi donasi = donasiRepository.findById(idDonasi)
                .orElseThrow(() ->
                        new RuntimeException("Donasi tidak ditemukan"));

        // Pastikan donasi memang milik user yang dipilih
        if (!donasi.getUser().getIdUser().equals(user.getIdUser())) {
            throw new RuntimeException(
                    "Donasi tidak sesuai dengan pengguna yang dipilih");
        }

        Profil profil = user.getProfil();

        if (profil == null) {
            throw new RuntimeException("Profil user tidak ditemukan");
        }

        Reward reward = new Reward();
        reward.setUser(user);
        reward.setDonasi(donasi);
        reward.setPoin(poin);
        reward.setJenisReward(jenisReward);

        ubahTotalPoin(profil, poin);

        rewardRepository.save(reward);
        profilRepository.save(profil);

        redirect.addFlashAttribute(
                "sukses", "Reward berhasil diberikan");

    } catch (Exception e) {
        redirect.addFlashAttribute("gagal", e.getMessage());
    }

    return "redirect:/admin/reward";
    }

    
    // UPDATE
    @PostMapping("/admin/reward/update")
    @Transactional
    public String updateReward(
            HttpSession session,
            @RequestParam Long idReward,
            @RequestParam Integer poin,
            @RequestParam JenisReward jenisReward,
            RedirectAttributes redirect) {

                if (!isAdmin(session)) {
                    return "redirect:/admin";
                }
        try {

            if (poin == null || poin <= 0) {
                throw new RuntimeException("Poin harus lebih dari 0");
            }

            Reward reward = rewardRepository.findById(idReward)
                    .orElseThrow(() ->
                            new RuntimeException("Reward tidak ditemukan"));

            Profil profil = reward.getUser().getProfil();

            // Hitung selisih poin lama dan baru
            int perubahanPoin = poin - reward.getPoin();

            ubahTotalPoin(profil, perubahanPoin);

            reward.setPoin(poin);
            reward.setJenisReward(jenisReward);

            rewardRepository.save(reward);
            profilRepository.save(profil);

            redirect.addFlashAttribute(
                    "sukses", "Reward berhasil diperbarui");

        } catch (Exception e) {
            redirect.addFlashAttribute(
                    "gagal", e.getMessage());
        }

        return "redirect:/admin/reward";
    }

    // DELETE
    @PostMapping("/admin/reward/hapus")
    @Transactional
    public String hapusReward(
            HttpSession session,
            @RequestParam Long idReward,
            RedirectAttributes redirect) {

                if (!isAdmin(session)) {
                    return "redirect:/admin";
                }

        try {

            Reward reward = rewardRepository.findById(idReward)
                    .orElseThrow(() ->
                            new RuntimeException("Reward tidak ditemukan"));

            Profil profil = reward.getUser().getProfil();

            // Kurangi kembali poin reward
            ubahTotalPoin(profil, -reward.getPoin());

            rewardRepository.delete(reward);
            profilRepository.save(profil);

            redirect.addFlashAttribute(
                    "sukses", "Reward berhasil dihapus");

        } catch (Exception e) {
            redirect.addFlashAttribute(
                    "gagal", e.getMessage());
        }

        return "redirect:/admin/reward";
    }

    // Mengubah total poin sekaligus level
    private void ubahTotalPoin(Profil profil, int perubahan) {

        int totalBaru = profil.getTotalPoin() + perubahan;

        if (totalBaru < 0) {
            throw new RuntimeException(
                    "Total poin user tidak mencukupi untuk perubahan ini");
        }

        profil.setTotalPoin(totalBaru);
        profil.setLevel((totalBaru / 500) + 1);
    }
}