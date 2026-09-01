package com.roomly.notification.service;

import java.io.UnsupportedEncodingException;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.common.messaging.EventType;
import com.roomly.notification.client.InvoiceInternalClient;
import com.roomly.notification.config.NotificationProperties;
import com.roomly.notification.model.DeliveryStatus;
import com.roomly.notification.model.Notification;
import com.roomly.notification.model.NotificationChannel;
import com.roomly.notification.model.NotificationDeliveryLog;
import com.roomly.notification.repository.NotificationDeliveryLogRepository;
import com.roomly.notification.repository.NotificationRepository;

import feign.FeignException;
import jakarta.mail.internet.AddressException;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailService {

    private static final String PROVIDER = "SMTP";
    private static final int ERROR_MESSAGE_LIMIT = 1000;
    private static final Pattern FILENAME_PATTERN = Pattern.compile("filename\\*?=(?:UTF-8''|\"?)([^\";]+)");

    private final JavaMailSender mailSender;
    private final NotificationProperties properties;
    private final NotificationRepository notificationRepository;
    private final NotificationDeliveryLogRepository deliveryLogRepository;
    private final InvoiceInternalClient invoiceInternalClient;

    /**
     * Runs outside the caller's transaction so a slow or failing SMTP server
     * never blocks event consumption; the outcome is recorded on the
     * notification row instead.
     */
    @Async
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void sendAsync(Long notificationId, String toEmail, String subject, String htmlBody) {
        deliver(notificationId, toEmail, subject, htmlBody);
    }

    /**
     * Always use a fresh writable transaction so callers with a read-only TX
     * (e.g. schedulers) cannot poison delivery-log inserts.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void deliver(Long notificationId, String toEmail, String subject, String htmlBody) {
        if (!properties.getEmail().isEnabled()) {
            log.info("[EmailService] Email delivery disabled, skipping notification {}", notificationId);
            recordOutcome(notificationId, DeliveryStatus.FAILED, "Email delivery disabled", false);
            return;
        }
        if (toEmail == null || toEmail.isBlank()) {
            log.warn("[EmailService] No email address for notification {}", notificationId);
            recordOutcome(notificationId, DeliveryStatus.FAILED, "Recipient has no email address", false);
            return;
        }

        markAttemptStarted(notificationId);

        Optional<Notification> notificationOpt = notificationRepository.findById(notificationId);
        if (notificationOpt.isEmpty()) {
            log.warn("[EmailService] Notification {} not found, aborting send", notificationId);
            return;
        }
        Notification notification = notificationOpt.get();

        PdfAttachment pdfAttachment = null;
        try {
            pdfAttachment = resolveInvoicePdfAttachment(notification);
        } catch (Exception ex) {
            log.error("[EmailService] Failed to fetch invoice PDF for notification {}: {}",
                    notificationId, ex.getMessage());
            recordOutcome(notificationId, resolveFailureStatus(notificationId),
                    "Failed to fetch invoice PDF: " + ex.getMessage(), true);
            return;
        }

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(resolveFromAddress());
            helper.setTo(toEmail);
            helper.setSubject(subject);
            helper.setText(wrapInLayout(subject, htmlBody), true);

            if (pdfAttachment != null) {
                helper.addAttachment(
                        pdfAttachment.filename(),
                        new ByteArrayResource(pdfAttachment.content()),
                        "application/pdf");
            }

            mailSender.send(message);
            log.info("[EmailService] Sent notification {} to {} (attachment={})",
                    notificationId, toEmail, pdfAttachment != null);
            recordOutcome(notificationId, DeliveryStatus.SENT, null, false);
        } catch (UnsupportedEncodingException | jakarta.mail.MessagingException ex) {
            log.error("[EmailService] Failed to build email for notification {}: {}", notificationId, ex.getMessage());
            recordOutcome(notificationId, resolveFailureStatus(notificationId), ex.getMessage(), true);
        } catch (Exception ex) {
            log.error("[EmailService] Failed to send notification {} to {}: {}", notificationId, toEmail,
                    ex.getMessage());
            recordOutcome(notificationId, resolveFailureStatus(notificationId), ex.getMessage(), true);
        }
    }

    /**
     * Invoice emails must include the PDF. Fetch on every deliver/retry so we
     * never mark SENT without an attachment when invoice-service is down.
     */
    private PdfAttachment resolveInvoicePdfAttachment(Notification notification) {
        if (notification.getNotificationType() != EventType.INVOICE_ISSUED) {
            return null;
        }
        Long invoiceId = notification.getReferenceId();
        if (invoiceId == null) {
            throw new IllegalStateException("INVOICE_ISSUED notification missing referenceId");
        }

        try {
            ResponseEntity<byte[]> response = invoiceInternalClient.downloadPdf(invoiceId);
            byte[] body = response.getBody();
            if (body == null || body.length == 0) {
                throw new IllegalStateException("Empty PDF response for invoice " + invoiceId);
            }
            String filename = extractFilename(response.getHeaders())
                    .orElse("invoice-" + invoiceId + ".pdf");
            if (!filename.toLowerCase().endsWith(".pdf")) {
                filename = filename + ".pdf";
            }
            log.info("[EmailService] Fetched invoice PDF {} ({} bytes) for notification {}",
                    filename, body.length, notification.getId());
            return new PdfAttachment(filename, body);
        } catch (FeignException ex) {
            throw new IllegalStateException(
                    "Invoice PDF request failed for id " + invoiceId + " (HTTP " + ex.status() + ")",
                    ex);
        }
    }

    private Optional<String> extractFilename(HttpHeaders headers) {
        if (headers == null) {
            return Optional.empty();
        }
        String disposition = headers.getFirst(HttpHeaders.CONTENT_DISPOSITION);
        if (disposition == null || disposition.isBlank()) {
            return Optional.empty();
        }
        Matcher matcher = FILENAME_PATTERN.matcher(disposition);
        if (!matcher.find()) {
            return Optional.empty();
        }
        String raw = matcher.group(1).trim().replace("\"", "");
        return raw.isBlank() ? Optional.empty() : Optional.of(raw);
    }

    private void markAttemptStarted(Long notificationId) {
        notificationRepository.findById(notificationId).ifPresent(notification -> {
            int attempts = notification.getAttemptCount() == null ? 0 : notification.getAttemptCount();
            notification.setAttemptCount(attempts + 1);
            notification.setDeliveryStatus(DeliveryStatus.RETRYING);
            notification.setFailureReason(null);
            notificationRepository.save(notification);
        });
    }

    /**
     * Builds the From header from {@code MAIL_FROM} / {@code MAIL_FROM_NAME}.
     *
     * <p>Wrapping the configured display name around the configured address
     * blindly breaks the moment {@code MAIL_FROM} already carries one — a value
     * like {@code Roomly Support <no-reply@example.com>} produced the nested
     * {@code Name <Name <addr>>} that Jakarta Mail rejects, and every single
     * email then failed and retried forever. Parse the address out first and
     * keep the configured display name.
     */
    private InternetAddress resolveFromAddress() throws AddressException, UnsupportedEncodingException {
        return buildFromAddress(properties.getEmail().getFrom(), properties.getEmail().getFromName());
    }

    static InternetAddress buildFromAddress(String configuredFrom, String configuredName)
            throws AddressException, UnsupportedEncodingException {
        InternetAddress parsed = new InternetAddress(configuredFrom.trim());
        String address = parsed.getAddress();
        String personal = configuredName != null && !configuredName.isBlank()
                ? configuredName
                : parsed.getPersonal();

        if (personal == null || personal.isBlank()) {
            return new InternetAddress(address);
        }
        return new InternetAddress(address, personal, "UTF-8");
    }

    private DeliveryStatus resolveFailureStatus(Long notificationId) {
        return notificationRepository.findById(notificationId)
                .map(notification -> {
                    int attempts = notification.getAttemptCount() == null ? 1 : notification.getAttemptCount();
                    int maxAttempts = properties.getRetry().getMaxAttempts();
                    return attempts >= maxAttempts ? DeliveryStatus.FAILED : DeliveryStatus.RETRYING;
                })
                .orElse(DeliveryStatus.FAILED);
    }

    private void recordOutcome(Long notificationId, DeliveryStatus status, String errorMessage, boolean failed) {
        notificationRepository.findById(notificationId).ifPresent(notification -> {
            notification.setDeliveryStatus(status);
            if (status == DeliveryStatus.SENT) {
                notification.setSentAt(LocalDateTime.now());
                notification.setFailureReason(null);
            } else if (failed) {
                notification.setFailureReason(truncate(errorMessage));
            }
            notificationRepository.save(notification);
        });

        deliveryLogRepository.save(NotificationDeliveryLog.builder()
                .notificationId(notificationId)
                .channel(NotificationChannel.EMAIL)
                .provider(PROVIDER)
                .status(status)
                .errorMessage(truncate(errorMessage))
                .build());
    }

    private String truncate(String value) {
        if (value == null) {
            return null;
        }
        return value.length() <= ERROR_MESSAGE_LIMIT ? value : value.substring(0, ERROR_MESSAGE_LIMIT);
    }

    public void logInAppDelivery(Notification notification) {
        deliveryLogRepository.save(NotificationDeliveryLog.builder()
                .notificationId(notification.getId())
                .channel(NotificationChannel.IN_APP)
                .provider("DATABASE")
                .status(DeliveryStatus.SENT)
                .build());
    }

    private String wrapInLayout(String title, String htmlBody) {
        // Avoid String.formatted / Formatter — message bodies may contain '%' (e.g.
        // "10% fee").
        return """
                <!DOCTYPE html>
                <html>
                  <head>
                    <meta charset="UTF-8" />
                    <meta name="viewport" content="width=device-width, initial-scale=1.0" />
                  </head>
                  <body style="margin:0;padding:0;background-color:#eef1f5;font-family:Arial,Helvetica,sans-serif;color:#1f2937;">
                    <table role="presentation" width="100%" cellspacing="0" cellpadding="0" style="background-color:#eef1f5;padding:28px 12px;">
                      <tr>
                        <td align="center">
                          <table role="presentation" width="100%" cellspacing="0" cellpadding="0" style="max-width:600px;background-color:#ffffff;border-radius:14px;overflow:hidden;border:1px solid #e5e7eb;">
                            <tr>
                              <td style="background-color:#0f4c5c;padding:22px 28px;">
                                <span style="color:#ffffff;font-size:22px;font-weight:bold;letter-spacing:0.4px;">Roomly</span>
                              </td>
                            </tr>
                            <tr>
                              <td style="padding:28px 28px 8px 28px;">
                                <h2 style="margin:0 0 18px 0;font-size:20px;line-height:28px;color:#0f172a;font-weight:bold;">__TITLE__</h2>
                                <div style="font-size:14px;line-height:22px;color:#374151;">__BODY__</div>
                              </td>
                            </tr>
                            <tr>
                              <td style="padding:18px 28px 24px 28px;background-color:#f8fafc;border-top:1px solid #e5e7eb;font-size:12px;line-height:18px;color:#6b7280;">
                                This is an automated message from Roomly. Please do not reply to this email.
                              </td>
                            </tr>
                          </table>
                        </td>
                      </tr>
                    </table>
                  </body>
                </html>
                """
                .replace("__TITLE__", title == null ? "" : title)
                .replace("__BODY__", htmlBody == null ? "" : htmlBody);
    }

    private record PdfAttachment(String filename, byte[] content) {
    }
}