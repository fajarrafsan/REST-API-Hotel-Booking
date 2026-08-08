package com.room_service.room.service.room_composition;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.room_service.exception.ResourceNotFoundException;
import com.room_service.redis.RoomRedisService;
import com.room_service.room.dto.room_composition.CreateRoomCompositionRequest;
import com.room_service.room.dto.room_composition.RoomCompositionResponse;
import com.room_service.room.dto.room_composition.UpdateRoomCompositionRequest;
import com.room_service.room.mapper.RoomCompositionMapper;
import com.room_service.room.model.room.Room;
import com.room_service.room.model.room.RoomStatus;
import com.room_service.room.model.room_composition.RoomAreaType;
import com.room_service.room.model.room_composition.RoomComposition;
import com.room_service.room.repository.RoomCompositionRepository;
import com.room_service.room.repository.RoomRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RoomCompositionServiceImpl implements RoomCompositionService {
    private final RoomRepository roomRepository;
    private final RoomCompositionRepository roomCompositionRepository;
    private final RoomCompositionMapper roomCompositionMapper;
    private final RoomRedisService roomRedisService;

    @Override
    @Transactional
    public RoomCompositionResponse create(Long roomId, CreateRoomCompositionRequest request) {
        log.info("[RoomCompositionService] Creating composition for room ID: {}, areaType: {}", roomId,
                request.getAreaType());

        Room room = getValidRoom(roomId);

        Integer displayOrder = request.getDisplayOrder();
        int totalItems = roomCompositionRepository.countByRoom_IdAndAreaTypeAndDeletedFalse(roomId,
                request.getAreaType());
        int maxAllowed = totalItems + 1; // Untuk item baru, batas maksimal adalah N + 1

        if (displayOrder == null || displayOrder > maxAllowed) {
            // Jika tidak diisi atau melebihi batas -> clamp otomatis ke urutan paling akhir
            // (max + 1)
            displayOrder = maxAllowed;
            log.debug("[RoomCompositionService] Auto-assigned/clamped displayOrder: {} for room ID: {}, areaType: {}",
                    displayOrder, roomId, request.getAreaType());
        } else if (displayOrder < 1) {
            displayOrder = 1;
            roomCompositionRepository.shiftDisplayOrderUp(roomId, request.getAreaType(), 1);
        } else {
            // Jika disisipkan di tengah -> geser item lain
            roomCompositionRepository.shiftDisplayOrderUp(roomId, request.getAreaType(), displayOrder);
            log.debug("[RoomCompositionService] Auto-shifted existing displayOrder >= {} for room ID: {}, areaType: {}",
                    displayOrder, roomId, request.getAreaType());
        }

        RoomComposition composition = roomCompositionMapper.toEntity(room, request);
        composition.setDisplayOrder(displayOrder);

        RoomComposition saved = roomCompositionRepository.save(composition);
        evictRoomCompositionCache(roomId);

        log.info(
                "[RoomCompositionService] Successfully created composition ID: {} for room ID: {} with displayOrder: {}",
                saved.getId(), roomId, displayOrder);
        return roomCompositionMapper.toResponse(saved);
    }

    @Override
    public List<RoomCompositionResponse> getByRoomId(Long roomId) {
        log.info("[RoomCompositionService] Fetching compositions for room ID: {}", roomId);
        getValidRoom(roomId);

        return roomRedisService.getRoomCompositions(roomId)
                .orElseGet(() -> {
                    log.debug("[RoomCompositionService] Cache MISS for room compositions, room ID: {}", roomId);

                    List<RoomCompositionResponse> compositions = roomCompositionRepository
                            .findByRoom_IdAndDeletedFalseOrderByAreaTypeAscDisplayOrderAsc(roomId)
                            .stream()
                            .map(roomCompositionMapper::toResponse)
                            .toList();

                    roomRedisService.cacheRoomCompositions(roomId, compositions);

                    log.info("[RoomCompositionService] Successfully retrieved {} compositions for room ID: {}",
                            compositions.size(), roomId);
                    return compositions;
                });
    }

    @Override
    @Transactional
    public RoomCompositionResponse update(Long compositionId, UpdateRoomCompositionRequest request) {
        log.info("[RoomCompositionService] Updating composition ID: {}", compositionId);

        RoomComposition composition = getCompositionOrThrow(compositionId);
        Long roomId = composition.getRoom().getId();

        RoomAreaType oldArea = composition.getAreaType();
        RoomAreaType newArea = request.getAreaType() != null ? request.getAreaType() : oldArea;

        int oldOrder = composition.getDisplayOrder();
        Integer reqOrder = request.getDisplayOrder();

        int totalItemsInNewArea = roomCompositionRepository.countByRoom_IdAndAreaTypeAndDeletedFalse(roomId, newArea);
        int maxAllowed = oldArea.equals(newArea) ? totalItemsInNewArea : totalItemsInNewArea + 1;

        if (reqOrder != null) {
            if (reqOrder < 1) {
                reqOrder = 1;
            } else if (reqOrder > maxAllowed) {
                reqOrder = maxAllowed;
            }
            request.setDisplayOrder(reqOrder);
        }

        if (oldArea.equals(newArea)) {
            // Kasus 1: Perubahan order di areaType yang SAMA
            if (reqOrder != null && !reqOrder.equals(oldOrder)) {
                if (reqOrder < oldOrder) {
                    // Bergerak NAIK (misal 3 -> 2): dorong item di rentang [reqOrder..oldOrder-1]
                    // sebesar +1
                    roomCompositionRepository.shiftOrderRangeUp(roomId, oldArea, reqOrder, oldOrder);
                } else {
                    // Bergerak TURUN (misal 2 -> 3): tarik item di rentang [oldOrder+1..reqOrder]
                    // sebesar -1 (isi celah)
                    roomCompositionRepository.shiftOrderRangeDown(roomId, oldArea, oldOrder, reqOrder);
                }
            }
        } else {
            // Kasus 2: Pindah ke areaType LAIN (misal BEDROOM -> BATHROOM)
            // 1. Tutup celah di area lama
            roomCompositionRepository.shiftDisplayOrderDown(roomId, oldArea, oldOrder);

            // 2. Buat ruang atau ditaruh di akhir di area baru
            int targetOrder = reqOrder != null ? reqOrder : nextDisplayOrder(roomId, newArea);
            roomCompositionRepository.shiftDisplayOrderUp(roomId, newArea, targetOrder);
            request.setDisplayOrder(targetOrder);
        }

        roomCompositionMapper.updateEntityFromRequest(request, composition);
        RoomComposition saved = roomCompositionRepository.save(composition);
        evictRoomCompositionCache(roomId);

        log.info("[RoomCompositionService] Successfully updated composition ID: {}", compositionId);
        return roomCompositionMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public void delete(Long compositionId) {
        log.info("[RoomCompositionService] Soft-deleting composition ID: {}", compositionId);

        RoomComposition composition = getCompositionOrThrow(compositionId);
        Long roomId = composition.getRoom().getId();

        composition.setDeleted(true);
        roomCompositionRepository.save(composition);

        // Tutup celah urutan yang ditinggalkan oleh item yang
        // dihapus
        roomCompositionRepository.shiftDisplayOrderDown(roomId, composition.getAreaType(),
                composition.getDisplayOrder());

        evictRoomCompositionCache(roomId);

        log.info("[RoomCompositionService] Successfully soft-deleted composition ID: {}", compositionId);
    }

    // ===================================================================================
    // PRIVATE HELPER METHODS
    // ===================================================================================

    private void evictRoomCompositionCache(Long roomId) {
        roomRedisService.deleteRoomCompositions(roomId);
        log.debug("[RoomCompositionService] Cache invalidated for room compositions, room ID: {}", roomId);
    }

    private Integer nextDisplayOrder(Long roomId, RoomAreaType areaType) {
        return roomCompositionRepository.findMaxDisplayOrderByRoomIdAndAreaType(roomId, areaType) + 1;
    }

    private Room getValidRoom(Long roomId) {
        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> {
                    log.warn("[RoomCompositionService] Validation failed: Room not found with ID: {}", roomId);
                    return new ResourceNotFoundException("Room not found with id: " + roomId);
                });

        if (room.getStatus() == RoomStatus.DELETED) {
            log.warn("[RoomCompositionService] Validation failed: Room ID {} is DELETED", roomId);
            throw new ResourceNotFoundException("Room not found with id: " + roomId);
        }
        return room;
    }

    private RoomComposition getCompositionOrThrow(Long compositionId) {
        return roomCompositionRepository.findById(compositionId)
                .orElseThrow(() -> {
                    log.warn("[RoomCompositionService] Operation failed: Composition not found with ID: {}",
                            compositionId);
                    return new ResourceNotFoundException("Room composition not found with id: " + compositionId);
                });
    }
}
