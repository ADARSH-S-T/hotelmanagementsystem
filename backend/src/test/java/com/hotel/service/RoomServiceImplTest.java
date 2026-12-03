package com.hotel.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.hotel.dto.RoomRequest;
import com.hotel.exception.BusinessException;
import com.hotel.model.Room;
import com.hotel.model.RoomStatus;
import com.hotel.model.RoomType;
import com.hotel.repository.RoomRepository;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

class RoomServiceImplTest {

    @Mock
    private RoomRepository roomRepository;

    private RoomServiceImpl roomService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        roomService = new RoomServiceImpl(roomRepository);
    }

    @Test
    void createRoom_ShouldThrow_WhenRoomNumberAlreadyExists() {
        RoomRequest request = new RoomRequest();
        request.setRoomNumber("A101");
        request.setType(RoomType.STANDARD);
        request.setPricePerNight(new BigDecimal("2200"));
        request.setCapacity(2);
        request.setStatus(RoomStatus.AVAILABLE);

        when(roomRepository.existsByRoomNumberIgnoreCase("A101")).thenReturn(true);

        assertThrows(BusinessException.class, () -> roomService.createRoom(request));
    }

    @Test
    void updateRoomStatus_ShouldUpdateStatus() {
        Room room = new Room();
        room.setRoomNumber("A101");
        room.setType(RoomType.STANDARD);
        room.setPricePerNight(new BigDecimal("2200"));
        room.setCapacity(2);
        room.setStatus(RoomStatus.AVAILABLE);

        when(roomRepository.findById(1L)).thenReturn(Optional.of(room));
        when(roomRepository.save(any(Room.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = roomService.updateRoomStatus(1L, RoomStatus.OCCUPIED);

        assertEquals(RoomStatus.OCCUPIED, response.getStatus());
        verify(roomRepository, times(1)).save(room);
    }
}
