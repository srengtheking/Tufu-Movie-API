package com.tufu.movie.email.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;
import org.springframework.web.util.UriComponentsBuilder;

import com.resend.Resend;
import com.resend.core.exception.ResendException;
import com.resend.services.emails.model.CreateEmailOptions;

/**
 * Sends account emails through Resend. When {@code RESEND_API_KEY} is not set (local
 * development), the email is written to the log instead, including its link.
 */
@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final Resend resend;
    private final String from;
    private final String webClientUrl;
    private final boolean enabled;

    public EmailService(
            Resend resend,
            @Value("${app.resend.api-key:}") String apiKey,
            @Value("${app.resend.from}") String from,
            @Value("${app.web-client-url}") String webClientUrl) {
        this.resend = resend;
        this.from = from;
        this.webClientUrl = webClientUrl.replaceAll("/+$", "");
        this.enabled = apiKey != null && !apiKey.isBlank();
        if (!enabled) {
            log.warn("RESEND_API_KEY is not set; account emails will be logged instead of sent.");
        }
    }

    @Async
    public void sendVerification(String to, String name, String token) {
        String link = link("/verify-email", token);
        send(to, "Verify your Tufu Movie email",
                "Hi " + name + ",",
                "Confirm this email address to finish setting up your Tufu Movie account.",
                "Verify email", link,
                "This link expires in 24 hours. If you didn't create an account, you can ignore this email.");
    }

    @Async
    public void sendPasswordReset(String to, String name, String token) {
        String link = link("/reset-password", token);
        send(to, "Reset your Tufu Movie password",
                "Hi " + name + ",",
                "We received a request to reset your password.",
                "Reset password", link,
                "This link expires in 1 hour. If you didn't ask for this, you can ignore this email.");
    }

    private String link(String path, String token) {
        return UriComponentsBuilder.fromUriString(webClientUrl + path)
                .queryParam("token", token)
                .build()
                .toUriString();
    }

    private void send(String to, String subject, String greeting, String body,
            String buttonLabel, String link, String footer) {
        if (!enabled) {
            log.info("[email to {}] {} -> {}", to, subject, link);
            return;
        }
        String html = """
                <div style="font-family:Arial,sans-serif;max-width:480px;margin:auto;padding:24px;color:#111">
                  <h2 style="color:#e50914;margin:0 0 16px">Tufu Movie</h2>
                  <p>%s</p>
                  <p>%s</p>
                  <p style="margin:28px 0"><a href="%s" style="background:#e50914;color:#fff;padding:12px 20px;border-radius:6px;text-decoration:none;font-weight:bold">%s</a></p>
                  <p style="font-size:13px;color:#555">Or open this link: <br><a href="%s">%s</a></p>
                  <p style="font-size:13px;color:#555">%s</p>
                </div>
                """.formatted(
                HtmlUtils.htmlEscape(greeting), HtmlUtils.htmlEscape(body),
                HtmlUtils.htmlEscape(link), HtmlUtils.htmlEscape(buttonLabel),
                HtmlUtils.htmlEscape(link), HtmlUtils.htmlEscape(link), HtmlUtils.htmlEscape(footer));
        try {
            resend.emails().send(CreateEmailOptions.builder()
                    .from(from)
                    .to(to)
                    .subject(subject)
                    .html(html)
                    .build());
        } catch (ResendException e) {
            log.error("Failed to send '{}' email to {}", subject, to, e);
        }
    }
}
