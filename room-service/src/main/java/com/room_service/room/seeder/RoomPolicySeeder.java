package com.room_service.room.seeder;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import com.room_service.room.model.room.Room;
import com.room_service.room.model.room_policy.RefundFeeType;
import com.room_service.room.model.room_policy.RoomPolicy;
import com.room_service.room.model.room_policy.RoomPolicyStatus;
import com.room_service.room.model.room_policy.RoomPolicyType;
import com.room_service.room.repository.RoomPolicyRepository;
import com.room_service.room.repository.RoomRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Seeder untuk tabel {@code room_policies}.
 *
 * <p>
 * Berjalan terakhir (@Order 9). Membuat kebijakan kamar (check-in/out,
 * smoke, refund, breakfast, pet, extra bed, dsb) untuk setiap kamar.
 * Pola kebijakan ditentukan dari nama kamar: semua kamar mendapat
 * CHECK_IN/CHECK_OUT/GENERAL/SMOKING/REFUND, sedangkan BREAKFAST/PET/
 * EXTRA_BED/CHILD hanya untuk tipe kamar yang sesuai.
 * </p>
 *
 * <p>
 * Menambah kebijakan hanya untuk kamar yang belum memiliki data kebijakan,
 * sehingga aman dijalankan ulang ketika hotel dan kamar baru ditambahkan.
 * </p>
 */
@Component
@ConditionalOnProperty(name = "app.seeder.enabled", havingValue = "true")
@Order(9)
@RequiredArgsConstructor
@Slf4j
public class RoomPolicySeeder implements CommandLineRunner {

        private final RoomPolicyRepository roomPolicyRepository;
        private final RoomRepository roomRepository;
        private final JdbcTemplate jdbcTemplate;

        /**
         * Entry point seeder: buat kebijakan untuk semua kamar.
         */
        @Override
        public void run(String... args) {
                // Ambil semua kamar dari database
                List<Map<String, Object>> roomRows = jdbcTemplate.queryForList(
                                "SELECT id, room_name FROM rooms ORDER BY hotel_id, id");

                if (roomRows.isEmpty()) {
                        log.warn("[Seeder] No rooms found, skipping room policy seed");
                        return;
                }

                List<RoomPolicy> allPolicies = new ArrayList<>();
                int total = 0;
                int seededRooms = 0;

                for (Map<String, Object> row : roomRows) {
                        Long roomId = ((Number) row.get("id")).longValue();
                        String roomName = (String) row.get("room_name");

                        if (roomPolicyRepository.existsByRoom_Id(roomId)) {
                                continue;
                        }

                        Room room = roomRepository.findById(roomId).orElse(null);
                        if (room == null) {
                                continue;
                        }

                        List<RoomPolicy> policies = buildPolicies(room, roomName);
                        allPolicies.addAll(policies);
                        total += policies.size();
                        seededRooms++;
                }

                roomPolicyRepository.saveAll(allPolicies);
                log.info("[Seeder] Seeded {} room policies for {} new rooms", total, seededRooms);
        }

        /**
         * Membangun daftar kebijakan untuk satu kamar berdasarkan pola nama kamar.
         */
        private List<RoomPolicy> buildPolicies(Room room, String roomName) {
                List<RoomPolicy> policies = new ArrayList<>();
                int order = 0;

                // SEMUA room mendapat CHECK_IN & CHECK_OUT
                policies.add(policy(room, RoomPolicyType.CHECK_IN, "Check-in",
                                "Check-in starts at 15:00", ++order));
                policies.add(policy(room, RoomPolicyType.CHECK_OUT, "Check-out",
                                "Check-out before 12:00", ++order));

                // Semua room: GENERAL
                policies.add(policy(room, RoomPolicyType.GENERAL, "Quiet Hours",
                                "Please keep noise to a minimum after 22:00", ++order));
                policies.add(policy(room, RoomPolicyType.SMOKING, "No Smoking",
                                "Smoking is prohibited inside the room", ++order));

                String name = roomName.toLowerCase();

                // BREAKFAST: room dengan breakfast di nama, atau suite/villa (default include)
                if (name.contains("breakfast") || name.contains("suite") || name.contains("villa")
                                || name.contains("club") || name.contains("presidential")) {
                        policies.add(policy(room, RoomPolicyType.BREAKFAST, "Breakfast Included",
                                        "Complimentary buffet breakfast from 06:30 to 10:00", ++order));
                }

                // REFUND: room dengan non-refundable pattern
                if (name.contains("presidential") || name.contains("royal")
                                || name.contains("cetho") || name.contains("ludovico")
                                || name.contains("plantation")) {
                        policies.add(refundPolicy(room, "Non-Refundable",
                                        "Full charge on cancellation", ++order,
                                        false, 0, RefundFeeType.FULL));
                } else {
                        policies.add(refundPolicy(room, "Refundable",
                                        "Free cancellation up to 3 days before check-in", ++order,
                                        true, 3, RefundFeeType.FULL));
                }

                // PET: villa, cottage, garden
                if (name.contains("villa") || name.contains("cottage") || name.contains("garden")
                                || name.contains("plantation")) {
                        policies.add(policy(room, RoomPolicyType.PET, "Pets Allowed",
                                        "Small pets allowed with prior notice", ++order));
                }

                // EXTRA BED: presindential, royal, kempinski, prawnira
                if (name.contains("presidential") || name.contains("royal")
                                || name.contains("kempinski") || name.contains("prawira")) {
                        policies.add(policy(room, RoomPolicyType.EXTRA_BED, "Extra Bed",
                                        "Extra bed available upon request (additional charge)", ++order));
                }

                // CHILD: family, pool villa, tentrem room
                if (name.contains("family") || name.contains("tentrem")
                                || name.contains("garden") || name.contains("valley")) {
                        policies.add(policy(room, RoomPolicyType.CHILD, "Children Policy",
                                        "Children under 12 stay free when sharing parent bed", ++order));
                }

                return policies;
        }

        private RoomPolicy policy(Room room, RoomPolicyType type, String title,
                        String description, int displayOrder) {
                return RoomPolicy.builder()
                                .room(room)
                                .policyType(type)
                                .title(title)
                                .description(description)
                                .displayOrder(displayOrder)
                                .status(RoomPolicyStatus.ACTIVE)
                                .build();
        }

        private RoomPolicy refundPolicy(Room room, String title, String description, int displayOrder,
                        boolean refundable, int freeCancelDays, RefundFeeType feeType) {
                return RoomPolicy.builder()
                                .room(room)
                                .policyType(RoomPolicyType.REFUND)
                                .title(title)
                                .description(description)
                                .displayOrder(displayOrder)
                                .isRefundable(refundable)
                                .freeCancelDays(freeCancelDays)
                                .feeType(feeType)
                                .status(RoomPolicyStatus.ACTIVE)
                                .build();
        }
}
