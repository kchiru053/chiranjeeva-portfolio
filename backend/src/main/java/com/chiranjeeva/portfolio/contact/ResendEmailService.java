package com.chiranjeeva.portfolio.contact;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Map;

@Service
public class ResendEmailService {

    private static final Logger log = LoggerFactory.getLogger(ResendEmailService.class);

    private final RestClient client;
    private final String apiKey;
    private final String from;
    private final String notifyTo;

    public ResendEmailService(
            @Value("${RESEND_API_KEY:}") String apiKey,
            @Value("${RESEND_FROM:}") String from,
            @Value("${CONTACT_NOTIFY_TO:}") String notifyTo) {
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.from = from == null ? "" : from.trim();
        this.notifyTo = notifyTo == null ? "" : notifyTo.trim();

        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(Duration.ofSeconds(10));
        this.client = RestClient.builder()
                .baseUrl("https://api.resend.com")
                .requestFactory(requestFactory)
                .build();
    }

    @Async("mailTaskExecutor")
    public void sendContactNotification(String name, String replyTo, String message) {
        if (apiKey.isEmpty() || from.isEmpty() || notifyTo.isEmpty()) {
            log.warn("Contact message saved, but email notification is not configured. Set RESEND_API_KEY, RESEND_FROM and CONTACT_NOTIFY_TO.");
            return;
        }

        String safeName = name.replaceAll("[\\r\\n]+", " ");
        Map<String, Object> payload = Map.of(
                "from", from,
                "to", List.of(notifyTo),
                "reply_to", replyTo,
                "subject", "Portfolio message from " + safeName,
                "text", "Name: " + name + "\nEmail: " + replyTo + "\n\n" + message
        );

        try {
            client.post()
                    .uri("/emails")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .toBodilessEntity();
            log.info("Contact notification email accepted by Resend.");
        } catch (Exception e) {
            log.warn("Resend notification failed: {}", e.getMessage());
        }
    }
}
