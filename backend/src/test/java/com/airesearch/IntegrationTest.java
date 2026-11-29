package com.airesearch;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockingDetails;
import static org.mockito.Mockito.when;

import com.airesearch.dto.AuthDtos.LoginRequest;
import com.airesearch.dto.AuthDtos.RegisterRequest;
import com.airesearch.dto.AuthDtos.TokenRequest;
import com.airesearch.dto.AuthDtos.TokenResponse;
import com.airesearch.dto.DocumentDtos.EmbeddingPurpose;
import com.airesearch.dto.DocumentDtos.Embeddings;
import com.airesearch.fakes.FakeAi;
import com.airesearch.service.ChatModelFactory;
import com.airesearch.service.EmbeddingService;
import com.airesearch.service.PaymentGateway;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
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
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.BucketAlreadyOwnedByYouException;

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

    @Autowired
    protected S3Client s3;

    @MockitoBean
    protected JavaMailSender mailSender;

    @MockitoBean
    protected EmbeddingService embeddingService;

    @MockitoBean
    protected ChatModelFactory chatModels;

    @MockitoBean
    protected PaymentGateway paymentGateway;

    protected final FakeAi ai = new FakeAi();

    @BeforeEach
    void prepareFakes() {
        try {
            s3.createBucket(request -> request.bucket("test-bucket"));
        } catch (BucketAlreadyOwnedByYouException exists) {
            assertThat(exists).isNotNull();
        }
        when(chatModels.modelName()).thenReturn("deepseek-flash");
        when(chatModels.create(any())).thenReturn(ai);
        when(embeddingService.model(any())).thenAnswer(call -> modelFor(call.getArgument(0)));
        when(embeddingService.embed(any(), any(), any())).thenAnswer(call -> {
            List<String> texts = call.getArgument(1);
            return new Embeddings(
                    modelFor(call.getArgument(2)),
                    texts.stream().map(FakeAi::embed).toList(),
                    texts.size() * 100L);
        });
    }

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

    protected Session adminSignIn(String email) {
        return session(post("/api/v1/auth/admin/login", new LoginRequest(email, PASSWORD)));
    }

    protected Session newUser() {
        String email = uniqueEmail();
        registerAndVerify(email);
        return signIn(email);
    }

    protected Session administrator() {
        String email = "admin@example.test";
        boolean exists = jdbcClient.sql("SELECT count(*) FROM app_user WHERE email = CAST(:email AS citext)")
                .param("email", email)
                .query(Long.class)
                .single() > 0;
        if (!exists) {
            registerAndVerify(email);
        }
        return adminSignIn(email);
    }

    protected Session session(RestTestClient.ResponseSpec response) {
        var result = response.expectStatus()
                .isOk()
                .expectBody(TokenResponse.class)
                .returnResult();
        String cookie = result.getResponseHeaders().getFirst(HttpHeaders.SET_COOKIE);
        assertThat(cookie).contains("HttpOnly", "SameSite=Strict");
        return new Session(result.getResponseBody(), cookie.substring(0, cookie.indexOf(';')));
    }

    protected <T> T get(Session user, String path, Class<T> type, Object... variables) {
        return client.get()
                .uri(path, variables)
                .headers(headers -> headers.setBearerAuth(user.accessToken()))
                .exchange()
                .expectStatus()
                .is2xxSuccessful()
                .expectBody(type)
                .returnResult()
                .getResponseBody();
    }

    protected RestTestClient.ResponseSpec send(Session user, String path, Object body, Object... variables) {
        var request = client.post()
                .uri(path, variables)
                .headers(headers -> headers.setBearerAuth(user.accessToken()));
        return body == null ? request.exchange() : request.body(body).exchange();
    }

    protected String awaitToken(String email, String subject) {
        await().atMost(Duration.ofSeconds(30))
                .until(() -> !mailsTo(email, subject).isEmpty());
        var matcher = TOKEN.matcher(mailsTo(email, subject).getLast().getText());
        assertThat(matcher.find()).isTrue();
        return matcher.group(1);
    }

    protected List<SimpleMailMessage> mailsTo(String email, String subject) {
        return mockingDetails(mailSender).getInvocations()
                .stream()
                .map(invocation -> invocation.getArguments()[0])
                .filter(SimpleMailMessage.class::isInstance)
                .map(SimpleMailMessage.class::cast)
                .filter(message -> message.getTo()[0].equals(email) && subject.equals(message.getSubject()))
                .toList();
    }

    private String modelFor(EmbeddingPurpose purpose) {
        return purpose == EmbeddingPurpose.DOCUMENT ? "embed-v5.0-pro" : "embed-v5.0-fast";
    }

    protected record Session(TokenResponse tokens, String refreshCookie) {

        public String accessToken() {
            return tokens.accessToken();
        }

        public UUID userId() {
            return tokens.user().id();
        }

        public String email() {
            return tokens.user().email();
        }
    }
}
