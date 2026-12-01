package com.example.lemarikita.repository;

import com.example.lemarikita.model.Voucher;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;

public interface VoucherRepository extends JpaRepository<Voucher, Long> {
    List<Voucher> findByMasaBerlakuGreaterThanEqual(LocalDate tanggalSekarang);
}
