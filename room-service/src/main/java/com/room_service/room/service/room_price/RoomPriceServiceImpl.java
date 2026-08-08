package com.room_service.room.service.room_price;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.room_service.exception.BadRequestException;
import com.room_service.exception.ResourceNotFoundException;
import com.room_service.redis.RoomPriceRedisService;
import com.room_service.room.dto.room_price.CreateRoomPriceRequest;
import com.room_service.room.dto.room_price.RoomPriceQuoteResponse;
import com.room_service.room.dto.room_price.RoomPriceResponse;
import com.room_service.room.dto.room_price.UpdateRoomPriceRequest;
import com.room_service.room.mapper.RoomPriceMapper;
import com.room_service.room.model.room.Room;
import com.room_service.room.model.room.RoomStatus;
import com.room_service.room.model.room_price.RoomPrice;
import com.room_service.room.model.room_price.RoomPriceStatus;
import com.room_service.room.repository.RoomPriceRepository;
import com.room_service.room.repository.RoomRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RoomPriceServiceImpl implements RoomPriceService {

    private final RoomRepository roomRepository;
    private final RoomPriceRepository roomPriceRepository;
    private final RoomPriceMapper roomPriceMapper;
    private final RoomPriceRedisService roomPriceRedisService;

    @Override
    @Transactional
    public RoomPriceResponse create(Long roomId, CreateRoomPriceRequest request) {
        log.info("[RoomPriceService] Creating price override for room ID: {} ({} to {})",
                roomId, request.getStartDate(), request.getEndDate());

        Room room = validateRoom(roomId);
        validateDateRange(request.getStartDate(), request.getEndDate());

        if (overlapExists(roomId, request.getStartDate(), request.getEndDate())) {
            log.warn("[RoomPriceService] Date range overlap detected for room ID: {}", roomId);
            throw new BadRequestException("Room price range overlaps with existing price");
        }

        RoomPrice saved = roomPriceRepository.saveAndFlush(roomPriceMapper.toEntity(room, request));
        evictRoomPriceCache(roomId);

        log.info("[RoomPriceService] Successfully created price override ID: {} for room ID: {}", saved.getId(),
                roomId);
        return roomPriceMapper.toResponse(saved);
    }

    @Override
    public List<RoomPriceResponse> getByRoomId(Long roomId) {
        log.info("[RoomPriceService] Fetching price overrides for room ID: {}", roomId);
        validateRoom(roomId);

        return roomPriceRedisService.getRoomPrices(roomId)
                .orElseGet(() -> {
                    log.debug("[RoomPriceService] Cache MISS for room prices, room ID: {}", roomId);
                    List<RoomPriceResponse> prices = roomPriceRepository
                            .findByRoom_IdAndStatusOrderByStartDateAsc(roomId, RoomPriceStatus.ACTIVE)
                            .stream()
                            .map(roomPriceMapper::toResponse)
                            .toList();
                    roomPriceRedisService.cacheRoomPrices(roomId, prices);
                    log.info("[RoomPriceService] Successfully retrieved {} price overrides for room ID: {}",
                            prices.size(), roomId);
                    return prices;
                });
    }

    @Override
    public RoomPriceQuoteResponse quote(Long roomId, LocalDate date) {
        log.info("[RoomPriceService] Quoting price for room ID: {} on date: {}", roomId, date);

        if (date == null) {
            throw new BadRequestException("Date is required");
        }

        Room room = validateRoom(roomId);

        return roomPriceRedisService.getRoomPriceQuote(roomId, date)
                .orElseGet(() -> {
                    log.debug("[RoomPriceService] Cache MISS for price quote, room ID: {} on date: {}", roomId, date);

                    RoomPrice priceOverride = roomPriceRepository
                            .findFirstByRoom_IdAndStatusAndStartDateLessThanEqualAndEndDateGreaterThanEqualOrderByStartDateDesc(
                                    roomId,
                                    RoomPriceStatus.ACTIVE,
                                    date,
                                    date)
                            .orElse(null);

                    RoomPriceQuoteResponse quote = roomPriceMapper.toQuoteResponse(room, date, priceOverride);
                    roomPriceRedisService.cacheRoomPriceQuote(roomId, date, quote);

                    log.info("[RoomPriceService] Price quote for room ID: {} on {}: {} (override: {})",
                            roomId, date, quote.getPricePerNight(), quote.isFromOverride());

                    return quote;
                });
    }

    @Override
    @Transactional
    public RoomPriceResponse update(Long priceId, UpdateRoomPriceRequest request) {
        log.info("[RoomPriceService] Updating price override ID: {}", priceId);

        RoomPrice price = roomPriceRepository.findById(priceId)
                .orElseThrow(() -> {
                    log.warn("[RoomPriceService] Update failed: Price override not found with ID: {}", priceId);
                    return new ResourceNotFoundException("Room price not found with id: " + priceId);
                });

        LocalDate startDate = request.getStartDate() != null ? request.getStartDate() : price.getStartDate();
        LocalDate endDate = request.getEndDate() != null ? request.getEndDate() : price.getEndDate();

        validateDateRange(startDate, endDate);

        if ((request.getStartDate() != null || request.getEndDate() != null)
                && overlapExistsExcludingId(price.getRoom().getId(), priceId, startDate, endDate)) {
            log.warn("[RoomPriceService] Update failed: Date range overlap for price override ID: {}", priceId);
            throw new BadRequestException("Room price range overlaps with existing price");
        }

        roomPriceMapper.updateEntityFromRequest(request, price);

        RoomPrice saved = roomPriceRepository.saveAndFlush(price);
        evictRoomPriceCache(price.getRoom().getId());

        log.info("[RoomPriceService] Successfully updated price override ID: {}", priceId);
        return roomPriceMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public void delete(Long priceId) {
        log.info("[RoomPriceService] Soft-deleting price override ID: {}", priceId);

        RoomPrice price = roomPriceRepository.findById(priceId)
                .orElseThrow(() -> {
                    log.warn("[RoomPriceService] Delete failed: Price override not found with ID: {}", priceId);
                    return new ResourceNotFoundException("Room price not found with id: " + priceId);
                });

        price.setStatus(RoomPriceStatus.INACTIVE);

        roomPriceRepository.saveAndFlush(price);
        evictRoomPriceCache(price.getRoom().getId());

        log.info("[RoomPriceService] Successfully soft-deleted price override ID: {}", priceId);
    }

    // ===================================================================================
    // PRIVATE HELPER METHODS
    // ===================================================================================

    private Room validateRoom(Long roomId) {
        if (roomId == null) {
            throw new BadRequestException("Room id must not be null");
        }

        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> {
                    log.warn("[RoomPriceService] Validation failed: Room not found with ID: {}", roomId);
                    return new ResourceNotFoundException("Room not found with id: " + roomId);
                });

        if (room.getStatus() == RoomStatus.DELETED) {
            log.warn("[RoomPriceService] Validation failed: Room ID {} is DELETED", roomId);
            throw new ResourceNotFoundException("Room not found with id: " + roomId);
        }

        return room;
    }

    private void validateDateRange(LocalDate startDate, LocalDate endDate) {
        if (startDate == null || endDate == null) {
            throw new BadRequestException("Start date and end date are required");
        }

        if (startDate.isAfter(endDate)) {
            throw new BadRequestException("Start date cannot be after end date");
        }
    }

    private boolean overlapExists(Long roomId, LocalDate startDate, LocalDate endDate) {
        return roomPriceRepository.existsByRoom_IdAndStatusAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                roomId,
                RoomPriceStatus.ACTIVE,
                endDate,
                startDate);
    }

    private boolean overlapExistsExcludingId(Long roomId, Long priceId, LocalDate startDate, LocalDate endDate) {
        return roomPriceRepository.existsOverlappingPriceExcludingId(
                roomId,
                priceId,
                RoomPriceStatus.ACTIVE,
                startDate,
                endDate);
    }

    private void evictRoomPriceCache(Long roomId) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    roomPriceRedisService.deleteRoomPrices(roomId);
                    roomPriceRedisService.deleteAllRoomPriceQuotes(roomId);
                    log.debug("[RoomPriceService] Cache evicted AFTER commit for room prices, room ID: {}", roomId);
                }
            });
        } else {
            roomPriceRedisService.deleteRoomPrices(roomId);
            roomPriceRedisService.deleteAllRoomPriceQuotes(roomId);
        }
    }
}
