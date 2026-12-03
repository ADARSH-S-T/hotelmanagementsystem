package com.hotel.dto;

import com.hotel.model.RoomStatus;
import jakarta.validation.constraints.NotNull;

public class RoomStatusUpdateRequest {
    @NotNull(message = "Status is required")
    private RoomStatus status;

    public RoomStatus getStatus() {
        return status;
    }

    public void setStatus(RoomStatus status) {
        this.status = status;
    }
}
