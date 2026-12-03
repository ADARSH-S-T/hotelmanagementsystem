package com.hotel.service;

import com.hotel.dto.RoomRequest;
import com.hotel.dto.RoomResponse;
import com.hotel.dto.RoomStatsResponse;
import com.hotel.model.RoomStatus;
import java.util.List;

public interface RoomService {
    List<RoomResponse> getAllRooms();
    RoomResponse getRoomById(Long id);
    RoomResponse createRoom(RoomRequest request);
    RoomResponse updateRoom(Long id, RoomRequest request);
    RoomResponse updateRoomStatus(Long id, RoomStatus status);
    void deleteRoom(Long id);
    RoomStatsResponse getRoomStats();
}
