
package com.example.lemarikita.controller;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.example.lemarikita.model.PeranUser;
import com.example.lemarikita.model.User;
import com.example.lemarikita.model.Voucher;
import com.example.lemarikita.repository.ProfilRepository;
import com.example.lemarikita.repository.UserRepository;
import com.example.lemarikita.repository.VoucherRepository;
import com.example.lemarikita.repository.VoucherDonaturRepository;

import jakarta.servlet.http.HttpSession;

@Controller
public class VoucherController {

    private final UserRepository userRepository;
    private final ProfilRepository profilRepository;
    private final VoucherRepository voucherRepository;
    private final VoucherDonaturRepository voucherDonaturRepository;

    public VoucherController(
            UserRepository userRepository,
            ProfilRepository profilRepository,
            VoucherRepository voucherRepository,
            VoucherDonaturRepository voucherDonaturRepository) {

        this.userRepository = userRepository;
        this.profilRepository = profilRepository;
        this.voucherRepository = voucherRepository;
        this.voucherDonaturRepository = voucherDonaturRepository;
    }

    private boolean isDonatur(HttpSession session) {
        return session.getAttribute("Login") != null
                && PeranUser.DONATUR.equals(session.getAttribute("Peran"));
    }
    
    private boolean isAdmin(HttpSession session) {
        return session.getAttribute("Login") != null
                && PeranUser.ADMIN.equals(session.getAttribute("Peran"));
    }

    // ==========================================
    // HALAMAN TOKO DONATUR
    // ==========================================

    @GetMapping("/toko")
    public String tampilkanVoucher(HttpSession session, Model model) {

        Long idUser = (Long) session.getAttribute("Login");

        if (!isDonatur(session)) {
            return "redirect:/login";
        }

        User user = userRepository.findById(idUser).orElseThrow();

        model.addAttribute("user", user);
        model.addAttribute("profil", user.getProfil());
        model.addAttribute("daftarVoucher", voucherRepository.findAll());
        model.addAttribute("daftarVoucherSaya",voucherDonaturRepository.findByUserIdUserOrderByTanggalPenukaranDesc(idUser));

        return "Toko";
    }

    // ==========================================
    // TAMPILKAN MANAJEMEN VOUCHER (ADMIN)
    // ==========================================

    @GetMapping("/admin/voucher")
    public String tampilkanManajemenVoucher(
            HttpSession session,
            Model model) {

                if (!isAdmin(session)) {
                    return "redirect:/admin";
                }

        model.addAttribute("daftarVoucher", voucherRepository.findAll());

        return "adminVoucher";
    }

    // ==========================================
    // TAMBAH VOUCHER
    // ==========================================

    @PostMapping("/admin/voucher/tambah")
    public String tambahVoucher(
            @RequestParam String namaMitra,
            @RequestParam String jenisVoucher,
            @RequestParam BigDecimal nilaiPotongan,
            @RequestParam LocalDate masaBerlaku,
            @RequestParam Integer batasPenggunaan,
            @RequestParam(required = false) String syaratKetentuan,
            @RequestParam Integer poinDibutuhkan,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

                if (!isAdmin(session)) {
                    return "redirect:/admin";
                }

        if (nilaiPotongan.compareTo(BigDecimal.ZERO) <= 0 ||
                batasPenggunaan <= 0 ||
                poinDibutuhkan <= 0 ||
                masaBerlaku == null ||
                namaMitra.isBlank() ||
                jenisVoucher.isBlank()) {

            redirectAttributes.addFlashAttribute(
                    "gagal", "Data voucher tidak valid.");

            return "redirect:/admin/voucher";
        }

        Voucher voucher = new Voucher();

        voucher.setNamaMitra(namaMitra);
        voucher.setJenisVoucher(jenisVoucher);
        voucher.setNilaiPotongan(nilaiPotongan);
        voucher.setMasaBerlaku(masaBerlaku);
        voucher.setBatasPenggunaan(batasPenggunaan);
        voucher.setSyaratKetentuan(syaratKetentuan);
        voucher.setPoinDibutuhkan(poinDibutuhkan);

        voucherRepository.save(voucher);

        redirectAttributes.addFlashAttribute(
                "sukses", "Voucher berhasil ditambahkan.");

        return "redirect:/admin/voucher";
    }

    // ==========================================
    // UPDATE VOUCHER
    // ==========================================

    @PostMapping("/admin/voucher/update")
    public String updateVoucher(
            @RequestParam Long idVoucher,
            @RequestParam String namaMitra,
            @RequestParam String jenisVoucher,
            @RequestParam BigDecimal nilaiPotongan,
            @RequestParam LocalDate masaBerlaku,
            @RequestParam Integer batasPenggunaan,
            @RequestParam(required = false) String syaratKetentuan,
            @RequestParam Integer poinDibutuhkan,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

                if (!isAdmin(session)) {
                    return "redirect:/admin";
                }

        if (nilaiPotongan.compareTo(BigDecimal.ZERO) <= 0 ||
                batasPenggunaan <= 0 ||
                poinDibutuhkan <= 0 ||
                masaBerlaku == null ||
                namaMitra.isBlank() ||
                jenisVoucher.isBlank()) {

            redirectAttributes.addFlashAttribute(
                    "gagal", "Data voucher tidak valid.");

            return "redirect:/admin/voucher";
        }

        Voucher voucher = voucherRepository.findById(idVoucher)
                .orElse(null);

        if (voucher == null) {
            redirectAttributes.addFlashAttribute(
                    "gagal", "Voucher tidak ditemukan.");

            return "redirect:/admin/voucher";
        }

        voucher.setNamaMitra(namaMitra);
        voucher.setJenisVoucher(jenisVoucher);
        voucher.setNilaiPotongan(nilaiPotongan);
        voucher.setMasaBerlaku(masaBerlaku);
        voucher.setBatasPenggunaan(batasPenggunaan);
        voucher.setSyaratKetentuan(syaratKetentuan);
        voucher.setPoinDibutuhkan(poinDibutuhkan);

        voucherRepository.save(voucher);

        redirectAttributes.addFlashAttribute(
                "sukses", "Voucher berhasil diperbarui.");

        return "redirect:/admin/voucher";
    }

    // ==========================================
    // HAPUS VOUCHER
    // ==========================================

    @PostMapping("/admin/voucher/hapus")
    public String hapusVoucher(
            @RequestParam Long idVoucher,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

                if (!isAdmin(session)) {
                    return "redirect:/admin";
                }

        Voucher voucher = voucherRepository.findById(idVoucher)
                .orElse(null);

        if (voucher == null) {
            redirectAttributes.addFlashAttribute(
                    "gagal", "Voucher tidak ditemukan.");

            return "redirect:/admin/voucher";
        }

        voucherRepository.delete(voucher);

        redirectAttributes.addFlashAttribute(
                "sukses", "Voucher berhasil dihapus.");

        return "redirect:/admin/voucher";
    }

       
    
}
