package com.booking_service.booking.service;

import com.booking_service.booking.cancellation.dto.request.CreateBookingCancellationRequest;
import com.booking_service.booking.cancellation.model.BookingCancellation;
import com.booking_service.booking.cancellation.model.CancellationStatus;
import com.booking_service.booking.cancellation.model.CancellationType;
import com.booking_service.booking.cancellation.model.CancelledByRole;
import com.booking_service.booking.cancellation.model.RefundStatus;
import com.booking_service.booking.cancellation.policy.CancellationPolicySnapshot;
import com.booking_service.booking.cancellation.repository.BookingCancellationRepository;
import com.booking_service.booking.cancellation.service.BookingCancellationService;
import com.booking_service.booking.dto.*;
import com.booking_service.booking.dto.request.SyncBookingPaymentRequest;
import com.booking_service.booking.mapper.BookingMapper;
import com.booking_service.booking.model.Booking;
import com.booking_service.booking.model.BookingNight;
import com.booking_service.booking.model.BookingStatus;
import com.booking_service.booking.model.PaymentStatus;
import com.booking_service.booking.repository.BookingRepository;
import com.booking_service.client.RoomClient;
import com.booking_service.client.PaymentInternalClient;
import com.booking_service.client.dto.*;
import com.booking_service.exception.BadRequestException;
import com.booking_service.exception.ResourceNotFoundException;
import com.common.messaging.EventType;
import com.common.security.jwt.UserPrincipal;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Lazy;
import org.springframework.dao.DataAccessException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class BookingServiceImpl implements BookingService {
    private final BookingRepository bookingRepository;
    private final BookingMapper bookingMapper;
    private final RoomClient roomClient;
    private final PaymentInternalClient paymentInternalClient;
    private final com.booking_service.client.HotelClient hotelClient;
    private final com.booking_service.event.BookingEventPublisher bookingEventPublisher;
    private final ObjectMapper objectMapper;
    private final BookingCancellationRepository bookingCancellationRepository;
    private BookingCancellationService bookingCancellationService;

    @Value("${booking.hold-minutes:15}")
    private long holdMinutes;

    private BookingServiceImpl self;

    @Lazy
    @Autowired
    public void setSelf(BookingServiceImpl self) {
        this.self = self;
    }

    @Lazy
    @Autowired
    public void setBookingCancellationService(BookingCancellationService bookingCancellationService) {
        this.bookingCancellationService = bookingCancellationService;
    }

    @Override
    @Transactional
    public BookingResponse create(CreateBookingRequest request) {
        log.info("[BookingService] Starting booking creation for room ID: {} from {} to {}",
                request.getRoomId(), request.getCheckInDate(), request.getCheckOutDate());
        validateCreateRequest(request);

        RoomSummaryResponse room = roomClient.getRoomById(request.getRoomId()).getData();
        validateRoomCapacity(room, request);

        String bookingCode = generateBookingCode();

        List<LocalDate> stayDates = buildStayDates(request.getCheckInDate(), request.getCheckOutDate());
        List<RoomAvailabilityResponse> availabilities = roomClient.getAvailability(
                request.getRoomId(),
                request.getCheckInDate().toString(),
                request.getCheckOutDate().minusDays(1).toString()).getData();

        validateAvailability(stayDates, availabilities);

        List<RoomPriceQuoteResponse> priceQuotes = stayDates.parallelStream()
                .map(stayDate -> roomClient.quotePrice(request.getRoomId(), stayDate.toString()).getData())
                .collect(java.util.stream.Collectors.toList());

        ReserveAvailabilityRequest reserveRequest = ReserveAvailabilityRequest.builder()
                .checkInDate(request.getCheckInDate())
                .checkOutDate(request.getCheckOutDate())
                .quantity(1)
                .bookingCode(bookingCode)
                .build();

        log.debug("[BookingService] Sending room reservation request for room ID: {} (Booking Code: {})",
                request.getRoomId(), bookingCode);
        roomClient.reserveAvailability(request.getRoomId(), reserveRequest);

        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    if (status == STATUS_ROLLED_BACK) {
                        log.warn(
                                "[BookingService] DB transaction rolled back. Automatically releasing room availability for booking code: {}",
                                bookingCode);
                        try {
                            roomClient.releaseAvailability(request.getRoomId(), ReleaseAvailabilityRequest.builder()
                                    .checkInDate(request.getCheckInDate())
                                    .checkOutDate(request.getCheckOutDate())
                                    .quantity(1)
                                    .bookingCode(bookingCode)
                                    .build());
                        } catch (Exception e) {
                            log.error(
                                    "[FATAL] Failed to release room on room-service after database transaction rollback! Booking Code: {}",
                                    bookingCode, e);
                        }
                    }
                }
            });
        }

        try {
            CancellationPolicySnapshot policySnapshot = captureRefundPolicy(request.getRoomId());

            Booking booking = Booking.builder()
                    .bookingCode(bookingCode)
                    .userId(request.getUserId())
                    .hotelId(room.getHotelId())
                    .roomId(request.getRoomId())
                    .checkInDate(request.getCheckInDate())
                    .checkOutDate(request.getCheckOutDate())
                    .adultCount(request.getAdultCount())
                    .childCount(request.getChildCount())
                    .nightsCount(stayDates.size())
                    .currency("IDR")
                    .subtotalAmount(calculateSubtotal(priceQuotes))
                    .taxAmount(BigDecimal.ZERO)
                    .serviceFeeAmount(BigDecimal.ZERO)
                    .discountAmount(BigDecimal.ZERO)
                    .totalAmount(calculateSubtotal(priceQuotes))
                    .specialRequest(request.getSpecialRequest())
                    .status(BookingStatus.PENDING)
                    .paymentStatus(PaymentStatus.UNPAID)
                    .holdExpiresAt(LocalDateTime.now().plusMinutes(holdMinutes))
                    .cancellationPolicySnapshot(writePolicySnapshot(policySnapshot))
                    .policyRefundable(policySnapshot.isRefundable())
                    .policyFreeCancelDays(policySnapshot.getFreeCancelDays())
                    .build();

            for (CreateBookingGuestRequest guestReq : request.getGuests()) {
                booking.getGuests().add(bookingMapper.toGuestEntity(booking, guestReq));
            }

            Map<LocalDate, RoomAvailabilityResponse> availabilityMap = availabilities.stream()
                    .collect(Collectors.toMap(RoomAvailabilityResponse::getAvailabilityDate, a -> a));

            for (int i = 0; i < stayDates.size(); i++) {
                LocalDate stayDate = stayDates.get(i);
                RoomPriceQuoteResponse quote = priceQuotes.get(i);

                RoomAvailabilityResponse availability = availabilityMap.get(stayDate);
                if (availability == null) {
                    throw new BadRequestException("Availability not found for date: " + stayDate);
                }

                booking.getNights().add(BookingNight.builder()
                        .booking(booking)
                        .stayDate(stayDate)
                        .roomPriceId(quote.getRoomPriceId())
                        .roomAvailabilityId(availability.getId())
                        .pricePerNight(quote.getPricePerNight())
                        .availabilityStatusSnapshot(availability.getStatus())
                        .build());
            }

            Booking saved = bookingRepository.saveAndFlush(booking);
            log.info("[BookingService] Booking created successfully with ID: {} and code: {}", saved.getId(),
                    saved.getBookingCode());
            bookingEventPublisher.publish(EventType.BOOKING_CREATED, saved);
            return bookingMapper.toResponse(saved, room, fetchHotelNameQuietly(saved.getHotelId()));

        } catch (DataAccessException ex) {
            log.error(
                    "[BookingService] Database error while saving booking with code: {}. Local changes will trigger room release synchronization hook.",
                    bookingCode, ex);
            throw new BadRequestException("Failed to create booking: A database error occurred.");
        } catch (Exception ex) {
            log.error("[BookingService] Unexpected error while creating booking, code: {}", bookingCode, ex);
            throw ex;
        }
    }

    @Override
    @Transactional(readOnly = true)
    public BookingResponse getById(Long bookingId) {
        log.debug("[BookingService] Fetching booking by ID: {}", bookingId);
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found with id: " + bookingId));

        validateBookingOwnership(booking);

        RoomSummaryResponse room = fetchRoomSummaryQuietly(booking.getRoomId());
        return bookingMapper.toResponse(booking, room, fetchHotelNameQuietly(booking.getHotelId()));
    }

    @Override
    @Transactional(readOnly = true)
    public BookingResponse getByIdInternal(Long bookingId) {
        log.debug("[BookingService] Fetching booking by ID for an internal caller: {}", bookingId);
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found with id: " + bookingId));

        RoomSummaryResponse room = fetchRoomSummaryQuietly(booking.getRoomId());
        return bookingMapper.toResponse(booking, room, fetchHotelNameQuietly(booking.getHotelId()));
    }

    @Override
    @Transactional(readOnly = true)
    public BookingResponse getByCode(String bookingCode) {
        log.debug("[BookingService] Fetching booking by code: {}", bookingCode);
        Booking booking = bookingRepository.findByBookingCode(bookingCode)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found with code: " + bookingCode));

        validateBookingOwnership(booking); // 🌟 Baris pengaman

        RoomSummaryResponse room = fetchRoomSummaryQuietly(booking.getRoomId());
        return bookingMapper.toResponse(booking, room, fetchHotelNameQuietly(booking.getHotelId()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<BookingResponse> getByUserId(Long userId) {
        log.info("[BookingService] Fetching bookings for user ID: {}", userId);
        List<Booking> bookings = bookingRepository.findByUserIdOrderByCreatedAtDesc(userId);

        Set<Long> roomIds = bookings.stream()
                .map(Booking::getRoomId)
                .collect(Collectors.toSet());

        log.debug("[BookingService] Found {} bookings for user ID: {}. Fetching mapping room details...",
                bookings.size(), userId);
        Map<Long, String> hotelNames = fetchHotelNamesQuietly(bookings);
        Map<Long, RoomSummaryResponse> roomMap = roomIds.stream()
                .collect(Collectors.toMap(
                        id -> id,
                        id -> {
                            try {
                                return roomClient.getRoomById(id).getData();
                            } catch (Exception e) {
                                log.warn(
                                        "[BookingService] Failed to retrieve room brief details for room ID {} in user list: {}",
                                        id,
                                        e.getMessage());
                                return null;
                            }
                        }));

        return bookings.stream()
                .map(b -> bookingMapper.toResponse(b, roomMap.get(b.getRoomId()), hotelNames.get(b.getHotelId())))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<BookingResponse> getAll(String status) {
        log.info("[BookingService] Fetching all bookings for admin. Status filter: {}", status);

        List<Booking> bookings;
        if (status == null || status.isBlank()) {
            bookings = bookingRepository.findAllByOrderByCreatedAtDesc();
        } else {
            BookingStatus parsed;
            try {
                parsed = BookingStatus.valueOf(status.trim().toUpperCase());
            } catch (IllegalArgumentException ex) {
                log.warn("[BookingService] Rejected admin booking list request with invalid status: {}", status);
                throw new BadRequestException("Invalid booking status: " + status);
            }
            bookings = bookingRepository.findByStatusOrderByCreatedAtDesc(parsed);
        }

        log.debug("[BookingService] Found {} bookings for admin list", bookings.size());
        return toResponsesWithRooms(bookings);
    }

    /**
     * Maps bookings to responses, resolving each distinct room once via room-service.
     * A room lookup that fails is recorded as null rather than aborting the whole
     * list — an admin console must still render bookings whose room was removed.
     */
    private List<BookingResponse> toResponsesWithRooms(List<Booking> bookings) {
        Map<Long, RoomSummaryResponse> roomMap = new HashMap<>();
        Map<Long, String> hotelNames = fetchHotelNamesQuietly(bookings);

        bookings.stream()
                .map(Booking::getRoomId)
                .distinct()
                .forEach(id -> {
                    try {
                        roomMap.put(id, roomClient.getRoomById(id).getData());
                    } catch (Exception e) {
                        log.warn("[BookingService] Failed to retrieve room details for room ID {}: {}",
                                id, e.getMessage());
                        roomMap.put(id, null);
                    }
                });

        return bookings.stream()
                .map(b -> bookingMapper.toResponse(b, roomMap.get(b.getRoomId()), hotelNames.get(b.getHotelId())))
                .toList();
    }

    @Override
    @Transactional
    public BookingResponse confirm(Long bookingId, ConfirmBookingRequest request) {
        log.info("[BookingService] Confirming booking ID: {}", bookingId);
        Booking booking = getBookingForUpdateOrThrow(bookingId);
        validateBookingOwnership(booking);

        if (booking.getStatus() != BookingStatus.PENDING
                && booking.getStatus() != BookingStatus.WAITING_PAYMENT
                && booking.getStatus() != BookingStatus.CONFIRMED) {
            throw new BadRequestException("Booking cannot be confirmed in current status");
        }

        InternalPaymentResponse payment = requirePaidPayment(booking,
                request == null ? null : request.getPaymentReference());
        boolean newlyConfirmed = booking.getStatus() != BookingStatus.CONFIRMED;

        booking.setStatus(BookingStatus.CONFIRMED);
        booking.setPaymentStatus(PaymentStatus.PAID);
        if (booking.getConfirmedAt() == null) {
            booking.setConfirmedAt(payment.getPaidAt() != null ? payment.getPaidAt() : LocalDateTime.now());
        }
        booking.setHoldExpiresAt(null);

        Booking saved = bookingRepository.saveAndFlush(booking);
        log.info("[BookingService] Booking ID: {} confirmed successfully.", saved.getId());
        if (newlyConfirmed) {
            bookingEventPublisher.publish(EventType.BOOKING_CONFIRMED, saved);
        }
        return bookingMapper.toResponse(saved, fetchRoomSummaryQuietly(saved.getRoomId()), fetchHotelNameQuietly(saved.getHotelId()));
    }

    @Override
    @Transactional
    public BookingResponse cancel(Long bookingId) {
        log.info("[BookingService] Delegating cancel for booking ID: {} to BookingCancellationService", bookingId);
        bookingCancellationService.cancelBooking(bookingId, CreateBookingCancellationRequest.builder().build());
        return getById(bookingId);
    }

    @Override
    @Transactional
    public BookingResponse checkIn(Long bookingId, CheckInRequest request) {
        log.info("[BookingService] Checking in booking ID: {} to room unit ID: {}", bookingId,
                request.getAssignedRoomUnitId());
        Booking booking = getBookingForUpdateOrThrow(bookingId);
        validateBookingOwnership(booking);

        if (booking.getStatus() != BookingStatus.CONFIRMED) {
            throw new BadRequestException("Only a confirmed booking can be checked in");
        }
        if (booking.getPaymentStatus() != PaymentStatus.PAID) {
            throw new BadRequestException("Booking payment must be PAID before check-in");
        }

        requirePaidPayment(booking, null);

        LocalDate today = LocalDate.now();
        if (today.isBefore(booking.getCheckInDate()) || !today.isBefore(booking.getCheckOutDate())) {
            log.warn(
                    "[BookingService] Reject Check-In ID: {}. Stay window is {} to {} but today is {}",
                    bookingId, booking.getCheckInDate(), booking.getCheckOutDate(), today);
            throw new BadRequestException(
                    "Check-in is only allowed from " + booking.getCheckInDate()
                            + " until the day before check-out (" + booking.getCheckOutDate() + ")");
        }

        if (today.isEqual(booking.getCheckInDate())) {
            try {
                com.booking_service.client.dto.HotelSummaryResponse hotel = hotelClient.getHotelById(booking.getHotelId());
                if (hotel != null && hotel.getCheckInTime() != null) {
                    LocalTime nowTime = LocalTime.now();
                    if (nowTime.isBefore(hotel.getCheckInTime())) {
                        log.warn("[BookingService] Reject Check-In ID: {}. Check-In opens at {} but current time is {}", 
                                bookingId, hotel.getCheckInTime(), nowTime);
                        throw new BadRequestException("Check-in is not open yet. Hotel check-in time starts at: " + hotel.getCheckInTime());
                    }
                }
            } catch (BadRequestException ex) {
                throw ex;
            } catch (Exception ex) {
                log.warn("[BookingService] Failed to retrieve hotel check-in time, skipping time validation strictly: {}", ex.getMessage());
            }
        }

        validateRoomUnitForBooking(booking, request.getAssignedRoomUnitId(), "AVAILABLE");

        try {
            roomClient.occupyRoomUnit(request.getAssignedRoomUnitId(), bookingId);
        } catch (Exception e) {
            log.error("[BookingService] Failed to sync room unit status to room-service. Check-In ABORTED: {}",
                    e.getMessage());
            throw new BadRequestException("Check-in failed. The room system is busy or the assigned unit is invalid.");
        }
        registerRoomUnitRollback(request.getAssignedRoomUnitId(), "AVAILABLE", "check-in");

        booking.setAssignedRoomUnitId(request.getAssignedRoomUnitId());
        booking.setStatus(BookingStatus.CHECKED_IN);
        booking.setCheckedInAt(LocalDateTime.now());

        Booking saved = bookingRepository.saveAndFlush(booking);
        log.info("[BookingService] Booking ID: {} checked in successfully.", saved.getId());
        bookingEventPublisher.publish(EventType.CHECKIN_SUCCESS, saved);

        return bookingMapper.toResponse(saved, fetchRoomSummaryQuietly(saved.getRoomId()), fetchHotelNameQuietly(saved.getHotelId()));
    }

    @Override
    @Transactional
    public BookingResponse checkOut(Long bookingId) {
        log.info("[BookingService] Checking out booking ID: {}", bookingId);
        Booking booking = getBookingForUpdateOrThrow(bookingId);
        validateBookingOwnership(booking);

        if (booking.getStatus() != BookingStatus.CHECKED_IN) {
            throw new BadRequestException("Booking cannot be checked out");
        }

        Long assignedRoomUnitId = booking.getAssignedRoomUnitId();
        if (assignedRoomUnitId == null) {
            throw new BadRequestException("Checked-in booking has no assigned room unit");
        }

        validateRoomUnitForBooking(booking, assignedRoomUnitId, "OCCUPIED");

        try {
            log.info("[BookingService] Sending checkout sync to room-service for room unit ID: {}",
                    assignedRoomUnitId);
            roomClient.checkoutRoomUnit(assignedRoomUnitId, booking.getId());
            registerRoomUnitRollback(assignedRoomUnitId, "OCCUPIED", "check-out");
        } catch (Exception e) {
            log.error(
                    "[BookingService] Failed to sync room unit check-out to room-service for unit ID: {}. Error: {}",
                    assignedRoomUnitId, e.getMessage());
            throw new BadRequestException("Check-out failed because the assigned room unit could not be released");
        }

        booking.setStatus(BookingStatus.CHECKED_OUT);
        booking.setCheckedOutAt(LocalDateTime.now());

        Booking saved = bookingRepository.saveAndFlush(booking);
        log.info("[BookingService] Booking ID: {} checked out successfully in database.", saved.getId());
        bookingEventPublisher.publish(EventType.CHECKOUT_SUCCESS, saved);

        // Free calendar inventory for the stay dates (same as cancel/expire).
        // Without this, reservedInventory stays high after checkout.
        try {
            roomClient.releaseAvailability(booking.getRoomId(), ReleaseAvailabilityRequest.builder()
                    .checkInDate(booking.getCheckInDate())
                    .checkOutDate(booking.getCheckOutDate())
                    .quantity(1)
                    .bookingCode(booking.getBookingCode())
                    .build());
            log.info("[BookingService] Released room availability after checkout for booking {}",
                    booking.getBookingCode());
        } catch (Exception e) {
            log.error("[BookingService] Failed to release availability after checkout for booking {}: {}",
                    booking.getBookingCode(), e.getMessage());
        }

        return bookingMapper.toResponse(saved, fetchRoomSummaryQuietly(saved.getRoomId()), fetchHotelNameQuietly(saved.getHotelId()));
    }

    @Transactional
    public void cancelSingleExpiredBooking(Booking expiredCandidate) {
        cancelPendingPaymentBeforeExpiry(expiredCandidate);

        Booking booking = bookingRepository.findByIdForUpdate(expiredCandidate.getId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Booking not found with id: " + expiredCandidate.getId()));

        if ((booking.getStatus() != BookingStatus.PENDING
                && booking.getStatus() != BookingStatus.WAITING_PAYMENT)
                || booking.getHoldExpiresAt() == null
                || booking.getHoldExpiresAt().isAfter(LocalDateTime.now())) {
            log.info("[Scheduler] Booking {} is no longer eligible for expiry", booking.getBookingCode());
            return;
        }

        roomClient.releaseAvailability(booking.getRoomId(), ReleaseAvailabilityRequest.builder()
                .checkInDate(booking.getCheckInDate())
                .checkOutDate(booking.getCheckOutDate())
                .quantity(1)
                .bookingCode(booking.getBookingCode())
                .build());

        booking.setStatus(BookingStatus.CANCELLED);
        booking.setCancelledAt(LocalDateTime.now());
        Booking saved = bookingRepository.saveAndFlush(booking);

        bookingEventPublisher.publish(EventType.BOOKING_EXPIRED, saved);
        log.info("[Scheduler] Booking {} cancelled and room stock released.", booking.getBookingCode());
    }

    @Override
    @Transactional
    public void syncPaymentStatus(Long bookingId, SyncBookingPaymentRequest request) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found with id: " + bookingId));

        boolean alreadyTerminal = booking.getStatus() == BookingStatus.CANCELLED
                || booking.getStatus() == BookingStatus.EXPIRED
                || booking.getStatus() == BookingStatus.NO_SHOW;

        if (alreadyTerminal) {
            syncTerminalBookingPaymentOnly(booking, request);
            return;
        }

        // A guest who is in the room, or has already left, cannot be un-booked by
        // a payment event: cancelling or expiring an abandoned online payment for
        // a stay that was settled at the desk used to rewrite CHECKED_OUT into
        // CANCELLED and release the inventory for nights already slept.
        if (booking.getStatus() == BookingStatus.CHECKED_IN
                || booking.getStatus() == BookingStatus.CHECKED_OUT) {
            syncStayPaymentOnly(booking, request);
            return;
        }

        if (request.getBookingStatus() != null) {
            booking.setStatus(BookingStatus.valueOf(request.getBookingStatus()));
        }

        if (request.getPaymentStatus() != null) {
            booking.setPaymentStatus(PaymentStatus.valueOf(request.getPaymentStatus()));
        }

        if ("PAID".equalsIgnoreCase(request.getPaymentStatus())) {
            booking.setConfirmedAt(request.getPaidAt() != null ? request.getPaidAt() : LocalDateTime.now());
            booking.setHoldExpiresAt(null);
        }

        if ("EXPIRED".equalsIgnoreCase(request.getPaymentStatus()) && request.getExpiredAt() != null) {
            booking.setCancelledAt(request.getExpiredAt());
        }

        if ("CANCELLED".equalsIgnoreCase(request.getPaymentStatus()) && request.getCancelledAt() != null) {
            booking.setCancelledAt(request.getCancelledAt());
        }

        if ("REFUNDED".equalsIgnoreCase(request.getPaymentStatus()) && booking.getCancelledAt() == null) {
            booking.setCancelledAt(LocalDateTime.now());
        }

        boolean becomingUnavailable = "CANCELLED".equalsIgnoreCase(request.getBookingStatus())
                || "EXPIRED".equalsIgnoreCase(request.getBookingStatus());

        // Idempotent: never release inventory or re-publish cancel/expire when already terminal.
        if (becomingUnavailable && !alreadyTerminal) {
            releaseAvailabilityQuietly(booking);
        }

        Booking saved = bookingRepository.save(booking);
        if (becomingUnavailable && alreadyTerminal) {
            log.info("[BookingService] Payment-sync skipped release/event for already-terminal booking {}", bookingId);
            return;
        }

        // User-initiated cancel creates a cancellation row before payment peers finish.
        // Never notify BOOKING_EXPIRED in that case — customer should see cancelled, not expired.
        if ("EXPIRED".equalsIgnoreCase(request.getBookingStatus())
                && bookingCancellationRepository.existsByBooking_Id(bookingId)) {
            if (saved.getStatus() == BookingStatus.EXPIRED) {
                saved.setStatus(BookingStatus.CANCELLED);
                if (saved.getCancelledAt() == null) {
                    saved.setCancelledAt(LocalDateTime.now());
                }
                bookingRepository.save(saved);
            }
            log.info("[BookingService] Payment-sync suppressed BOOKING_EXPIRED for booking {} (cancellation exists)",
                    bookingId);
            return;
        }

        resolveSyncEventType(request).ifPresent(eventType -> {
            if (booking.getGuests() != null) {
                booking.getGuests().size();
            }
            bookingEventPublisher.publish(eventType, saved);
        });
    }

    /**
     * Payment-driven transitions are the normal path to a confirmed or dropped
     * booking, so they carry the customer-facing notification rather than the
     * admin {@code confirm}/{@code cancel} endpoints.
     */
    private Optional<EventType> resolveSyncEventType(SyncBookingPaymentRequest request) {
        String bookingStatus = request.getBookingStatus();
        if (bookingStatus == null) {
            return Optional.empty();
        }
        return switch (bookingStatus.toUpperCase()) {
            case "CONFIRMED" -> Optional.of(EventType.BOOKING_CONFIRMED);
            case "CANCELLED" -> Optional.of(EventType.BOOKING_CANCELLED);
            case "EXPIRED" -> Optional.of(EventType.BOOKING_EXPIRED);
            default -> Optional.empty();
        };
    }

    private void releaseAvailabilityQuietly(Booking booking) {
        try {
            roomClient.releaseAvailability(booking.getRoomId(), ReleaseAvailabilityRequest.builder()
                    .checkInDate(booking.getCheckInDate())
                    .checkOutDate(booking.getCheckOutDate())
                    .quantity(1)
                    .bookingCode(booking.getBookingCode())
                    .build());
        } catch (Exception e) {
            log.error("[BookingService] Failed to release availability on payment-sync for booking {}: {}",
                    booking.getId(), e.getMessage());
        }
    }

    @Override
    @Scheduled(fixedRate = 60000)
    public void cancelExpiredBookings() {
        log.info("[Scheduler] Starting check for expired PENDING/WAITING_PAYMENT bookings...");

        List<Booking> expiredBookings = bookingRepository.findExpiredBookings(
                List.of(BookingStatus.PENDING, BookingStatus.WAITING_PAYMENT), LocalDateTime.now());

        for (Booking booking : expiredBookings) {
            try {
                self.cancelSingleExpiredBooking(booking);
            } catch (Exception e) {
                log.error(
                        "[Scheduler] Failed to cancel expired booking ID: {}. Will retry in next run. Error: {}",
                        booking.getId(), e.getMessage());
            }
        }
    }

    @Override
    public void markNoShowBookings() {
        LocalDate today = LocalDate.now();
        List<Booking> candidates = bookingRepository.findNoShowCandidates(BookingStatus.CONFIRMED, today);
        log.info("[Scheduler] Found {} no-show candidate(s) before {}", candidates.size(), today);

        for (Booking booking : candidates) {
            try {
                self.markSingleNoShow(booking.getId());
            } catch (Exception e) {
                log.error(
                        "[Scheduler] Failed to mark no-show for booking ID: {}. Will retry next run. Error: {}",
                        booking.getId(), e.getMessage());
            }
        }
    }

    /**
     * Marks a CONFIRMED booking past check-out as NO_SHOW, releases inventory,
     * writes a non-refundable cancellation audit row, and publishes BOOKING_NO_SHOW.
     */
    @Transactional
    public void markSingleNoShow(Long bookingId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found with id: " + bookingId));

        if (booking.getStatus() != BookingStatus.CONFIRMED) {
            log.info("[Scheduler] Skip no-show booking {} — status is {}", bookingId, booking.getStatus());
            return;
        }
        if (!booking.getCheckOutDate().isBefore(LocalDate.now())) {
            log.info("[Scheduler] Skip no-show booking {} — check-out not yet past", bookingId);
            return;
        }
        if (bookingCancellationRepository.existsByBooking_Id(bookingId)) {
            log.info("[Scheduler] Skip no-show booking {} — cancellation already exists", bookingId);
            return;
        }

        releaseAvailabilityOrFail(booking);

        booking.setStatus(BookingStatus.NO_SHOW);
        booking.setCancelledAt(LocalDateTime.now());
        Booking saved = bookingRepository.saveAndFlush(booking);

        BigDecimal fee = saved.getTotalAmount() != null ? saved.getTotalAmount() : BigDecimal.ZERO;
        BookingCancellation cancellation = BookingCancellation.builder()
                .booking(saved)
                .cancelledByUserId(0L)
                .cancelledByRole(CancelledByRole.SYSTEM)
                .cancellationType(CancellationType.NO_SHOW_CANCELLED)
                .cancellationReason("Automatic no-show: guest did not check in before check-out date")
                .cancellationPolicySnapshot(saved.getCancellationPolicySnapshot())
                .refundable(false)
                .cancellationFeeAmount(fee)
                .refundAmount(BigDecimal.ZERO)
                .refundStatus(RefundStatus.NOT_REQUIRED)
                .status(CancellationStatus.COMPLETED)
                .cancelledAt(LocalDateTime.now())
                .build();
        bookingCancellationRepository.saveAndFlush(cancellation);

        bookingEventPublisher.publish(EventType.BOOKING_NO_SHOW, saved);
        log.info("[Scheduler] Booking {} marked NO_SHOW; inventory released.", saved.getBookingCode());
    }

    private void releaseAvailabilityOrFail(Booking booking) {
        roomClient.releaseAvailability(booking.getRoomId(), ReleaseAvailabilityRequest.builder()
                .checkInDate(booking.getCheckInDate())
                .checkOutDate(booking.getCheckOutDate())
                .quantity(1)
                .bookingCode(booking.getBookingCode())
                .build());
    }

    /**
     * The hotel name is presentation only — a booking response is still useful
     * without it, and clients fall back to "Hotel #id" — so a hotel-service
     * hiccup must never fail the booking call itself.
     */
    private String fetchHotelNameQuietly(Long hotelId) {
        if (hotelId == null) {
            return null;
        }
        try {
            HotelSummaryResponse hotel = hotelClient.getHotelById(hotelId);
            return hotel == null ? null : hotel.getName();
        } catch (Exception e) {
            log.warn("[BookingService] Failed to retrieve hotel name for hotel ID {}: {}", hotelId, e.getMessage());
            return null;
        }
    }

    /** One lookup per distinct hotel, so a list of bookings is not N calls. */
    private Map<Long, String> fetchHotelNamesQuietly(List<Booking> bookings) {
        Map<Long, String> hotelNames = new HashMap<>();
        bookings.stream()
                .map(Booking::getHotelId)
                .filter(Objects::nonNull)
                .distinct()
                .forEach(id -> hotelNames.put(id, fetchHotelNameQuietly(id)));
        return hotelNames;
    }

    private RoomSummaryResponse fetchRoomSummaryQuietly(Long roomId) {
        try {
            return roomClient.getRoomById(roomId).getData();
        } catch (Exception e) {
            log.warn("[BookingService] Failed to retrieve room details for response mapping. Room ID: {} | Error: {}",
                    roomId, e.getMessage());
            return null;
        }
    }

    private Booking getBookingOrThrow(Long bookingId) {
        return bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found with id: " + bookingId));
    }

    private Booking getBookingForUpdateOrThrow(Long bookingId) {
        return bookingRepository.findByIdForUpdate(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found with id: " + bookingId));
    }

    private InternalPaymentResponse requirePaidPayment(Booking booking, String paymentReference) {
        InternalPaymentResponse payment;
        try {
            payment = paymentInternalClient.getByBookingId(booking.getId());
        } catch (FeignException.NotFound | ResourceNotFoundException ex) {
            throw new BadRequestException("No verified payment exists for this booking");
        } catch (Exception ex) {
            log.error("[BookingService] Payment verification failed for booking {}: {}",
                    booking.getId(), ex.getMessage());
            throw new BadRequestException("Unable to verify payment right now");
        }

        if (payment == null || !"PAID".equalsIgnoreCase(payment.getStatus())) {
            throw new BadRequestException("Booking payment has not been verified as PAID");
        }
        if (!Objects.equals(payment.getBookingId(), booking.getId())
                || !Objects.equals(payment.getBookingCode(), booking.getBookingCode())
                || !Objects.equals(payment.getUserId(), booking.getUserId())
                || !Objects.equals(payment.getHotelId(), booking.getHotelId())
                || !Objects.equals(payment.getRoomId(), booking.getRoomId())) {
            log.error("[BookingService] Payment {} does not belong to booking {}", payment.getId(), booking.getId());
            throw new BadRequestException("Verified payment does not match this booking");
        }
        if (payment.getAmount() == null || booking.getTotalAmount() == null
                || payment.getAmount().compareTo(booking.getTotalAmount()) != 0
                || payment.getCurrency() == null || booking.getCurrency() == null
                || !payment.getCurrency().equalsIgnoreCase(booking.getCurrency())) {
            throw new BadRequestException("Verified payment amount or currency does not match this booking");
        }
        if (paymentReference != null && !paymentReference.isBlank()
                && !paymentReference.trim().equalsIgnoreCase(payment.getPaymentCode())) {
            throw new BadRequestException("Payment reference does not match the verified payment");
        }
        return payment;
    }

    private RoomUnitSummaryResponse validateRoomUnitForBooking(
            Booking booking,
            Long roomUnitId,
            String requiredStatus
    ) {
        RoomUnitSummaryResponse unit;
        try {
            unit = roomClient.getRoomUnit(roomUnitId);
        } catch (Exception ex) {
            log.warn("[BookingService] Failed to validate room unit {} for booking {}: {}",
                    roomUnitId, booking.getId(), ex.getMessage());
            throw new BadRequestException("Assigned room unit could not be verified");
        }

        if (unit == null || !Objects.equals(unit.getId(), roomUnitId)
                || !Objects.equals(unit.getRoomId(), booking.getRoomId())
                || !Objects.equals(unit.getHotelId(), booking.getHotelId())) {
            throw new BadRequestException("Assigned room unit does not belong to this booking's room and hotel");
        }
        if (unit.getStatus() == null || !requiredStatus.equalsIgnoreCase(unit.getStatus())) {
            throw new BadRequestException(
                    "Assigned room unit must be " + requiredStatus + " (current status: " + unit.getStatus() + ")");
        }
        return unit;
    }

    private void registerRoomUnitRollback(Long roomUnitId, String rollbackStatus, String operation) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status != STATUS_ROLLED_BACK) {
                    return;
                }
                try {
                    roomClient.updateRoomUnitStatus(roomUnitId, rollbackStatus);
                    log.warn("[BookingService] Compensated room unit {} back to {} after {} rollback",
                            roomUnitId, rollbackStatus, operation);
                } catch (Exception ex) {
                    log.error("[BookingService] Failed to compensate room unit {} after {} rollback: {}",
                            roomUnitId, operation, ex.getMessage());
                }
            }
        });
    }

    private void validateCreateRequest(CreateBookingRequest request) {
        if (!request.getCheckOutDate().isAfter(request.getCheckInDate())) {
            throw new BadRequestException("Check-out date must be after check-in date (minimum 1 night)");
        }

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof UserPrincipal principal) {
            if ("CUSTOMER".equalsIgnoreCase(principal.getRole())) {
                Long authenticatedUserId = principal.getUserId();
                if (request.getUserId() == null || !request.getUserId().equals(authenticatedUserId)) {
                    throw new BadRequestException(
                            "userId in request must match the authenticated customer (expected "
                                    + authenticatedUserId + ")");
                }
                // Bind again so downstream never uses a spoofed value.
                request.setUserId(authenticatedUserId);
            }
        }
    }

    private void validateRoomCapacity(RoomSummaryResponse room, CreateBookingRequest request) {
        int totalGuests = request.getAdultCount() + request.getChildCount();
        if (room.getCapacityAdult() != null && request.getAdultCount() > room.getCapacityAdult()) {
            throw new BadRequestException("Adult count exceeds room capacity");
        }
        if (room.getCapacityChild() != null && request.getChildCount() > room.getCapacityChild()) {
            throw new BadRequestException("Child count exceeds room capacity");
        }
        if (room.getMaxOccupancy() != null && totalGuests > room.getMaxOccupancy()) {
            throw new BadRequestException("Guest count exceeds room max occupancy");
        }
    }

    private List<LocalDate> buildStayDates(LocalDate checkIn, LocalDate checkOut) {
        List<LocalDate> dates = new ArrayList<>();
        LocalDate cursor = checkIn;
        while (cursor.isBefore(checkOut)) {
            dates.add(cursor);
            cursor = cursor.plusDays(1);
        }
        return dates;
    }

    private void validateAvailability(List<LocalDate> stayDates, List<RoomAvailabilityResponse> availabilities) {
        if (availabilities == null || availabilities.size() != stayDates.size()) {
            throw new BadRequestException("Availability not found for all stay dates");
        }

        for (RoomAvailabilityResponse availability : availabilities) {
            if (availability.getAvailableInventory() == null || availability.getAvailableInventory() < 1) {
                throw new BadRequestException("Room is not available for date: " + availability.getAvailabilityDate());
            }
            String status = availability.getStatus();
            if ("CLOSED".equals(status) || "MAINTENANCE".equals(status) || "SOLD_OUT".equals(status)) {
                throw new BadRequestException("Room is not available for date: " + availability.getAvailabilityDate());
            }
        }
    }

    private BigDecimal calculateSubtotal(List<RoomPriceQuoteResponse> quotes) {
        return quotes.stream()
                .map(RoomPriceQuoteResponse::getPricePerNight)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private String generateBookingCode() {
        return "BK-" + java.time.LocalDate.now().toString().replace("-", "") + "-"
                + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    private void validateBookingOwnership(Booking booking) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AccessDeniedException("User is not authenticated");
        }

        Object principalObj = authentication.getPrincipal();
        if (!(principalObj instanceof UserPrincipal principal)) {
            log.warn("[BookingService] Authentication principal is not UserPrincipal: {}", principalObj);
            throw new AccessDeniedException("Invalid authentication details");
        }

        String role = principal.getRole() == null ? "" : principal.getRole().trim().toUpperCase();
        boolean allowed = switch (role) {
            case "ADMIN" -> true;
            case "RECEPTIONIST" -> principal.getHotelId() != null
                    && principal.getHotelId().equals(booking.getHotelId());
            case "CUSTOMER" -> principal.getUserId() != null
                    && principal.getUserId().equals(booking.getUserId());
            default -> false;
        };

        if (!allowed) {
            log.warn(
                    "[BookingService] Denied userId={} role={} hotelId={} access to bookingId={} ownerId={} hotelId={}",
                    principal.getUserId(), role, principal.getHotelId(), booking.getId(), booking.getUserId(),
                    booking.getHotelId());
            throw new AccessDeniedException("You are not authorized to access this booking");
        }
    }

    private void cancelPendingPaymentBeforeExpiry(Booking booking) {
        InternalPaymentResponse payment;
        try {
            payment = paymentInternalClient.getByBookingId(booking.getId());
        } catch (FeignException.NotFound | ResourceNotFoundException ex) {
            log.debug("[Scheduler] No payment found for expiring booking {}: {}",
                    booking.getId(), ex.getMessage());
            return;
        } catch (Exception ex) {
            throw new BadRequestException("Unable to verify payment before booking expiry");
        }

        if (payment == null || payment.getId() == null || payment.getStatus() == null) {
            return;
        }

        String paymentStatus = payment.getStatus().trim().toUpperCase();
        if ("PAID".equals(paymentStatus) || "REFUNDED".equals(paymentStatus)) {
            throw new BadRequestException("A settled payment prevents booking expiry");
        }
        if ("PENDING".equals(paymentStatus) || "FAILED".equals(paymentStatus)) {
            try {
                paymentInternalClient.cancel(payment.getId());
            } catch (Exception ex) {
                throw new BadRequestException("Failed to cancel pending payment before booking expiry");
            }
        }
    }

    /**
     * Payment bookkeeping for a stay that has already started or finished.
     *
     * <p>Unlike a terminal booking, a late {@code PAID} here is legitimate — the
     * guest may settle after check-in — so the payment status is recorded either
     * way. What never happens is a status change, an inventory release, or a
     * cancel/expire notification: the stay itself is a fact by now.
     */
    private void syncStayPaymentOnly(Booking booking, SyncBookingPaymentRequest request) {
        String incomingPaymentStatus = request.getPaymentStatus() == null
                ? ""
                : request.getPaymentStatus().trim().toUpperCase();

        if (!incomingPaymentStatus.isEmpty()) {
            booking.setPaymentStatus(PaymentStatus.valueOf(incomingPaymentStatus));
            if ("PAID".equals(incomingPaymentStatus)) {
                if (booking.getConfirmedAt() == null) {
                    booking.setConfirmedAt(request.getPaidAt() != null ? request.getPaidAt() : LocalDateTime.now());
                }
                booking.setHoldExpiresAt(null);
            }
            bookingRepository.save(booking);
        }

        log.info(
                "[BookingService] Preserved in-stay booking {} as {} while recording payment status {}",
                booking.getId(), booking.getStatus(), incomingPaymentStatus);
    }

    private void syncTerminalBookingPaymentOnly(Booking booking, SyncBookingPaymentRequest request) {
        String incomingPaymentStatus = request.getPaymentStatus() == null
                ? ""
                : request.getPaymentStatus().trim().toUpperCase();

        if ("PAID".equals(incomingPaymentStatus)) {
            log.error(
                    "[BookingService] Rejected PAID resurrection for terminal booking {} (status={}); payment reconciliation/refund is required",
                    booking.getId(), booking.getStatus());
            throw new BadRequestException("Terminal booking cannot be reactivated by a late payment");
        }

        if ("CANCELLED".equals(incomingPaymentStatus)
                || "EXPIRED".equals(incomingPaymentStatus)
                || "REFUNDED".equals(incomingPaymentStatus)) {
            booking.setPaymentStatus(PaymentStatus.valueOf(incomingPaymentStatus));
            if ("REFUNDED".equals(incomingPaymentStatus) && booking.getCancelledAt() == null) {
                booking.setCancelledAt(LocalDateTime.now());
            }
            bookingRepository.save(booking);
        }

        log.info(
                "[BookingService] Preserved terminal booking {} as {} while processing payment status {}",
                booking.getId(), booking.getStatus(), incomingPaymentStatus);
    }

    private CancellationPolicySnapshot captureRefundPolicy(Long roomId) {
        try {
            RefundPolicyResponse policy = roomClient.getRefundPolicy(roomId).getData();
            if (policy == null) {
                throw new BadRequestException("Refund policy missing for room id: " + roomId);
            }
            return CancellationPolicySnapshot.builder()
                    .roomId(policy.getRoomId())
                    .policyId(policy.getPolicyId())
                    .title(policy.getTitle())
                    .description(policy.getDescription())
                    .refundable(Boolean.TRUE.equals(policy.getIsRefundable()))
                    .freeCancelDays(policy.getFreeCancelDays() == null ? 0 : policy.getFreeCancelDays())
                    .feeType(policy.getFeeType() == null ? "FULL" : policy.getFeeType())
                    .feeValue(policy.getFeeValue())
                    .capturedAt(LocalDateTime.now())
                    .build();
        } catch (BadRequestException ex) {
            throw ex;
        } catch (ResourceNotFoundException | FeignException.NotFound ex) {
            // room-service answers 404 when the room has no active REFUND policy,
            // which CustomFeignErrorDecoder turns into ResourceNotFoundException.
            // The old catch-all turned that into "unable to load", which read as a
            // broken service and never told the admin what was actually missing.
            log.warn("[BookingService] Room {} has no active refund policy, so it cannot be booked yet", roomId);
            throw new BadRequestException(
                    "Room " + roomId + " has no active cancellation/refund policy yet. "
                            + "Add one to the room before it can be booked.");
        } catch (Exception ex) {
            log.error("[BookingService] Failed to load refund policy for room {}: {}", roomId, ex.getMessage());
            throw new BadRequestException("Unable to load the cancellation policy for this room right now. Please try again.");
        }
    }

    private String writePolicySnapshot(CancellationPolicySnapshot snapshot) {
        try {
            return objectMapper.writeValueAsString(snapshot);
        } catch (JsonProcessingException ex) {
            throw new BadRequestException("Failed to serialize cancellation policy snapshot");
        }
    }
}
