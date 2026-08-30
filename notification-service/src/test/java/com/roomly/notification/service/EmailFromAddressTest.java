package com.roomly.notification.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import jakarta.mail.internet.InternetAddress;

/**
 * The From header is built from two settings that can disagree.
 *
 * <p>Wrapping the display name around the configured address blindly produced
 * {@code Name <Name <addr>>} whenever {@code MAIL_FROM} already carried a
 * display name, which Jakarta Mail rejects — every notification email then
 * failed and retried forever, with nothing in the UI to explain why.
 */
class EmailFromAddressTest {

    @Test
    void keepsAPlainAddressAndAppliesTheConfiguredName() throws Exception {
        InternetAddress from = EmailService.buildFromAddress("no-reply@roomly.test", "Roomly");

        assertThat(from.getAddress()).isEqualTo("no-reply@roomly.test");
        assertThat(from.getPersonal()).isEqualTo("Roomly");
        assertThat(from.toString()).isEqualTo("Roomly <no-reply@roomly.test>");
    }

    @Test
    void unwrapsAnAddressThatAlreadyCarriesADisplayName() throws Exception {
        InternetAddress from = EmailService.buildFromAddress("Other App <no-reply@roomly.test>", "Roomly");

        assertThat(from.getAddress()).isEqualTo("no-reply@roomly.test");
        assertThat(from.getPersonal()).isEqualTo("Roomly");
        assertThat(from.toString()).doesNotContain("Other App");
    }

    @Test
    void fallsBackToTheEmbeddedNameWhenNoneIsConfigured() throws Exception {
        InternetAddress from = EmailService.buildFromAddress("Roomly Support <no-reply@roomly.test>", "  ");

        assertThat(from.getAddress()).isEqualTo("no-reply@roomly.test");
        assertThat(from.getPersonal()).isEqualTo("Roomly Support");
    }

    @Test
    void omitsTheDisplayNameWhenNeitherSourceHasOne() throws Exception {
        InternetAddress from = EmailService.buildFromAddress("no-reply@roomly.test", null);

        assertThat(from.getAddress()).isEqualTo("no-reply@roomly.test");
        assertThat(from.getPersonal()).isNull();
    }
}
