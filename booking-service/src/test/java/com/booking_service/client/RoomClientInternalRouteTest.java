package com.booking_service.client;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Method;

import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;

class RoomClientInternalRouteTest {

    @Test
    void roomLifecycleHooksUseInternalRoutes() throws Exception {
        assertThat(RoomClient.class.getDeclaredMethod("getRoomUnit", Long.class)
                .getAnnotation(GetMapping.class).value())
                .singleElement().asString().startsWith("/internal/rooms/units/");
        assertInternalRoute(RoomClient.class.getDeclaredMethod(
                "occupyRoomUnit", Long.class, Long.class));
        assertInternalRoute(RoomClient.class.getDeclaredMethod(
                "checkoutRoomUnit", Long.class, Long.class));
        assertThat(RoomClient.class.getDeclaredMethod("updateRoomUnitStatus", Long.class, String.class)
                .getAnnotation(PutMapping.class).value())
                .singleElement().asString().startsWith("/internal/rooms/units/");
    }

    private void assertInternalRoute(Method method) {
        PostMapping mapping = method.getAnnotation(PostMapping.class);

        assertThat(mapping).isNotNull();
        assertThat(mapping.value()).singleElement()
                .asString()
                .startsWith("/internal/rooms/units/")
                .doesNotContain("/admin/");
    }
}
