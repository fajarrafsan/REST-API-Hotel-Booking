package com.roomly.housekeeping.security;

import java.util.Locale;
import java.util.Set;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import com.common.security.jwt.UserPrincipal;
import com.roomly.housekeeping.model.HousekeepingTask;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
public class HousekeepingAccessGuard {

    private static final Set<String> OPERATIONAL_ROLES = Set.of(
            "ADMIN", "RECEPTIONIST", "HOUSEKEEPING", "MAINTENANCE");

    public UserPrincipal requireOperationalActor() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof UserPrincipal principal)) {
            throw new AccessDeniedException("Invalid authentication details");
        }
        if (!OPERATIONAL_ROLES.contains(role(principal))) {
            throw new AccessDeniedException("This account cannot access housekeeping operations");
        }
        return principal;
    }

    public Long resolveHotelScope(Long requestedHotelId, UserPrincipal actor) {
        if (isAdmin(actor)) {
            return requestedHotelId;
        }
        if (actor.getHotelId() == null) {
            throw new AccessDeniedException("Operational staff must be assigned to a hotel");
        }
        if (requestedHotelId != null && !actor.getHotelId().equals(requestedHotelId)) {
            log.warn("[Housekeeping] Staff userId={} hotelId={} requested cross-hotel scope {}",
                    actor.getUserId(), actor.getHotelId(), requestedHotelId);
            throw new AccessDeniedException("You are not authorized to access another hotel's tasks");
        }
        return actor.getHotelId();
    }

    public void validateTaskScope(HousekeepingTask task, UserPrincipal actor) {
        if (isAdmin(actor)) {
            return;
        }
        if (actor.getHotelId() == null || !actor.getHotelId().equals(task.getHotelId())) {
            log.warn("[Housekeeping] Staff userId={} hotelId={} denied taskId={} hotelId={}",
                    actor.getUserId(), actor.getHotelId(), task.getId(), task.getHotelId());
            throw new AccessDeniedException("You are not authorized to access this housekeeping task");
        }
    }

    public Long resolveStartAssignee(HousekeepingTask task, Long requestedAssignee, UserPrincipal actor) {
        validateTaskScope(task, actor);
        if (isAdmin(actor)) {
            return requestedAssignee != null ? requestedAssignee : task.getAssignedToUserId();
        }

        String role = role(actor);
        if (!"HOUSEKEEPING".equals(role) && !"MAINTENANCE".equals(role)) {
            throw new AccessDeniedException("This role cannot start housekeeping tasks");
        }
        if (requestedAssignee != null && !requestedAssignee.equals(actor.getUserId())) {
            throw new AccessDeniedException("Staff can only assign a started task to themselves");
        }
        if (task.getAssignedToUserId() != null && !task.getAssignedToUserId().equals(actor.getUserId())) {
            throw new AccessDeniedException("This task is assigned to another staff member");
        }
        return actor.getUserId();
    }

    public void validateCompletionAssignee(HousekeepingTask task, UserPrincipal actor) {
        validateTaskScope(task, actor);
        if (!isAdmin(actor)
                && (task.getAssignedToUserId() == null
                        || !task.getAssignedToUserId().equals(actor.getUserId()))) {
            throw new AccessDeniedException("Only the assigned staff member can complete this task");
        }
    }

    public boolean isAdmin(UserPrincipal principal) {
        return "ADMIN".equals(role(principal));
    }

    private String role(UserPrincipal principal) {
        return principal.getRole() == null ? "" : principal.getRole().trim().toUpperCase(Locale.ROOT);
    }
}
