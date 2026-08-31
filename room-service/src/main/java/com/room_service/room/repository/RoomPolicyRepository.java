package com.room_service.room.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.room_service.room.model.room_policy.RoomPolicy;
import com.room_service.room.model.room_policy.RoomPolicyStatus;
import com.room_service.room.model.room_policy.RoomPolicyType;

public interface RoomPolicyRepository extends JpaRepository<RoomPolicy, Long> {

        boolean existsByRoom_Id(Long roomId);

        List<RoomPolicy> findByRoom_IdAndStatusOrderByDisplayOrderAsc(Long roomId, RoomPolicyStatus status);

        Optional<RoomPolicy> findFirstByRoom_IdAndPolicyTypeAndStatusOrderByDisplayOrderAsc(
                        Long roomId, RoomPolicyType policyType, RoomPolicyStatus status);

        Optional<RoomPolicy> findByRoom_IdAndPolicyTypeAndTitleAndStatus(
                        Long roomId, RoomPolicyType policyType, String title, RoomPolicyStatus status);

        boolean existsByRoom_IdAndPolicyTypeAndTitleAndStatus(
                        Long roomId, RoomPolicyType policyType, String title, RoomPolicyStatus status);

        boolean existsByRoom_IdAndPolicyTypeAndTitleAndStatusAndIdNot(
                        Long roomId, RoomPolicyType policyType, String title, RoomPolicyStatus status, Long id);

        int countByRoom_IdAndStatus(Long roomId, RoomPolicyStatus status);

        @Modifying(clearAutomatically = true, flushAutomatically = true)
        @Query("UPDATE RoomPolicy rp SET rp.displayOrder = rp.displayOrder + 1 WHERE rp.room.id = :roomId AND rp.status = :status AND rp.displayOrder >= :fromOrder")
        void shiftDisplayOrderUp(@Param("roomId") Long roomId, @Param("fromOrder") int fromOrder,
                        @Param("status") RoomPolicyStatus status);

        @Modifying(clearAutomatically = true, flushAutomatically = true)
        @Query("UPDATE RoomPolicy rp SET rp.displayOrder = rp.displayOrder - 1 WHERE rp.room.id = :roomId AND rp.status = :status AND rp.displayOrder > :fromOrder")
        void shiftDisplayOrderDown(@Param("roomId") Long roomId, @Param("fromOrder") int fromOrder,
                        @Param("status") RoomPolicyStatus status);

        @Modifying(clearAutomatically = true, flushAutomatically = true)
        @Query("UPDATE RoomPolicy rp SET rp.displayOrder = rp.displayOrder + 1 WHERE rp.room.id = :roomId AND rp.status = :status AND rp.displayOrder >= :startOrder AND rp.displayOrder < :endOrder")
        void shiftOrderRangeUp(@Param("roomId") Long roomId, @Param("startOrder") int startOrder,
                        @Param("endOrder") int endOrder, @Param("status") RoomPolicyStatus status);

        @Modifying(clearAutomatically = true, flushAutomatically = true)
        @Query("UPDATE RoomPolicy rp SET rp.displayOrder = rp.displayOrder - 1 WHERE rp.room.id = :roomId AND rp.status = :status AND rp.displayOrder > :startOrder AND rp.displayOrder <= :endOrder")
        void shiftOrderRangeDown(@Param("roomId") Long roomId, @Param("startOrder") int startOrder,
                        @Param("endOrder") int endOrder, @Param("status") RoomPolicyStatus status);
}
