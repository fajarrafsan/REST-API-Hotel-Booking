package com.roomly.notification.migration;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

class ReviewNotificationTemplateMigrationTest {

    @Test
    void migrationSeedsEveryReviewEventAsInAppOnly() throws IOException {
        String sql = readMigration();

        assertThat(sql)
                .contains("('REVIEW_CREATED', 'IN_APP'")
                .contains("('REVIEW_HIDDEN', 'IN_APP'")
                .contains("('REVIEW_DELETED', 'IN_APP'")
                .doesNotContain("'REVIEW_CREATED', 'EMAIL'")
                .doesNotContain("'REVIEW_HIDDEN', 'EMAIL'")
                .doesNotContain("'REVIEW_DELETED', 'EMAIL'");
    }

    private String readMigration() throws IOException {
        String path = "db/migration/V13__review_notification_templates.sql";
        try (InputStream stream = getClass().getClassLoader().getResourceAsStream(path)) {
            assertThat(stream).as("migration %s", path).isNotNull();
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
