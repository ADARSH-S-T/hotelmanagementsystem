package com.hotel.repository;

import com.hotel.model.RoomStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import com.hotel.model.Room;

public interface RoomRepository extends JpaRepository<Room, Long> {
    boolean existsByRoomNumberIgnoreCase(String roomNumber);
    boolean existsByRoomNumberIgnoreCaseAndIdNot(String roomNumber, Long id);
    long countByStatus(RoomStatus status);
}
