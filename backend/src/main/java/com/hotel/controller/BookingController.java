package com.hotel.controller;

import com.hotel.dto.BookingResponse;
import com.hotel.dto.CheckInRequest;
import com.hotel.dto.CheckOutRequest;
import com.hotel.dto.ReceiptResponse;
import com.hotel.service.AuthContext;
import com.hotel.service.AuthService;
import com.hotel.service.BookingService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestHeader;

@RestController
@RequestMapping("/api/bookings")
@CrossOrigin(origins = "*")
public class BookingController {

    private final BookingService bookingService;
    private final AuthService authService;

    public BookingController(BookingService bookingService, AuthService authService) {
        this.bookingService = bookingService;
        this.authService = authService;
    }

    @PostMapping("/check-in")
    @ResponseStatus(HttpStatus.CREATED)
    public BookingResponse checkIn(
        @Valid @RequestBody CheckInRequest request,
        @RequestHeader("Authorization") String authorization
    ) {
        AuthContext authContext = authService.requireAuth(authorization);
        return bookingService.checkIn(request, authContext);
    }

    @PostMapping("/{bookingId}/check-out")
    public BookingResponse checkOut(
        @PathVariable Long bookingId,
        @Valid @RequestBody CheckOutRequest request,
        @RequestHeader("Authorization") String authorization
    ) {
        AuthContext authContext = authService.requireAuth(authorization);
        return bookingService.checkOut(bookingId, request, authContext);
    }

    @GetMapping
    public List<BookingResponse> getAllBookings(@RequestHeader("Authorization") String authorization) {
        authService.requireAdmin(authorization);
        return bookingService.getAllBookings();
    }

    @GetMapping("/my")
    public List<BookingResponse> getMyBookings(@RequestHeader("Authorization") String authorization) {
        AuthContext authContext = authService.requireAuth(authorization);
        return bookingService.getMyBookings(authContext.getUserId());
    }

    @GetMapping("/{bookingId}/receipt")
    public ReceiptResponse getReceipt(
        @PathVariable Long bookingId,
        @RequestHeader("Authorization") String authorization
    ) {
        AuthContext authContext = authService.requireAuth(authorization);
        return bookingService.getReceipt(bookingId, authContext);
    }
}
