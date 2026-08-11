package com.room_service.room.dto.room_unit;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * System-wide physical room-unit counts, used by the admin dashboard for the
 * capacity and occupancy figures. Every number here is a real count of rows in
 * {@code room_units}; DELETED units are excluded from {@code totalUnits}.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RoomInventorySummaryResponse {

    /** All non-DELETED units — the true capacity of the property portfolio. */
    private long totalUnits;

    /** Units currently sellable. */
    private long availableUnits;

    /** Units with a guest in them right now. */
    private long occupiedUnits;

    /** Units held by a reservation but not yet checked in. */
    private long reservedUnits;

    /** Units out of service: MAINTENANCE or OUT_OF_ORDER. */
    private long outOfServiceUnits;

    /** Units mid-housekeeping: DIRTY or CLEANING. */
    private long housekeepingUnits;

    /** Number of room types that have at least one unit. */
    private long roomTypesWithUnits;
}
