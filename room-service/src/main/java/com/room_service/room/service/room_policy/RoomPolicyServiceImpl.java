package com.room_service.room.service.room_policy;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.room_service.exception.BadRequestException;
import com.room_service.exception.ResourceNotFoundException;
import com.room_service.redis.RoomRedisService;
import com.room_service.room.dto.room_policy.CreateRoomPolicyRequest;
import com.room_service.room.dto.room_policy.RefundPolicyResponse;
import com.room_service.room.dto.room_policy.RoomPolicyGroupResponse;
import com.room_service.room.dto.room_policy.RoomPolicyResponse;
import com.room_service.room.dto.room_policy.UpdateRoomPolicyRequest;
import com.room_service.room.model.room_policy.RefundFeeType;
import com.room_service.room.mapper.RoomPolicyMapper;
import com.room_service.room.model.room.Room;
import com.room_service.room.model.room.RoomStatus;
import com.room_service.room.model.room_policy.RoomPolicy;
import com.room_service.room.model.room_policy.RoomPolicyStatus;
import com.room_service.room.model.room_policy.RoomPolicyType;
import com.room_service.room.repository.RoomPolicyRepository;
import com.room_service.room.repository.RoomRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RoomPolicyServiceImpl implements RoomPolicyService {

    private final RoomRepository roomRepository;
    private final RoomPolicyRepository roomPolicyRepository;
    private final RoomPolicyMapper roomPolicyMapper;
    private final RoomRedisService roomRedisService;

    @Override
    @Transactional
    public RoomPolicyResponse create(Long roomId, CreateRoomPolicyRequest request) {
        log.info("[RoomPolicyService] Creating policy '{}' for room ID: {}", request.getPolicyType(), roomId);

        Room room = getValidRoom(roomId);

        if (roomPolicyRepository.existsByRoom_IdAndPolicyTypeAndTitleAndStatus(
                roomId, request.getPolicyType(), request.getTitle(), RoomPolicyStatus.ACTIVE)) {
            log.warn("[RoomPolicyService] Duplicate policy {} with title '{}' for room ID: {}",
                    request.getPolicyType(), request.getTitle(), roomId);
            throw new BadRequestException("Policy with this type and title already exists for this room");
        }

        Integer displayOrder = request.getDisplayOrder();
        int activeCount = roomPolicyRepository.countByRoom_IdAndStatus(roomId, RoomPolicyStatus.ACTIVE);
        int maxAllowed = activeCount + 1;

        if (displayOrder == null || displayOrder > maxAllowed) {
            displayOrder = maxAllowed;
            log.debug("[RoomPolicyService] Auto-assigned/clamped displayOrder: {} for room ID: {}", displayOrder,
                    roomId);
        } else if (displayOrder < 1) {
            displayOrder = 1;
            roomPolicyRepository.shiftDisplayOrderUp(roomId, 1, RoomPolicyStatus.ACTIVE);
        } else {
            roomPolicyRepository.shiftDisplayOrderUp(roomId, displayOrder, RoomPolicyStatus.ACTIVE);
        }

        RoomPolicy policy = roomPolicyMapper.toEntity(room, request);
        policy.setDisplayOrder(displayOrder);

        RoomPolicy saved = roomPolicyRepository.save(policy);
        evictRoomCache(roomId);

        log.info("[RoomPolicyService] Created policy ID: {} for room ID: {}", saved.getId(), roomId);
        return roomPolicyMapper.toResponse(saved);
    }

    @Override
    public List<RoomPolicyResponse> getByRoomId(Long roomId) {
        log.info("[RoomPolicyService] Fetching policies for room ID: {}", roomId);
        getValidRoom(roomId);

        List<RoomPolicyResponse> policies = roomPolicyRepository
                .findByRoom_IdAndStatusOrderByDisplayOrderAsc(roomId, RoomPolicyStatus.ACTIVE)
                .stream()
                .map(roomPolicyMapper::toResponse)
                .toList();

        log.info("[RoomPolicyService] Retrieved {} policies for room ID: {}", policies.size(), roomId);
        return policies;
    }

    @Override
    public List<RoomPolicyGroupResponse> getGroupedByRoomId(Long roomId) {
        log.info("[RoomPolicyService] Fetching grouped policies for room ID: {}", roomId);

        List<RoomPolicyResponse> policies = getByRoomId(roomId);

        Map<RoomPolicyType, List<RoomPolicyResponse>> grouped = policies.stream()
                .collect(Collectors.groupingBy(
                        RoomPolicyResponse::getPolicyType,
                        LinkedHashMap::new,
                        Collectors.toList()));

        List<RoomPolicyGroupResponse> result = grouped.entrySet().stream()
                .map(e -> RoomPolicyGroupResponse.builder()
                        .policyType(e.getKey())
                        .items(e.getValue())
                        .build())
                .toList();

        log.info("[RoomPolicyService] Grouped into {} policy types for room ID: {}", result.size(), roomId);
        return result;
    }

    @Override
    @Transactional
    public RoomPolicyResponse update(Long policyId, UpdateRoomPolicyRequest request) {
        log.info("[RoomPolicyService] Updating policy ID: {}", policyId);

        RoomPolicy policy = getPolicyOrThrow(policyId);
        Long roomId = policy.getRoom().getId();

        if (request.getPolicyType() != null || request.getTitle() != null) {
            RoomPolicyType type = request.getPolicyType() != null ? request.getPolicyType() : policy.getPolicyType();
            String title = request.getTitle() != null ? request.getTitle() : policy.getTitle();

            if (roomPolicyRepository.existsByRoom_IdAndPolicyTypeAndTitleAndStatusAndIdNot(
                    roomId, type, title, RoomPolicyStatus.ACTIVE, policyId)) {
                throw new BadRequestException("Policy with this type and title already exists for this room");
            }
        }

        int oldOrder = policy.getDisplayOrder();
        Integer reqOrder = request.getDisplayOrder();

        if (reqOrder != null) {
            int activeCount = roomPolicyRepository.countByRoom_IdAndStatus(roomId, RoomPolicyStatus.ACTIVE);
            if (reqOrder < 1) {
                reqOrder = 1;
            } else if (reqOrder > activeCount) {
                reqOrder = activeCount;
            }
            request.setDisplayOrder(reqOrder);

            if (!reqOrder.equals(oldOrder)) {
                if (reqOrder < oldOrder) {
                    roomPolicyRepository.shiftOrderRangeUp(roomId, reqOrder, oldOrder, RoomPolicyStatus.ACTIVE);
                } else {
                    roomPolicyRepository.shiftOrderRangeDown(roomId, oldOrder, reqOrder, RoomPolicyStatus.ACTIVE);
                }
            }
        }

        roomPolicyMapper.updateEntityFromRequest(request, policy);
        RoomPolicy saved = roomPolicyRepository.save(policy);
        evictRoomCache(roomId);

        log.info("[RoomPolicyService] Updated policy ID: {}", policyId);
        return roomPolicyMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public void delete(Long policyId) {
        log.info("[RoomPolicyService] Soft-deleting policy ID: {}", policyId);

        RoomPolicy policy = getPolicyOrThrow(policyId);
        Long roomId = policy.getRoom().getId();
        int oldOrder = policy.getDisplayOrder();

        policy.setStatus(RoomPolicyStatus.INACTIVE);
        roomPolicyRepository.save(policy);

        // Tutup celah urutan kebijakan yang dinonaktifkan
        roomPolicyRepository.shiftDisplayOrderDown(roomId, oldOrder, RoomPolicyStatus.ACTIVE);

        evictRoomCache(roomId);

        log.info("[RoomPolicyService] Soft-deleted policy ID: {}", policyId);
    }

    @Override
    public RefundPolicyResponse getRefundPolicy(Long roomId) {
        var cached = roomRedisService.getRefundPolicy(roomId);
        if (cached.isPresent()) {
            log.debug("[RoomPolicyService] Cache HIT for refund policy, room ID: {}", roomId);
            return cached.get();
        }

        log.debug("[RoomPolicyService] Cache MISS for refund policy, room ID: {}", roomId);
        getValidRoom(roomId);
        RoomPolicy policy = roomPolicyRepository
                .findFirstByRoom_IdAndPolicyTypeAndStatusOrderByDisplayOrderAsc(
                        roomId, RoomPolicyType.REFUND, RoomPolicyStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No active REFUND policy found for room id: " + roomId));

        // Defensive defaults for rows created before structured fields existed.
        if (policy.getIsRefundable() == null) {
            policy.setIsRefundable(Boolean.FALSE);
        }
        if (policy.getFreeCancelDays() == null) {
            policy.setFreeCancelDays(0);
        }
        if (policy.getFeeType() == null) {
            policy.setFeeType(RefundFeeType.FULL);
        }

        RefundPolicyResponse response = roomPolicyMapper.toRefundResponse(policy);
        roomRedisService.cacheRefundPolicy(roomId, response);
        return response;
    }

    // ===================================================================================
    // PRIVATE HELPER METHODS (Murni Logika Bisnis & Database)
    // ===================================================================================

    private void evictRoomCache(Long roomId) {
        roomRedisService.deleteRoomById(roomId);
        roomRedisService.deleteRefundPolicy(roomId);
        log.debug("[RoomPolicyService] Invalidated room + refund-policy cache for room ID: {}", roomId);
    }

    private Room getValidRoom(Long roomId) {
        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> {
                    log.warn("[RoomPolicyService] Room not found: {}", roomId);
                    return new ResourceNotFoundException("Room not found with id: " + roomId);
                });

        if (room.getStatus() == RoomStatus.DELETED) {
            log.warn("[RoomPolicyService] Room is DELETED: {}", roomId);
            throw new ResourceNotFoundException("Room not found with id: " + roomId);
        }
        return room;
    }

    private RoomPolicy getPolicyOrThrow(Long policyId) {
        return roomPolicyRepository.findById(policyId)
                .orElseThrow(() -> {
                    log.warn("[RoomPolicyService] Policy not found: {}", policyId);
                    return new ResourceNotFoundException("Room policy not found with id: " + policyId);
                });
    }
}