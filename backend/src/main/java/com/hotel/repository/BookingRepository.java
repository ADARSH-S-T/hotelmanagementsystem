package com.hotel.repository;

import com.hotel.model.Booking;
import com.hotel.model.BookingStatus;
import java.util.Optional;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BookingRepository extends JpaRepository<Booking, Long> {
    long countByStatus(BookingStatus status);
    long countByCheckInDate(java.time.LocalDate checkInDate);
    long countByActualCheckOutDate(java.time.LocalDate actualCheckOutDate);
    List<Booking> findAllByOrderByCreatedAtDesc();
    List<Booking> findByUserIdOrderByCreatedAtDesc(Long userId);
    Optional<Booking> findByIdAndUserId(Long id, Long userId);
}
