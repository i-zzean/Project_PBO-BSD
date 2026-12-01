package com.example.lemarikita.repository;

import com.example.lemarikita.model.Donasi;
import com.example.lemarikita.model.StatusDonasi;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface DonasiRepository extends JpaRepository<Donasi, Long> {

    // Riwayat donasi berdasarkan user
    List<Donasi> findByUserIdUserOrderByTanggalDesc(Long idUser);

    // Filter donasi berdasarkan status
    List<Donasi> findByStatus(StatusDonasi status);

    // Mengambil seluruh donasi beserta relasinya
    @EntityGraph(attributePaths = {
        "user",
        "daftarDetail",
        "pengiriman",
        "verifikasiPengemasan"
    })
    @Query("SELECT d FROM Donasi d ORDER BY d.tanggal DESC")
    List<Donasi> findAllWithRelations();

    // Mengambil satu donasi beserta relasinya
    @EntityGraph(attributePaths = {
        "user",
        "daftarDetail",
        "pengiriman",
        "verifikasiPengemasan"
    })
    @Query("SELECT d FROM Donasi d WHERE d.idDonasi = :id")
    Optional<Donasi> findWithRelationsById(@Param("id") Long id);
}