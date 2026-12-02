package com.example.wbkctdkjtdkj.repository;

import com.example.wbkctdkjtdkj.entity.PickBooking;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface PickBookingRepository extends JpaRepository<PickBooking, Long> {

    List<PickBooking> findAllByOrderByVisitDateAscSlotAscCreatedAtAsc();

    List<PickBooking> findByUserIdOrderByVisitDateDescCreatedAtDesc(Long userId);

    List<PickBooking> findByVisitDateBetweenOrderByVisitDateAscSlotAsc(LocalDate start, LocalDate end);

    List<PickBooking> findByVisitDateBetweenAndStatusOrderByVisitDateAscSlotAsc(
            LocalDate start, LocalDate end, String status);

    List<PickBooking> findByVisitDateAndSlotAndStatus(LocalDate visitDate, String slot, String status);

    List<PickBooking> findByVisitDateAndStatus(LocalDate visitDate, String status);

    boolean existsByUserIdAndVisitDateAndStatus(Long userId, LocalDate visitDate, String status);
}
