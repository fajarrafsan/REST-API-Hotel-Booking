package com.Roomly.hotel_management_system.auth.services.otp;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;

import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
public class EmailService {

    private final JavaMailSender mailSender;

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    @SuppressWarnings("null")
    public void sendAdminOtp(String toEmail, String otp) {
        try {
            ZoneId zoneId = ZoneId.of("Asia/Jakarta");
            ZonedDateTime expiryTime = ZonedDateTime.now(zoneId).plusMinutes(5);

            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("HH:mm 'WIB'");
            String formattedExpiryTime = expiryTime.format(formatter);

            MimeMessage message = mailSender.createMimeMessage();

            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setTo(toEmail);
            helper.setSubject("Roomly Admin - Kode OTP Login");

            helper.setText(buildHtmlTemplate(otp, formattedExpiryTime), true);

            mailSender.send(message);
            log.info("OTP email sent successfully to: {}", toEmail);

        } catch (MessagingException e) {
            log.error("Failed to send OTP email to {}: {}", toEmail, e.getMessage(), e);
        }
    }

    private String buildHtmlTemplate(String otp, String expiryTime) {
        String html = """
                <!DOCTYPE html>
                <html lang="id">
                <head>
                    <meta charset="UTF-8">
                    <meta name="viewport" content="width=device-width, initial-scale=1.0">
                    <title>Verifikasi OTP Roomly</title>
                </head>
                <body style="margin: 0; padding: 0; background-color: #f8fafc; font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Helvetica, Arial, sans-serif; -webkit-font-smoothing: antialiased;">
                    <table border="0" cellpadding="0" cellspacing="0" width="100%" style="background-color: #f8fafc; padding: 40px 10px;">
                        <tr>
                            <td align="center">
                                <table border="0" cellpadding="0" cellspacing="0" width="100%" style="max-width: 500px; background-color: #ffffff; border-radius: 16px; overflow: hidden; box-shadow: 0 4px 20px rgba(15, 23, 42, 0.05); border: 1px solid #e2e8f0;">

                                    <!-- Aksen Garis Atas -->
                                    <tr>
                                        <td height="4" style="background-color: #2563eb; line-height: 4px; font-size: 0;">&nbsp;</td>
                                    </tr>

                                    <!-- Header / Logo -->
                                    <tr>
                                        <td align="center" style="padding: 32px 32px 20px 32px;">
                                            <span style="font-size: 26px; font-weight: 800; color: #0f172a; letter-spacing: -0.5px; font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Helvetica, Arial, sans-serif;">Roomly</span>
                                        </td>
                                    </tr>

                                    <!-- Isi Email -->
                                    <tr>
                                        <td style="padding: 0 40px 32px 40px;">
                                            <h2 style="color: #0f172a; font-size: 18px; font-weight: 700; margin: 0 0 12px 0; line-height: 1.4;">Halo Admin,</h2>
                                            <p style="color: #475569; font-size: 15px; line-height: 1.6; margin: 0 0 24px 0;">
                                                Kami menerima permintaan login ke dashboard admin <strong>Roomly</strong>. Silakan gunakan kode OTP di bawah ini untuk melanjutkan verifikasi:
                                            </p>

                                            <!-- Kotak OTP -->
                                            <table border="0" cellpadding="0" cellspacing="0" width="100%" style="margin-bottom: 24px;">
                                                <tr>
                                                    <td align="center" style="background-color: #f1f5f9; border-radius: 12px; padding: 20px; border: 1px solid #e2e8f0;">
                                                        <div style="font-family: 'Courier New', Courier, monospace; font-size: 36px; font-weight: 800; letter-spacing: 8px; color: #2563eb; margin-left: 8px;">
                                                            {{otp}}
                                                        </div>
                                                    </td>
                                                </tr>
                                            </table>

                                            <!-- Kotak Info Kedaluwarsa -->
                                            <table border="0" cellpadding="0" cellspacing="0" width="100%" style="margin-bottom: 24px;">
                                                <tr>
                                                    <td style="background-color: #fffbeb; border: 1px solid #fef3c7; border-radius: 8px; padding: 12px 16px;">
                                                        <p style="color: #b45309; font-size: 13px; line-height: 1.5; margin: 0; font-weight: 500; text-align: center;">
                                                            ⏳ Kode ini bersifat rahasia dan akan kedaluwarsa pada pukul <strong style="font-size: 14px; color: #92400e;">{{expiryTime}}</strong>.
                                                        </p>
                                                    </td>
                                                </tr>
                                            </table>

                                            <p style="color: #64748b; font-size: 13px; line-height: 1.5; text-align: center; margin: 0;">
                                                Jika Anda tidak melakukan permintaan ini, abaikan email ini dan pastikan keamanan akun Anda terjaga.
                                            </p>
                                        </td>
                                    </tr>

                                    <!-- Footer -->
                                    <tr>
                                        <td align="center" style="background-color: #f8fafc; padding: 24px; border-top: 1px solid #f1f5f9;">
                                            <p style="color: #94a3b8; font-size: 11px; line-height: 1.4; margin: 0;">
                                                &copy; 2026 Roomly. Hak Cipta Dilindungi.<br>
                                                Ini adalah pesan sistem otomatis, mohon tidak membalas email ini.
                                            </p>
                                        </td>
                                    </tr>

                                </table>
                            </td>
                        </tr>
                    </table>
                </body>
                </html>
                """;

        return html
                .replace("{{otp}}", otp)
                .replace("{{expiryTime}}", expiryTime);
    }
}