package com.hotel.controller;

import com.hotel.dto.DashboardResponse;
import com.hotel.service.AuthService;
import com.hotel.service.BookingService;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
@CrossOrigin(origins = "*")
public class DashboardController {

    private final BookingService bookingService;
    private final AuthService authService;

    public DashboardController(BookingService bookingService, AuthService authService) {
        this.bookingService = bookingService;
        this.authService = authService;
    }

    @GetMapping
    public DashboardResponse getDashboard(@RequestHeader("Authorization") String authorization) {
        authService.requireAdmin(authorization);
        return bookingService.getDashboard();
    }
}
