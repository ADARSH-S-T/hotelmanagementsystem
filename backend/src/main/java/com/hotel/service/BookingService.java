package com.hotel.service;

import com.hotel.dto.BookingResponse;
import com.hotel.dto.CheckInRequest;
import com.hotel.dto.CheckOutRequest;
import com.hotel.dto.DashboardResponse;
import com.hotel.dto.ReceiptResponse;
import java.util.List;

public interface BookingService {
    BookingResponse checkIn(CheckInRequest request, AuthContext authContext);
    BookingResponse checkOut(Long bookingId, CheckOutRequest request, AuthContext authContext);
    List<BookingResponse> getAllBookings();
    List<BookingResponse> getMyBookings(Long userId);
    DashboardResponse getDashboard();
    ReceiptResponse getReceipt(Long bookingId, AuthContext authContext);
}
