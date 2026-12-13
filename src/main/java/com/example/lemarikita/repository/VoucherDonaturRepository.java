package com.example.lemarikita.repository;

import com.example.lemarikita.model.StatusVoucher;
import com.example.lemarikita.model.Voucher;
import com.example.lemarikita.model.VoucherDonatur;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import com.example.lemarikita.model.User;

public interface VoucherDonaturRepository extends JpaRepository<VoucherDonatur, Long> {
    List<VoucherDonatur> findByUserIdUserOrderByTanggalPenukaranDesc(Long idUser);
    List<VoucherDonatur> findByUserIdUserAndStatusPenggunaan(Long idUser, StatusVoucher status);
    Optional<VoucherDonatur> findByKodeVoucher(String kodeVoucher);
    long countByVoucher(Voucher voucher);

    boolean existsByUserAndVoucherAndStatusPenggunaan(
        User user,
        Voucher voucher,
        StatusVoucher statusPenggunaan
    );

    

}

