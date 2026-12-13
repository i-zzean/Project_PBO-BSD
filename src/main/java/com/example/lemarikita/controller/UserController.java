package com.example.lemarikita.controller;

import java.io.IOException;
import java.util.ArrayList;

import org.springframework.stereotype.Controller;

import com.example.lemarikita.model.Profil;
import com.example.lemarikita.model.User;
import com.example.lemarikita.repository.ProfilRepository;
import com.example.lemarikita.repository.RiwayatRepository;
import com.example.lemarikita.repository.UserRepository;

import jakarta.servlet.http.HttpSession;
import org.springframework.ui.Model;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.bind.annotation.RequestBody;

import com.example.lemarikita.model.Donasi;
import com.example.lemarikita.model.PeranUser;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.ArrayList;
import java.util.List;

import com.example.lemarikita.model.Donasi;

import org.springframework.data.domain.PageImpl;




@Controller 
public class UserController {

    @Autowired
    private RiwayatRepository riwayatRepository;
    private final UserRepository userRepository;
    private final ProfilRepository profilRepository;    
    
    
    public UserController(UserRepository userRepository, ProfilRepository profilRepository){
        this.userRepository = userRepository;
        this.profilRepository = profilRepository;
    }

    private boolean isDonatur(HttpSession session) {
        return session.getAttribute("Login") != null
                && PeranUser.DONATUR.equals(session.getAttribute("Peran"));
    }
    
    private boolean isAdmin(HttpSession session) {
        return session.getAttribute("Login") != null
                && PeranUser.ADMIN.equals(session.getAttribute("Peran"));
    }

    @GetMapping("/")
    public String TampilkanRegister() {
        return "register";
    }

    @GetMapping("/login")
    public String TampilkanLogin() {
        return "login";
    }
    
    @GetMapping("/home")
    public String tampilkanBeranda(HttpSession session, Model model ) {
        Long idUser = (Long) session.getAttribute("Login"); 

        if (!isDonatur(session)) {
            return "redirect:/login";
        }

        User user = userRepository.findById(idUser).orElseThrow();
        model.addAttribute("user", user);
        model.addAttribute("profil", user.getProfil());
        return "beranda";
    }

    @GetMapping("/profil")
    public String tampilkanProfil(HttpSession session, Model model ) {
        Long idUser = (Long) session.getAttribute("Login"); 

        if (!isDonatur(session)) {
            return "redirect:/login";
        }

        User user = userRepository.findById(idUser).orElseThrow();
        model.addAttribute("user", user);
        model.addAttribute("profil", user.getProfil());
        model.addAttribute("jumlahDonasi", user.getDaftarDonasi().size());
        return "profil";
    }


    @GetMapping("/leaderboard")
    public String tampilkanLeaderboard(
            @RequestParam(defaultValue = "0") int page,
            HttpSession session,
            Model model) {
    
        Long idUser = (Long) session.getAttribute("Login");
    
        if (idUser == null) {
            return "redirect:/login";
        }
    
        User user = userRepository.findById(idUser).orElseThrow();
    
        Page<Profil> peringkatPage = profilRepository
                .findAllByOrderByTotalPoinDesc(
                        PageRequest.of(Math.max(page, 0), 5)
                );
    
        // Validasi halaman
        if (peringkatPage.getTotalPages() > 0
                && page >= peringkatPage.getTotalPages()) {
            return "redirect:/leaderboard?page=0";
        }
    
        model.addAttribute("user", user);
        model.addAttribute("profil", user.getProfil());
        model.addAttribute("peringkatUser", peringkatPage.getContent());
        model.addAttribute("peringkatPage", peringkatPage);
        model.addAttribute("top3User",
                profilRepository.findTop3ByOrderByTotalPoinDesc());
        model.addAttribute("idUserLogin", idUser);
    
        return "Leaderboard";
    }

    @GetMapping("/riwayat")
    public String tampilkanRiwayat(
        @RequestParam(defaultValue = "0") int page,
        HttpSession session,
        Model model) {

    Long idUser = (Long) session.getAttribute("Login");

    if (!isDonatur(session)) {
        return "redirect:/login";
    }

    User user = userRepository.findById(idUser).orElseThrow();

    // Ambil seluruh donasi milik user
    List<Donasi> semuaDonasi = new ArrayList<>(user.getDaftarDonasi());

    // Pengaturan pagination
    int ukuranHalaman = 5;
    int halaman = Math.max(page, 0);

    int totalDonasi = semuaDonasi.size();
    int totalHalaman = (int) Math.ceil((double) totalDonasi / ukuranHalaman);

    // Validasi halaman
    if (totalHalaman > 0 && halaman >= totalHalaman) {
        return "redirect:/riwayat?page=0";
    }

    // Tentukan batas data yang ditampilkan
    int awal = halaman * ukuranHalaman;
    int akhir = Math.min(awal + ukuranHalaman, totalDonasi);

    List<Donasi> donasiHalaman = semuaDonasi.subList(awal, akhir);

    // Buat objek pagination
    Page<Donasi> donasiPage = new PageImpl<>(
            donasiHalaman,
            PageRequest.of(halaman, ukuranHalaman),
            totalDonasi
    );

    model.addAttribute("user", user);
    model.addAttribute("profil", user.getProfil());
    model.addAttribute("jumlahDonasi", totalDonasi);
    model.addAttribute("daftarDonasi", donasiPage.getContent());
    model.addAttribute("donasiPage", donasiPage);

    return "Riwayat";
    }

