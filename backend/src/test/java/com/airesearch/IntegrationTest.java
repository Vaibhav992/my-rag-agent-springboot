package com.airesearch;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.Mockito.mockingDetails;

import com.airesearch.dto.LoginRequest;
import com.airesearch.dto.RegisterRequest;
import com.airesearch.dto.TokenRequest;
import com.airesearch.dto.TokenResponse;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.client.RestTestClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
public abstract class IntegrationTest {

    protected static final String PASSWORD = "correct-horse-battery";

    private static final Pattern TOKEN = Pattern.compile("token=([A-Za-z0-9_-]+)");

    @Autowired
    protected RestTestClient client;

    @Autowired
    protected JdbcClient jdbcClient;

    @MockitoBean
    protected JavaMailSender mailSender;

    protected static String uniqueEmail() {
        return "user-" + UUID.randomUUID() + "@example.test";
    }

    protected RestTestClient.ResponseSpec post(String path, Object body) {
        return client.post().uri(path).body(body).exchange();
    }

    protected void register(String email) {
        post("/api/v1/auth/register", new RegisterRequest(email, PASSWORD, "Test User"))
                .expectStatus()
                .isAccepted();
    }

    protected void registerAndVerify(String email) {
        register(email);
        post("/api/v1/auth/verify-email", new TokenRequest(awaitToken(email, "Verify your email")))
                .expectStatus()
                .isNoContent();
    }

    protected Session signIn(String email) {
        return session(post("/api/v1/auth/login", new LoginRequest(email, PASSWORD)));
    }

    protected Session session(RestTestClient.ResponseSpec response) {
        var result = response.expectStatus().isOk().expectBody(TokenResponse.class).returnResult();
        String cookie = result.getResponseHeaders().getFirst(HttpHeaders.SET_COOKIE);
        assertThat(cookie).contains("HttpOnly", "SameSite=Strict");
        return new Session(result.getResponseBody(), cookie.substring(0, cookie.indexOf(';')));
    }

    protected String awaitToken(String email, String subject) {
        await().atMost(Duration.ofSeconds(30))
                .until(() -> !mailsTo(email, subject).isEmpty());
        var matcher = TOKEN.matcher(mailsTo(email, subject).getLast().getText());
        assertThat(matcher.find()).isTrue();
        return matcher.group(1);
    }

    protected List<SimpleMailMessage> mailsTo(String email, String subject) {
        return mockingDetails(mailSender).getInvocations().stream()
                .map(invocation -> invocation.getArguments()[0])
                .filter(SimpleMailMessage.class::isInstance)
                .map(SimpleMailMessage.class::cast)
                .filter(message -> message.getTo()[0].equals(email) && subject.equals(message.getSubject()))
                .toList();
    }

    protected record Session(TokenResponse tokens, String refreshCookie) {

        public String accessToken() {
            return tokens.accessToken();
        }

        public UUID userId() {
            return tokens.user().id();
        }
    }
}
