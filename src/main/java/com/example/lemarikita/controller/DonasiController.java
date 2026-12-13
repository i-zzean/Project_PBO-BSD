
package com.example.lemarikita.controller;



import com.example.lemarikita.repository.DetailDonasiRepository;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.client.RestClient;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.example.lemarikita.model.Donasi;
import com.example.lemarikita.model.DetailDonasi;
import com.example.lemarikita.model.Pengiriman;
import com.example.lemarikita.model.PeranUser;
import com.example.lemarikita.model.Profil;
import com.example.lemarikita.model.Riwayat;
import com.example.lemarikita.model.User;
import com.example.lemarikita.model.VerifikasiPengemasan;
import com.example.lemarikita.repository.DonasiRepository;
import com.example.lemarikita.repository.UserRepository;
import com.example.lemarikita.services.FileStorageService;
import com.example.lemarikita.repository.PengirimanRepository;
import com.example.lemarikita.repository.RiwayatRepository;
import com.example.lemarikita.repository.VerifikasiPengemasanRepository;
import tools.jackson.databind.JsonNode;
import org.springframework.http.MediaType;
import java.math.BigDecimal;
import com.example.lemarikita.model.HasilVerifikasi;
import com.example.lemarikita.model.Profil;
import com.example.lemarikita.repository.ProfilRepository;
import org.springframework.web.bind.annotation.RequestBody;
import com.example.lemarikita.model.Donasi;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import java.time.LocalDateTime;
import org.springframework.transaction.annotation.Transactional;
import com.example.lemarikita.model.Riwayat;
import com.example.lemarikita.model.Pengiriman;
import com.example.lemarikita.repository.RiwayatRepository;


@Controller
public class DonasiController {

    private final DetailDonasiRepository detailDonasiRepository;
    private final DonasiRepository donasiRepository;
    private final UserRepository userRepository;
    private final PengirimanRepository pengirimanRepository;
    private final RestClient restClient;
    private final FileStorageService fileService;
    private final VerifikasiPengemasanRepository verifikasiPengemasanRepository;
    private final RiwayatRepository riwayatRepository;
    private final ProfilRepository profilRepository;

    @Value("${biteship.api.key}")
    private String apiKey;

    private static final String NAMA_PENERIMA = "Penerima LemariKita";
    private static final String TELEPON_PENERIMA = "080000000000";

    private static final String ALAMAT_PENERIMA = "Jl. Melati Raya No. 17, Kelurahan Babakan, Kecamatan Dramaga, Kabupaten Bogor, Jawa Barat";

    private static final String KODE_POS_PENERIMA = "16680";

