package com.example.lemarikita.services;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.text.Normalizer;
import java.util.Locale;

@Service
public class FileStorageService {

    // Folder penyimpanan foto
    private final Path folder = Paths.get("images")
            .toAbsolutePath().normalize();

    // Menyimpan foto
    public String simpanFoto(
            MultipartFile file, String nama) throws IOException {

        if (file == null || file.isEmpty()) {
            return null;
        }

        // Validasi tipe file
        String contentType = file.getContentType();

        if (contentType == null ||
            !contentType.startsWith("image/")) {
            throw new IOException("File harus berupa gambar!");
        }

        // Membuat folder jika belum tersedia
        Files.createDirectories(folder);

        // Mengambil ekstensi file
        String originalName = file.getOriginalFilename();

        String extension = "";

        if (originalName != null && originalName.contains(".")) {
            extension = originalName.substring(
                    originalName.lastIndexOf(".")).toLowerCase(Locale.ROOT);
        }

        if (!extension.matches("\\.(jpg|jpeg|png|webp|gif)")) {
            throw new IOException("Format foto tidak didukung!");
        }

        // Format tanggal dan waktu
        String waktu = LocalDateTime.now().format(
                DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss_SSS"));

        // Membersihkan nama pemain
        String namaAman = Normalizer.normalize(
                nama, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .replaceAll("[^a-zA-Z0-9_-]", "_");

        // Membuat nama file
        String namaFile = waktu + "_" + namaAman + extension;

        // Menyimpan file ke folder images
        Path tujuan = folder.resolve(namaFile).normalize();

        if (!tujuan.startsWith(folder)) {
            throw new IOException("Nama file tidak valid!");
        }

        Files.copy(file.getInputStream(), tujuan,
                StandardCopyOption.REPLACE_EXISTING);

        // Mengembalikan path untuk disimpan ke database
        return "/images/" + namaFile;
    }

    // Menghapus foto lama
    public void hapusFoto(String pathFoto) throws IOException {

        if (pathFoto == null || pathFoto.isBlank()) {
            return;
        }

        String namaFile = Paths.get(pathFoto).getFileName().toString();

        Path file = folder.resolve(namaFile).normalize();

        if (file.startsWith(folder)) {
            Files.deleteIfExists(file);
        }
    }
}
