package com.example.lemarikita.repository;

import com.example.lemarikita.model.Donasi;
import com.example.lemarikita.model.JenisReward;
import com.example.lemarikita.model.Reward;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface RewardRepository extends JpaRepository<Reward, Long> {
    List<Reward> findByUserIdUserOrderByTanggalDesc(Long idUser);

    // Mencegah pemberian poin ganda jika webhook Biteship terkirim lebih dari sekali
    boolean existsByDonasiAndJenisReward(Donasi donasi, JenisReward jenisReward);
}
