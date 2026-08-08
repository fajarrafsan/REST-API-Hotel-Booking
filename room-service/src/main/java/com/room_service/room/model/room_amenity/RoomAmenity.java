package com.room_service.room.model.room_amenity;

import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import com.room_service.room.model.amenity.Amenity;
import com.room_service.room.model.room.Room;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "room_amenities", uniqueConstraints = {
                @UniqueConstraint(name = "uk_room_amenities_room_amenity", columnNames = {
                                "room_id",
                                "amenity_id"
                })
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RoomAmenity {
        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @ManyToOne(fetch = FetchType.LAZY, optional = false)
        @JoinColumn(name = "room_id", nullable = false, foreignKey = @ForeignKey(name = "fk_room_amenities_rooms"))
        private Room room;

        @ManyToOne(fetch = FetchType.LAZY, optional = false)
        @JoinColumn(name = "amenity_id", nullable = false, foreignKey = @ForeignKey(name = "fk_room_amenities_amenities"))
        private Amenity amenity;

        @Column(name = "display_order", nullable = false)
        private Integer displayOrder;

        @CreationTimestamp
        private LocalDateTime createdAt;

        @UpdateTimestamp
        private LocalDateTime updatedAt;
}
