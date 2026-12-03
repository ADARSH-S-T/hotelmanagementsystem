package com.hotel.service;

import com.hotel.dto.BookingResponse;
import com.hotel.dto.CheckInRequest;
import com.hotel.dto.CheckOutRequest;
import com.hotel.dto.DashboardResponse;
import com.hotel.dto.InvoiceResponse;
import com.hotel.dto.ReceiptResponse;
import com.hotel.exception.BusinessException;
import com.hotel.exception.ResourceNotFoundException;
import com.hotel.model.Booking;
import com.hotel.model.BookingStatus;
import com.hotel.model.Invoice;
import com.hotel.model.PaymentStatus;
import com.hotel.model.Room;
import com.hotel.model.RoomStatus;
import com.hotel.model.UserAccount;
import com.hotel.repository.BookingRepository;
import com.hotel.repository.InvoiceRepository;
import com.hotel.repository.RoomRepository;
import com.hotel.repository.UserRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class BookingServiceImpl implements BookingService {

    private static final BigDecimal TAX_RATE = new BigDecimal("0.12");

    private final BookingRepository bookingRepository;
    private final RoomRepository roomRepository;
    private final InvoiceRepository invoiceRepository;
    private final UserRepository userRepository;

    public BookingServiceImpl(
        BookingRepository bookingRepository,
        RoomRepository roomRepository,
        InvoiceRepository invoiceRepository,
        UserRepository userRepository
    ) {
        this.bookingRepository = bookingRepository;
        this.roomRepository = roomRepository;
        this.invoiceRepository = invoiceRepository;
        this.userRepository = userRepository;
    }

    @Override
    public BookingResponse checkIn(CheckInRequest request, AuthContext authContext) {
        Room room = roomRepository.findById(request.getRoomId())
            .orElseThrow(() -> new ResourceNotFoundException("Room not found for id: " + request.getRoomId()));

        if (room.getStatus() != RoomStatus.AVAILABLE) {
            throw new BusinessException("Selected room is not available for check-in.");
        }
        if (request.getGuestsCount() > room.getCapacity()) {
            throw new BusinessException("Guests count exceeds room capacity.");
        }

        LocalDate checkInDate = request.getCheckInDate();
        LocalDate expectedCheckOutDate = request.getExpectedCheckOutDate();
        if (expectedCheckOutDate.isBefore(checkInDate) || expectedCheckOutDate.isEqual(checkInDate)) {
            throw new BusinessException("Expected check-out date must be after check-in date.");
        }

        UserAccount user = userRepository.findById(authContext.getUserId())
            .orElseThrow(() -> new ResourceNotFoundException("User not found."));

        long nights = Math.max(1, ChronoUnit.DAYS.between(checkInDate, expectedCheckOutDate));
        BigDecimal subTotal = room.getPricePerNight().multiply(BigDecimal.valueOf(nights)).setScale(2, RoundingMode.HALF_UP);
        BigDecimal taxAmount = subTotal.multiply(TAX_RATE).setScale(2, RoundingMode.HALF_UP);
        BigDecimal finalAmount = subTotal.add(taxAmount).setScale(2, RoundingMode.HALF_UP);
        BigDecimal advancePayment = safeAmount(request.getAdvancePayment());

        Booking booking = new Booking();
        booking.setRoom(room);
        booking.setUser(user);
        booking.setGuestName(request.getGuestName().trim());
        booking.setGuestPhone(request.getGuestPhone().trim());
        booking.setGuestEmail(request.getGuestEmail() == null ? null : request.getGuestEmail().trim().toLowerCase(Locale.ROOT));
        booking.setCheckInDate(checkInDate);
        booking.setExpectedCheckOutDate(expectedCheckOutDate);
        booking.setGuestsCount(request.getGuestsCount());
        booking.setStatus(BookingStatus.CHECKED_IN);
        booking.setRoomRate(room.getPricePerNight());
        booking.setSubTotal(subTotal);
        booking.setTaxAmount(taxAmount);
        booking.setFinalAmount(finalAmount);
        booking.setAmountPaid(advancePayment);
        booking.setPaymentStatus(resolvePaymentStatus(advancePayment, finalAmount));
        booking.setNotes(request.getNotes());

        Booking saved = bookingRepository.save(booking);
        room.setStatus(RoomStatus.OCCUPIED);
        roomRepository.save(room);

        return toResponse(saved);
    }

    @Override
    public BookingResponse checkOut(Long bookingId, CheckOutRequest request, AuthContext authContext) {
        Booking booking = bookingRepository.findById(bookingId)
            .orElseThrow(() -> new ResourceNotFoundException("Booking not found for id: " + bookingId));

        if (!authContext.isAdmin() && !booking.getUser().getId().equals(authContext.getUserId())) {
            throw new BusinessException("You are not allowed to check out this booking.");
        }

        if (booking.getStatus() != BookingStatus.CHECKED_IN) {
            throw new BusinessException("Only checked-in bookings can be checked out.");
        }

        LocalDate actualDate = request.getActualCheckOutDate() == null ? LocalDate.now() : request.getActualCheckOutDate();
        if (actualDate.isBefore(booking.getCheckInDate())) {
            throw new BusinessException("Actual check-out date cannot be before check-in date.");
        }

        long nights = Math.max(1, ChronoUnit.DAYS.between(booking.getCheckInDate(), actualDate));
        BigDecimal subTotal = booking.getRoomRate().multiply(BigDecimal.valueOf(nights)).setScale(2, RoundingMode.HALF_UP);
        BigDecimal taxAmount = subTotal.multiply(TAX_RATE).setScale(2, RoundingMode.HALF_UP);
        BigDecimal finalAmount = subTotal.add(taxAmount).setScale(2, RoundingMode.HALF_UP);
        BigDecimal paymentReceived = safeAmount(request.getPaymentReceived());
        BigDecimal totalPaid = booking.getAmountPaid().add(paymentReceived).setScale(2, RoundingMode.HALF_UP);

        booking.setActualCheckOutDate(actualDate);
        booking.setStatus(BookingStatus.CHECKED_OUT);
        booking.setSubTotal(subTotal);
        booking.setTaxAmount(taxAmount);
        booking.setFinalAmount(finalAmount);
        booking.setAmountPaid(totalPaid);
        booking.setPaymentStatus(resolvePaymentStatus(totalPaid, finalAmount));
        booking.setNotes(request.getNotes() == null ? booking.getNotes() : request.getNotes());
        Booking saved = bookingRepository.save(booking);

        Room room = saved.getRoom();
        room.setStatus(RoomStatus.AVAILABLE);
        roomRepository.save(room);

        invoiceRepository.findByBookingId(saved.getId()).orElseGet(() -> createInvoice(saved));
        return toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<BookingResponse> getAllBookings() {
        return bookingRepository.findAllByOrderByCreatedAtDesc().stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<BookingResponse> getMyBookings(Long userId) {
        return bookingRepository.findByUserIdOrderByCreatedAtDesc(userId).stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public DashboardResponse getDashboard() {
        DashboardResponse response = new DashboardResponse();
        response.setTotalRooms(roomRepository.count());
        response.setAvailableRooms(roomRepository.countByStatus(RoomStatus.AVAILABLE));
        response.setOccupiedRooms(roomRepository.countByStatus(RoomStatus.OCCUPIED));
        response.setMaintenanceRooms(roomRepository.countByStatus(RoomStatus.MAINTENANCE));
        response.setActiveCheckIns(bookingRepository.countByStatus(BookingStatus.CHECKED_IN));
        response.setCompletedCheckOuts(bookingRepository.countByStatus(BookingStatus.CHECKED_OUT));
        response.setTotalBookings(bookingRepository.count());
        response.setTodayCheckIns(bookingRepository.countByCheckInDate(LocalDate.now()));
        response.setTodayCheckOuts(bookingRepository.countByActualCheckOutDate(LocalDate.now()));

        BigDecimal totalRevenue = BigDecimal.ZERO;
        BigDecimal pending = BigDecimal.ZERO;
        for (Booking booking : bookingRepository.findAll()) {
            totalRevenue = totalRevenue.add(safeAmount(booking.getAmountPaid()));
            BigDecimal due = safeAmount(booking.getFinalAmount()).subtract(safeAmount(booking.getAmountPaid()));
            if (due.compareTo(BigDecimal.ZERO) > 0) {
                pending = pending.add(due);
            }
        }
        response.setTotalCollectedRevenue(totalRevenue.setScale(2, RoundingMode.HALF_UP));
        response.setTotalPendingAmount(pending.setScale(2, RoundingMode.HALF_UP));
        return response;
    }

    @Override
    @Transactional(readOnly = true)
    public ReceiptResponse getReceipt(Long bookingId, AuthContext authContext) {
        Booking booking = bookingRepository.findById(bookingId)
            .orElseThrow(() -> new ResourceNotFoundException("Booking not found for id: " + bookingId));

        if (!authContext.isAdmin() && !booking.getUser().getId().equals(authContext.getUserId())) {
            throw new BusinessException("You are not allowed to view this receipt.");
        }

        Invoice invoice = invoiceRepository.findByBookingId(bookingId)
            .orElseThrow(() -> new BusinessException("Receipt not available until check-out is completed."));

        ReceiptResponse receipt = new ReceiptResponse();
        receipt.setHotelName("Grand Horizon Hotel");
        receipt.setInvoiceNumber(invoice.getInvoiceNumber());
        receipt.setGuestName(booking.getGuestName());
        receipt.setGuestPhone(booking.getGuestPhone());
        receipt.setRoomNumber(booking.getRoom().getRoomNumber());
        receipt.setCheckInDate(booking.getCheckInDate());
        receipt.setCheckOutDate(booking.getActualCheckOutDate());
        receipt.setRoomRate(booking.getRoomRate());
        receipt.setSubTotal(invoice.getSubTotal());
        receipt.setTaxAmount(invoice.getTaxAmount());
        receipt.setTotalAmount(invoice.getTotalAmount());
        receipt.setAmountPaid(invoice.getAmountPaid());
        BigDecimal due = invoice.getTotalAmount().subtract(invoice.getAmountPaid()).setScale(2, RoundingMode.HALF_UP);
        receipt.setDueAmount(due.compareTo(BigDecimal.ZERO) < 0 ? BigDecimal.ZERO : due);
        receipt.setPaymentStatus(invoice.getPaymentStatus());
        receipt.setGeneratedAt(invoice.getGeneratedAt());
        return receipt;
    }

    private Invoice createInvoice(Booking booking) {
        Invoice invoice = new Invoice();
        invoice.setBooking(booking);
        invoice.setInvoiceNumber("INV-" + booking.getId() + "-" + System.currentTimeMillis());
        invoice.setSubTotal(booking.getSubTotal());
        invoice.setTaxAmount(booking.getTaxAmount());
        invoice.setTotalAmount(booking.getFinalAmount());
        invoice.setAmountPaid(booking.getAmountPaid());
        invoice.setPaymentStatus(booking.getPaymentStatus());
        return invoiceRepository.save(invoice);
    }

    private PaymentStatus resolvePaymentStatus(BigDecimal paid, BigDecimal total) {
        if (paid.compareTo(BigDecimal.ZERO) <= 0) {
            return PaymentStatus.UNPAID;
        }
        if (paid.compareTo(total) >= 0) {
            return PaymentStatus.PAID;
        }
        return PaymentStatus.PARTIAL;
    }

    private BigDecimal safeAmount(BigDecimal value) {
        if (value == null) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    private BookingResponse toResponse(Booking booking) {
        BookingResponse response = new BookingResponse();
        response.setId(booking.getId());
        response.setUserId(booking.getUser().getId());
        response.setUserName(booking.getUser().getFullName());
        response.setUserEmail(booking.getUser().getEmail());
        response.setRoomId(booking.getRoom().getId());
        response.setRoomNumber(booking.getRoom().getRoomNumber());
        response.setGuestName(booking.getGuestName());
        response.setGuestPhone(booking.getGuestPhone());
        response.setGuestEmail(booking.getGuestEmail());
        response.setCheckInDate(booking.getCheckInDate());
        response.setExpectedCheckOutDate(booking.getExpectedCheckOutDate());
        response.setActualCheckOutDate(booking.getActualCheckOutDate());
        response.setGuestsCount(booking.getGuestsCount());
        response.setStatus(booking.getStatus());
        response.setPaymentStatus(booking.getPaymentStatus());
        response.setRoomRate(booking.getRoomRate());
        response.setSubTotal(booking.getSubTotal());
        response.setTaxAmount(booking.getTaxAmount());
        response.setFinalAmount(booking.getFinalAmount());
        response.setAmountPaid(booking.getAmountPaid());
        BigDecimal due = booking.getFinalAmount().subtract(booking.getAmountPaid()).setScale(2, RoundingMode.HALF_UP);
        response.setDueAmount(due.compareTo(BigDecimal.ZERO) < 0 ? BigDecimal.ZERO : due);
        response.setNotes(booking.getNotes());
        response.setCreatedAt(booking.getCreatedAt());
        response.setUpdatedAt(booking.getUpdatedAt());

        invoiceRepository.findByBookingId(booking.getId()).ifPresent(invoice -> {
            InvoiceResponse invoiceResponse = new InvoiceResponse();
            invoiceResponse.setId(invoice.getId());
            invoiceResponse.setInvoiceNumber(invoice.getInvoiceNumber());
            invoiceResponse.setSubTotal(invoice.getSubTotal());
            invoiceResponse.setTaxAmount(invoice.getTaxAmount());
            invoiceResponse.setTotalAmount(invoice.getTotalAmount());
            invoiceResponse.setAmountPaid(invoice.getAmountPaid());
            invoiceResponse.setPaymentStatus(invoice.getPaymentStatus());
            invoiceResponse.setGeneratedAt(invoice.getGeneratedAt());
            response.setInvoice(invoiceResponse);
        });

        return response;
    }
}