    public DonasiController(
            DonasiRepository donasiRepository,
            UserRepository userRepository,
            PengirimanRepository pengirimanRepository,
            RestClient biteshipRestClient,
            FileStorageService fileService,
            VerifikasiPengemasanRepository verifikasiPengemasanRepository,
            RiwayatRepository riwayatRepository, 
            DetailDonasiRepository detailDonasiRepository, 
            ProfilRepository profilRepository) {

        this.donasiRepository = donasiRepository;
        this.userRepository = userRepository;
        this.pengirimanRepository = pengirimanRepository;
        this.restClient = biteshipRestClient;
        this.fileService = fileService;
        this.verifikasiPengemasanRepository = verifikasiPengemasanRepository;
        this.riwayatRepository = riwayatRepository;
        this.detailDonasiRepository = detailDonasiRepository;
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

    @GetMapping("/kategori")
    public String tampilkanKategori(HttpSession session) {

        if (!isDonatur(session)) {
            return "redirect:/login";
        }
        return "Kategori";
    }

    @GetMapping("/donasi")
    public String tampilkanDonasi(HttpSession session) {

        if (!isDonatur(session)) {
            return "redirect:/login";
        }

        return "Donasi";
    }

    @GetMapping("/riwayat/detail")
    public String tampilkanRiwayatDonasi(HttpSession session, @RequestParam("id") Long id, Model model) {

        if (!isDonatur(session)) {
            return "redirect:/login";
        }
        
        Donasi donasi = donasiRepository.findById(id).orElseThrow();
        model.addAttribute("daftarDetailDonasi", detailDonasiRepository.findByDonasiIdDonasi(id));
        model.addAttribute("pengiriman", donasi.getPengiriman());
        model.addAttribute("poinDonasi", donasi.getTotalPoinEstimasi());
        boolean donasiValid = donasi.getVerifikasiPengemasan() != null && donasi.getVerifikasiPengemasan().getHasilVerifikasi() == HasilVerifikasi.VALID;
        model.addAttribute("donasiValid", donasiValid);

        

        return "detail-donasi";
    }
    
    @GetMapping("/verifikasi-donasi")
    public String tampilkanVerifikasiAdmin(
            @RequestParam(defaultValue = "0") int page,
            HttpSession session,
            Model model) {

        if (!isAdmin(session)) {
                    return "redirect:/admin";
        }

        // Ambil 5 donasi per halaman
        Page<Donasi> donasiPage = donasiRepository.findAll(
                PageRequest.of(Math.max(page, 0), 5)
        );

        // Validasi halaman
        if (donasiPage.getTotalPages() > 0
                && page >= donasiPage.getTotalPages()) {
            return "redirect:/verifikasi-donasi?page=0";
        }

        model.addAttribute("totalDonasi", donasiRepository.count());
        model.addAttribute("daftarDonasi", donasiPage.getContent());
        model.addAttribute("donasiPage", donasiPage);

        return "verifikasiDonasi";
    }

    
    @PostMapping("/admin/verifikasi/simpan")
    @Transactional
    public String simpanVerifikasi(
            HttpSession session,
            @RequestParam("hasilVerifikasi") String verifikasi,
            @RequestParam("idDonasi") Long id) {
    
        if (!isAdmin(session)) {
            return "redirect:/admin";
        }
    
        Long idAdmin = (Long) session.getAttribute("Login");
    
        Donasi donasi = donasiRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Donasi tidak ditemukan"));
    
        VerifikasiPengemasan verifikasiPengemasan =
                donasi.getVerifikasiPengemasan();
    
        if (verifikasiPengemasan == null) {
            throw new RuntimeException("Data verifikasi tidak ditemukan");
        }
    
        HasilVerifikasi hasil = HasilVerifikasi.valueOf(verifikasi);
    
        verifikasiPengemasan.setHasilVerifikasi(hasil);
    
        User user = userRepository.findById(idAdmin).orElseThrow();
    
        verifikasiPengemasan.setAdmin(user);
    
        verifikasiPengemasanRepository.save(verifikasiPengemasan);
    
        // Tambahkan riwayat
        Pengiriman pengiriman = donasi.getPengiriman();
    
        if (pengiriman != null) {
            Riwayat riwayat = new Riwayat();
    
            riwayat.setPengiriman(pengiriman);
            riwayat.setTanggal(LocalDateTime.now());
    
            if (hasil == HasilVerifikasi.VALID) {
                riwayat.setStatus("PENGEMASAN DISETUJUI");
                riwayat.setKeterangan("Pengemasan donasi telah berhasil diverifikasi oleh admin.");
            } else {
                riwayat.setStatus("PENGEMASAN DITOLAK");
                riwayat.setKeterangan("Pengemasan donasi ditolak oleh admin. Silakan periksa kembali pengemasan donasi.");
            }
    
            riwayatRepository.save(riwayat);
        }
    
        return "redirect:/verifikasi-donasi";
    }

    @PostMapping("/donasi/simpan")
    public String simpanDonasi(
            @ModelAttribute Donasi donasi,
            @ModelAttribute VerifikasiPengemasan VerifikasiPengemasan,
            @ModelAttribute Riwayat Riwayat,

            HttpSession session,
            @RequestParam("fotoPengemasan") MultipartFile foto,
            @RequestParam("namaPengirim") String namaPengirim,
            @RequestParam("teleponPengirim") String teleponPengirim,
            @RequestParam("jenisLayanan") String jenisLayanan,
            RedirectAttributes redirect) {

        try {

            // 1. Ambil ID User dari session
            Long idUser = (Long) session.getAttribute("Login");

            if (!isDonatur(session)) {
                return "redirect:/login";
            }

            // 2. Cari User berdasarkan ID
            User user = userRepository.findById(idUser)
                    .orElseThrow(() ->
                            new RuntimeException("User tidak ditemukan"));

            donasi.setUser(user);

            // 3. Hubungkan DetailDonasi dengan Donasi
            if (donasi.getDaftarDetail() == null ||
                    donasi.getDaftarDetail().isEmpty()) {
                throw new RuntimeException("Detail donasi belum diisi");
            }

            for (DetailDonasi detail : donasi.getDaftarDetail()) {
                detail.setDonasi(donasi);
                detail.hitungSubtotalBerat();
            }


            // 4. Hubungkan Pengiriman dengan Donasi
            Pengiriman pengiriman = donasi.getPengiriman();
            // Atur penerima secara static
            pengiriman.setAlamatPenerima(ALAMAT_PENERIMA);
            pengiriman.setKodePosPenerima(KODE_POS_PENERIMA);

            if (pengiriman == null) {
                throw new RuntimeException("Data pengiriman belum diisi");
            }

            pengiriman.setDonasi(donasi);

            // 5. Hitung total berat dan poin
            donasi.hitungUlangTotal();

            // 6. Simpan Donasi terlebih dahulu
            donasiRepository.save(donasi);

            if (foto.isEmpty()) {
                throw new IOException("Foto pengemasan wajib diunggah!");
            }

            VerifikasiPengemasan.setDonasi(donasi);
            String path = fileService.simpanFoto(foto, user.getNama());
            VerifikasiPengemasan.setFotoKemasan(path);
            verifikasiPengemasanRepository.save(VerifikasiPengemasan);

            // 1. Buat daftar barang
            List<Map<String, Object>> items = new ArrayList<>();

            for (DetailDonasi detail : donasi.getDaftarDetail()) {

                Map<String, Object> item = new HashMap<>();

                item.put("name", detail.getJenisPakaian().name());
                item.put("category", "fashion");

                // Ganti dengan nilai barang sebenarnya dalam rupiah
                item.put("value", 1000);

                // Jumlah barang
                item.put("quantity", detail.getJumlah());

                // Berat satu barang dalam gram
                item.put(
                    "weight",
                    detail.getJenisPakaian().getBeratSatuanGram()
                );

                items.add(item);
            }

            // 2. Validasi items
            if (items.isEmpty()) {
                throw new RuntimeException("Daftar barang kosong");
            }

            // 3. Buat request
            Map<String, Object> request = new HashMap<>();

            // Asal pengiriman
            request.put("origin_contact_name", namaPengirim);
            request.put("origin_contact_phone", teleponPengirim);
            request.put("origin_address", pengiriman.getAlamatPengirim());
            request.put(
                "origin_postal_code",
                Integer.parseInt(pengiriman.getKodePosPengirim())
            );


            // Tujuan pengiriman
            // Tujuan pengiriman (STATIC)
            request.put("destination_contact_name", NAMA_PENERIMA);
            request.put("destination_contact_phone", TELEPON_PENERIMA);
            request.put("destination_address", pengiriman.getAlamatPenerima());

            request.put(
                "destination_postal_code",
                Integer.parseInt(pengiriman.getKodePosPenerima())
            );
            // Kurir
            request.put("courier_company", pengiriman.getKodeKurir());
            request.put("courier_type", jenisLayanan);

            // Tipe pengiriman
            request.put("delivery_type", "now");

            // Referensi internal
            request.put(
                "reference_id",
                "LEMARIKITA-" + java.util.UUID.randomUUID()
            );

            // Daftar barang
            request.put("items", items);

            // 4. Kirim request
            JsonNode response = restClient.post()
                    .uri("/v1/orders")
                    .header("Authorization", apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(JsonNode.class);

            // 5. Periksa respons
            if (response == null ||
                    !response.path("success").asBoolean(false)) {
                throw new RuntimeException(
                    "Biteship gagal: " + response
                );
            }

            // 6. Ambil respons
            String orderId = response.path("id").asText(null);

            String noResi = response
                    .path("courier")
                    .path("waybill_id")
                    .asText(null);

            BigDecimal ongkosKirim = response.hasNonNull("price")
                    ? response.get("price").decimalValue()
                    : null;

            // 7. Simpan ke database
            pengiriman.setBiteshipOrderId(orderId);
            pengiriman.setNoResi(noResi);
            pengiriman.setOngkosKirim(ongkosKirim);

            pengirimanRepository.save(pengiriman);

            Riwayat.setPengiriman(pengiriman);
            Riwayat.setStatus("ORDER_CREATED");
            Riwayat.setKeterangan("Pesanan penjemputan berhasil dibuat di Biteship");
            riwayatRepository.save(Riwayat);

            Profil profil = user.getProfil();

            if (profil == null) {
                throw new RuntimeException("Profil pengguna tidak ditemukan");
            }

            profil.tambahPoin(donasi.getTotalPoinEstimasi());

            profilRepository.save(profil);

            redirect.addFlashAttribute(
                "sukses",
                "Berhasil menyimpan donasi"
        );


        } catch (Exception e) {

            redirect.addFlashAttribute(
                    "gagal",
                    "Gagal menyimpan donasi: " + e.getMessage()
            );

        }

        return "redirect:/donasi";
    }
}
