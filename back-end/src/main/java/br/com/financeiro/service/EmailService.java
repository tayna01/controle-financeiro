package br.com.financeiro.service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private static final String RESEND_URL = "https://api.resend.com/emails";

    @Autowired
    private RestTemplate restTemplate;

    @Value("${resend.api-key:}")
    private String apiKey;

    @Value("${resend.from-email:}")
    private String fromEmail;

    @Value("${resend.from-name:}")
    private String fromName;

    public boolean isConfigured() {
        return apiKey != null && !apiKey.isBlank()
                && fromEmail != null && !fromEmail.isBlank();
    }

    public void sendSimple(String to, String subject, String text) {
        sendPayload(to, subject, text, null);
    }

    public void sendHtml(String to, String subject, String html) {
        sendPayload(to, subject, null, html);
    }

    private void sendPayload(String to, String subject, String text, String html) {
        if (!isConfigured()) {
            log.warn("E-mail nao configurado; envio ignorado para {}", to);
            return;
        }

        String from = (fromName == null || fromName.isBlank())
                ? fromEmail
                : fromName + " <" + fromEmail + ">";

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("from", from);
        body.put("to", List.of(to));
        body.put("subject", subject);
        if (text != null) {
            body.put("text", text);
        }
        if (html != null) {
            body.put("html", html);
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(apiKey);
        headers.setContentType(MediaType.APPLICATION_JSON);

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);

        try {
            ResponseEntity<String> response = restTemplate.exchange(
                    RESEND_URL, HttpMethod.POST, entity, String.class);
            if (!response.getStatusCode().is2xxSuccessful()) {
                log.error("Resend retornou status {} para {}: {}", response.getStatusCode(), to, response.getBody());
                throw new RuntimeException("Falha ao enviar e-mail (status " + response.getStatusCode() + ")");
            }
            log.info("E-mail enviado via Resend para {}", to);
        } catch (RestClientException ex) {
            log.error("Falha ao enviar e-mail via Resend para {}", to, ex);
            throw new RuntimeException("Falha ao enviar e-mail", ex);
        }
    }
}