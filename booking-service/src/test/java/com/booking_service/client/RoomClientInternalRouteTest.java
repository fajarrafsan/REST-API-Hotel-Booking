package com.booking_service.client;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Method;

import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.PostMapping;

class RoomClientInternalRouteTest {

    @Test
    void roomLifecycleHooksUseInternalRoutes() throws Exception {
        assertInternalRoute(RoomClient.class.getDeclaredMethod(
                "occupyRoomUnit", Long.class, Long.class));
        assertInternalRoute(RoomClient.class.getDeclaredMethod(
                "checkoutRoomUnit", Long.class, Long.class));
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
