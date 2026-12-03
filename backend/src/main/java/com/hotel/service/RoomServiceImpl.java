package com.hotel.service;

import com.hotel.dto.RoomRequest;
import com.hotel.dto.RoomResponse;
import com.hotel.dto.RoomStatsResponse;
import com.hotel.exception.BusinessException;
import com.hotel.exception.ResourceNotFoundException;
import com.hotel.model.Room;
import com.hotel.model.RoomStatus;
import com.hotel.repository.RoomRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class RoomServiceImpl implements RoomService {

    private final RoomRepository roomRepository;

    public RoomServiceImpl(RoomRepository roomRepository) {
        this.roomRepository = roomRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<RoomResponse> getAllRooms() {
        return roomRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public RoomResponse getRoomById(Long id) {
        Room room = findRoomOrThrow(id);
        return toResponse(room);
    }

    @Override
    public RoomResponse createRoom(RoomRequest request) {
        validateUniqueRoomNumberOnCreate(request.getRoomNumber());
        Room room = new Room();
        mapRequestToRoom(room, request);
        Room saved = roomRepository.save(room);
        return toResponse(saved);
    }

    @Override
    public RoomResponse updateRoom(Long id, RoomRequest request) {
        Room existing = findRoomOrThrow(id);
        validateUniqueRoomNumberOnUpdate(request.getRoomNumber(), id);
        mapRequestToRoom(existing, request);
        Room saved = roomRepository.save(existing);
        return toResponse(saved);
    }

    @Override
    public RoomResponse updateRoomStatus(Long id, RoomStatus status) {
        Room existing = findRoomOrThrow(id);
        existing.setStatus(status);
        return toResponse(roomRepository.save(existing));
    }

    @Override
    public void deleteRoom(Long id) {
        Room room = findRoomOrThrow(id);
        roomRepository.delete(room);
    }

    @Override
    @Transactional(readOnly = true)
    public RoomStatsResponse getRoomStats() {
        RoomStatsResponse stats = new RoomStatsResponse();
        stats.setTotalRooms(roomRepository.count());
        stats.setAvailableRooms(roomRepository.countByStatus(RoomStatus.AVAILABLE));
        stats.setOccupiedRooms(roomRepository.countByStatus(RoomStatus.OCCUPIED));
        stats.setMaintenanceRooms(roomRepository.countByStatus(RoomStatus.MAINTENANCE));
        return stats;
    }

    private Room findRoomOrThrow(Long id) {
        return roomRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Room not found for id: " + id));
    }

    private void validateUniqueRoomNumberOnCreate(String roomNumber) {
        if (roomRepository.existsByRoomNumberIgnoreCase(roomNumber)) {
            throw new BusinessException("Room number already exists: " + roomNumber);
        }
    }

    private void validateUniqueRoomNumberOnUpdate(String roomNumber, Long id) {
        if (roomRepository.existsByRoomNumberIgnoreCaseAndIdNot(roomNumber, id)) {
            throw new BusinessException("Room number already exists: " + roomNumber);
        }
    }

    private void mapRequestToRoom(Room room, RoomRequest request) {
        room.setRoomNumber(request.getRoomNumber().trim().toUpperCase());
        room.setType(request.getType());
        room.setPricePerNight(request.getPricePerNight());
        room.setCapacity(request.getCapacity());
        room.setStatus(request.getStatus());
        room.setDescription(request.getDescription());
        room.setImageUrl(request.getImageUrl());
    }

    private RoomResponse toResponse(Room room) {
        RoomResponse response = new RoomResponse();
        response.setId(room.getId());
        response.setRoomNumber(room.getRoomNumber());
        response.setType(room.getType());
        response.setPricePerNight(room.getPricePerNight());
        response.setCapacity(room.getCapacity());
        response.setStatus(room.getStatus());
        response.setDescription(room.getDescription());
        response.setImageUrl(room.getImageUrl());
        response.setCreatedAt(room.getCreatedAt());
        response.setUpdatedAt(room.getUpdatedAt());
        return response;
    }
}
