package com.hotel.controller;

import com.hotel.dto.RoomRequest;
import com.hotel.dto.RoomResponse;
import com.hotel.dto.RoomStatsResponse;
import com.hotel.dto.RoomStatusUpdateRequest;
import com.hotel.service.AuthService;
import com.hotel.service.RoomService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestHeader;

@RestController
@RequestMapping("/api/rooms")
@CrossOrigin(origins = "*")
public class RoomController {

    private final RoomService roomService;
    private final AuthService authService;

    public RoomController(RoomService roomService, AuthService authService) {
        this.roomService = roomService;
        this.authService = authService;
    }

    @GetMapping
    public List<RoomResponse> getAll(@RequestHeader("Authorization") String authorization) {
        authService.requireAuth(authorization);
        return roomService.getAllRooms();
    }

    @GetMapping("/{id}")
    public RoomResponse getById(@PathVariable Long id, @RequestHeader("Authorization") String authorization) {
        authService.requireAuth(authorization);
        return roomService.getRoomById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RoomResponse add(
        @Valid @RequestBody RoomRequest request,
        @RequestHeader("Authorization") String authorization
    ) {
        authService.requireAdmin(authorization);
        return roomService.createRoom(request);
    }

    @PutMapping("/{id}")
    public RoomResponse update(
        @PathVariable Long id,
        @Valid @RequestBody RoomRequest request,
        @RequestHeader("Authorization") String authorization
    ) {
        authService.requireAdmin(authorization);
        return roomService.updateRoom(id, request);
    }

    @PatchMapping("/{id}/status")
    public RoomResponse updateStatus(
        @PathVariable Long id,
        @Valid @RequestBody RoomStatusUpdateRequest request,
        @RequestHeader("Authorization") String authorization
    ) {
        authService.requireAdmin(authorization);
        return roomService.updateRoomStatus(id, request.getStatus());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, @RequestHeader("Authorization") String authorization) {
        authService.requireAdmin(authorization);
        roomService.deleteRoom(id);
    }

    @GetMapping("/stats")
    public RoomStatsResponse stats(@RequestHeader("Authorization") String authorization) {
        authService.requireAuth(authorization);
        return roomService.getRoomStats();
    }
}
