package com.example.lemarikita.controller;

import java.io.IOException;
import org.springframework.stereotype.Controller;

import com.example.lemarikita.model.Profil;
import com.example.lemarikita.model.User;
import com.example.lemarikita.repository.ProfilRepository;
import com.example.lemarikita.repository.UserRepository;

import jakarta.servlet.http.HttpSession;
import org.springframework.ui.Model;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.bind.annotation.RequestBody;

import com.example.lemarikita.model.PeranUser;


@Controller 
public class UserController {
    
    private final UserRepository userRepository;
    private final ProfilRepository profilRepository;    
    
    
    public UserController(UserRepository userRepository, ProfilRepository profilRepository){
        this.userRepository = userRepository;
        this.profilRepository = profilRepository;
    }

    @GetMapping("/")
    public String TampilkanRegister() {
        return "register";
    }

    @GetMapping("/login")
    public String TampilkanLogin() {
        return "login";
    }
    
    @GetMapping("/beranda")
    public String tampilkanBeranda(HttpSession session, Model model ) {
        Long idUser = (Long) session.getAttribute("Login"); 

        if (session.getAttribute("Login") == null) {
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

        if (session.getAttribute("Login") == null) {
            return "redirect:/login";
        }

        User user = userRepository.findById(idUser).orElseThrow();
        model.addAttribute("user", user);
        model.addAttribute("profil", user.getProfil());
        model.addAttribute("jumlahDonasi", user.getDaftarDonasi().size());
        return "profil";
    }


    @GetMapping("/leaderboard")
    public String tampilkanLeaderboard(HttpSession session, Model model ) {
        Long idUser = (Long) session.getAttribute("Login"); 

        if (session.getAttribute("Login") == null) {
            return "redirect:/login";
        }

        User user = userRepository.findById(idUser).orElseThrow();
        model.addAttribute("user", user);
        model.addAttribute("profil", user.getProfil());
        model.addAttribute("peringkatUser", profilRepository.findTop10ByOrderByTotalPoinDesc());
        model.addAttribute("top3User", profilRepository.findTop3ByOrderByTotalPoinDesc());
        model.addAttribute("idUserLogin", idUser);
        return "Leaderboard";
    }

    @GetMapping("/riwayat")
    public String tampilkanRiwayat(HttpSession session, Model model ) {
        Long idUser = (Long) session.getAttribute("Login"); 

        if (session.getAttribute("Login") == null) {
            return "redirect:/login";
        }

        User user = userRepository.findById(idUser).orElseThrow();
        model.addAttribute("user", user);
        model.addAttribute("profil", user.getProfil());
        model.addAttribute("jumlahDonasi", user.getDaftarDonasi().size());
        model.addAttribute("daftarDonasi", user.getDaftarDonasi());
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
                if (user.getPassword().equals(password)){
                    session.setAttribute("Login", user.getIdUser());
                    return "redirect:/beranda";
                } else {
                    throw new IOException("Password atau username salah!");
                }
                
            } 
            else if (profilRepository.existsByUsername(username)){
                Profil user = profilRepository.findByUsername(username);
                if (user.getUser().getPassword().equals(password)){
                    session.setAttribute("Login", user.getUser().getIdUser());
                    return "redirect:/beranda";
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

        if (session.getAttribute("Login") == null) {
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
    

    @GetMapping("/admin")
    public String tampilkanLoginAdmin() {
        return "adminLogin";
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