    @PostMapping("/logout")
    public String logout(HttpSession session) {

        session.invalidate();

        return "redirect:/login";
    }


    @PostMapping("/buat/akun")
    public String simpanRegister(@ModelAttribute User User,  
        RedirectAttributes redirect, 
        @RequestParam String confirmPassword
    ) {
        try {
            
            if(User.getNama() == null || User.getNama().isBlank() || User.getNama().isEmpty()) {
                throw new IOException("Nama wajib diisi!");
            } 
            else if(User.getEmail() == null || User.getEmail().isBlank() || User.getEmail().isEmpty()) {
                throw new IOException("Email wajib diisi!");
            } 
            else if(User.getNoTelp() == null || User.getNoTelp().isBlank() || User.getNoTelp().isEmpty()) {
                throw new IOException("Nomor telepon wajib diisi!");
            }
            else if(User.getPassword() == null || User.getPassword().isBlank() || User.getPassword().isEmpty()) {
                throw new IOException("Password wajib diisi!");
            }
            else if(User.getProfil().getUsername() == null || User.getProfil().getUsername().isBlank() || User.getProfil().getUsername().isEmpty()) {
                throw new IOException("Username wajib diisi!");
            }            
            else if(!User.getPassword().equals(confirmPassword)) {
                throw new IOException("Password dan Konfirmasi Password tidak sama!");
            } 

            User.getProfil().setUser(User);
            userRepository.save(User);
            redirect.addFlashAttribute(
                    "sukses", "Akun berhasil di buat");

        } catch (Exception e) {

            redirect.addFlashAttribute(
                    "gagal", "Gagal membuat akun :  " + e.getMessage());
            
            return "redirect:/";
        }

        return "redirect:/login";
    }

    @PostMapping("/masuk")
    public String postMethodName(
        @RequestParam String username, 
        @RequestParam String password,
        RedirectAttributes redirect,
        HttpSession session) {


        try {
            if (userRepository.existsByEmail(username)) {
                User user = userRepository.findByEmail(username);
                if (user.getPassword().equals(password) && PeranUser.DONATUR.equals(user.getPeran())) {
            
                    session.setAttribute("Login", user.getIdUser());
                    session.setAttribute("Peran", user.getPeran());
            
                    return "redirect:/home";
                } else {
                    throw new IOException("Password atau username salah!");
                }
                
            } 
            else if (profilRepository.existsByUsername(username)){
                Profil user = profilRepository.findByUsername(username);
                if (user.getUser().getPassword().equals(password) && PeranUser.DONATUR.equals(user.getUser().getPeran())) {
            
                    session.setAttribute("Login", user.getUser().getIdUser());
                    session.setAttribute("Peran", user.getUser().getPeran());
                
                    return "redirect:/home";
                } else {
                    throw new IOException("Password atau username salah!");
                }
            }

            else {
                throw new IOException("Password atau username salah!");
            }
        } catch (Exception e) {
                redirect.addFlashAttribute(
                "gagal", e.getMessage());
        }

        return "redirect:/login";
    }
    
    @PostMapping("/profil/update")
    public String editProfil(     
        @RequestParam String username,
        @RequestParam String noTelp,
        @RequestParam String email,
        RedirectAttributes redirect,
        HttpSession session) {

        Long idUser = (Long) session.getAttribute("Login"); 

        if (!isDonatur(session)) {
            return "redirect:/login";
        }
        
        try {
            if (username.isBlank() || username.isEmpty() || noTelp.isBlank() || noTelp.isEmpty() || email.isBlank() || email.isEmpty()){
                throw new IOException("Data ada yang kosong");
            }

            User user = userRepository.findById(idUser).orElseThrow();
            Profil profil = profilRepository.findByUserIdUser(idUser).orElseThrow();
            user.setEmail(email);
            user.setNoTelp(noTelp);
            profil.setUsername(username);
            userRepository.save(user);
            profilRepository.save(profil);
            redirect.addFlashAttribute(
                "sukses", "Data berhasil diubah");

        } catch (Exception e) {
            redirect.addFlashAttribute(
                "gagal", e.getMessage());
        }

        return "redirect:/profil";
    }
    

    @GetMapping("/admin-masuk")
    public String tampilkanLoginAdmin() {
        return "AdminLogin";
    }
    
    @PostMapping("/admin/masuk")
    public String adminMasuk(
        @RequestParam String username, 
        @RequestParam String password,
        RedirectAttributes redirect,
        HttpSession session) {


        try {
            if (userRepository.existsByEmail(username)) {
                User user = userRepository.findByEmail(username);
                if (user.getPassword().equals(password) && user.getPeran() == PeranUser.ADMIN){
                    session.setAttribute("Login", user.getIdUser());
                    session.setAttribute("Peran", user.getPeran());
                    return "redirect:/verifikasi-donasi";
                } else {
                    throw new IOException("Password atau username salah!");
                }
                
            } 
            else if (profilRepository.existsByUsername(username)){
                Profil user = profilRepository.findByUsername(username);
                if (user.getUser().getPassword().equals(password) && user.getUser().getPeran() == PeranUser.ADMIN ){
                    session.setAttribute("Login", user.getUser().getIdUser());
                    session.setAttribute("Peran", user.getUser().getPeran());
                    return "redirect:/verifikasi-donasi";
                } else {
                    throw new IOException("Password atau username salah!");
                }
            }

            else {
                throw new IOException("Password atau username salah!");
            }
        } catch (Exception e) {
                redirect.addFlashAttribute(
                "gagal", e.getMessage());
        }

        return "redirect:/admin";
    }

}
