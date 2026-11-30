package br.com.financeiro.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

@ExtendWith(MockitoExtension.class)
class EmailServiceTest {

    @Mock
    private RestTemplate restTemplate;

    @InjectMocks
    private EmailService emailService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(emailService, "apiKey", "re_test_key");
        ReflectionTestUtils.setField(emailService, "fromEmail", "test@example.com");
        ReflectionTestUtils.setField(emailService, "fromName", "Teste");
    }

    @Test
    void isConfiguredFalseWhenApiKeyMissing() {
        ReflectionTestUtils.setField(emailService, "apiKey", "");
        org.junit.jupiter.api.Assertions.assertFalse(emailService.isConfigured());
    }

    @Test
    void sendHtmlSuccess() {
        when(restTemplate.exchange(eq("https://api.resend.com/emails"), eq(HttpMethod.POST),
                any(HttpEntity.class), eq(String.class)))
                .thenReturn(new ResponseEntity<>("{\"id\":\"123\"}", HttpStatus.OK));

        assertDoesNotThrow(() -> emailService.sendHtml("dest@example.com", "Assunto", "<p>Oi</p>"));
    }

    @Test
    void sendHtmlThrowsOn400() {
        when(restTemplate.exchange(eq("https://api.resend.com/emails"), eq(HttpMethod.POST),
                any(HttpEntity.class), eq(String.class)))
                .thenThrow(HttpClientErrorException.create(HttpStatus.BAD_REQUEST, "Bad Request",
                        org.springframework.http.HttpHeaders.EMPTY, new byte[0], null));

        assertThrows(RuntimeException.class, () -> emailService.sendHtml("dest@example.com", "Assunto", "<p>Oi</p>"));
    }

    @Test
    void sendHtmlThrowsOn401() {
        when(restTemplate.exchange(eq("https://api.resend.com/emails"), eq(HttpMethod.POST),
                any(HttpEntity.class), eq(String.class)))
                .thenThrow(HttpClientErrorException.create(HttpStatus.UNAUTHORIZED, "Unauthorized",
                        org.springframework.http.HttpHeaders.EMPTY, new byte[0], null));

        assertThrows(RuntimeException.class, () -> emailService.sendHtml("dest@example.com", "Assunto", "<p>Oi</p>"));
    }

    @Test
    void sendHtmlThrowsOn500() {
        when(restTemplate.exchange(eq("https://api.resend.com/emails"), eq(HttpMethod.POST),
                any(HttpEntity.class), eq(String.class)))
                .thenThrow(new HttpServerErrorException(HttpStatus.INTERNAL_SERVER_ERROR));

        assertThrows(RuntimeException.class, () -> emailService.sendHtml("dest@example.com", "Assunto", "<p>Oi</p>"));
    }

    @Test
    void sendHtmlThrowsOnTimeout() {
        when(restTemplate.exchange(eq("https://api.resend.com/emails"), eq(HttpMethod.POST),
                any(HttpEntity.class), eq(String.class)))
                .thenThrow(new RestClientException("timeout"));

        assertThrows(RuntimeException.class, () -> emailService.sendHtml("dest@example.com", "Assunto", "<p>Oi</p>"));
    }

    @Test
    void sendHtmlDoesNothingWhenNotConfigured() {
        ReflectionTestUtils.setField(emailService, "apiKey", "");
        assertDoesNotThrow(() -> emailService.sendHtml("dest@example.com", "Assunto", "<p>Oi</p>"));
    }
}