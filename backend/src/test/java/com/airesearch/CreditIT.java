package com.airesearch;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.airesearch.dto.BillingDtos.CreditBalanceResponse;
import com.airesearch.dto.BillingDtos.GrantCreditsRequest;
import com.airesearch.dto.BillingDtos.MeteredOperation;
import com.airesearch.dto.BillingDtos.TokenUsage;
import com.airesearch.entity.ProviderUsage.KeySource;
import com.airesearch.entity.ProviderUsage.UsageOutcome;
import com.airesearch.exception.ApplicationException;
import com.airesearch.exception.ErrorCode;
import com.airesearch.service.CreditService;
import com.airesearch.service.MeteringService;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class CreditIT extends IntegrationTest {

    private static final TokenUsage ESTIMATE = new TokenUsage(4_000, 800);

    @Autowired
    private CreditService credits;

    @Autowired
    private MeteringService metering;

    @Test
    void grantsWelcomeCreditsOnlyOnce() {
        String email = uniqueEmail();
        registerAndVerify(email);
        Session user = signIn(email);
        signIn(email);

        assertThat(balanceOf(user.userId()).available()).isEqualTo(100);
        assertThat(credits.history(user.userId(), 0, 10).items()).hasSize(1);
    }

    @Test
    void returnsTheUnusedPartOfAReservation() {
        UUID userId = newUser().userId();

        credits.reserve(userId, "op", 30);
        assertThat(balanceOf(userId)).isEqualTo(new CreditBalanceResponse(70, 30));

        assertThat(credits.settle(userId, "op", 12)).isEqualTo(12);

        assertThat(balanceOf(userId)).isEqualTo(new CreditBalanceResponse(88, 0));
    }

    @Test
    void neverChargesTheSameOperationTwice() {
        UUID userId = newUser().userId();

        credits.reserve(userId, "op", 10);
        credits.reserve(userId, "op", 10);
        credits.settle(userId, "op", 10);
        credits.settle(userId, "op", 10);

        assertThat(balanceOf(userId).available()).isEqualTo(90);
        assertThatThrownBy(() -> credits.reserve(userId, "op", 10)).isInstanceOf(ApplicationException.class);
    }

    @Test
    void neverLetsTheBalanceGoNegative() {
        UUID userId = newUser().userId();
        credits.reserve(userId, "large", 90);

        assertThatThrownBy(() -> credits.reserve(userId, "second", 20))
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INSUFFICIENT_CREDITS);
        assertThat(credits.settle(userId, "large", 500)).isEqualTo(100);
        assertThat(balanceOf(userId).available()).isZero();
    }

    @Test
    void cannotBeOverspentByParallelRequests() throws Exception {
        UUID userId = newUser().userId();
        List<Callable<Boolean>> attempts = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            String operationId = "parallel-" + i;
            attempts.add(() -> tryReserve(userId, operationId, 30));
        }

        long succeeded;
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            succeeded = 0;
            for (var result : executor.invokeAll(attempts)) {
                succeeded += result.get() ? 1 : 0;
            }
        }

        assertThat(succeeded).isEqualTo(3);
        assertThat(balanceOf(userId)).isEqualTo(new CreditBalanceResponse(10, 90));
    }

    @Test
    void releasesReservationsLeftByADeadProcess() {
        UUID userId = newUser().userId();
        credits.reserve(userId, "abandoned", 40);
        jdbcClient.sql("UPDATE credit_reservation SET expires_at = now() - interval '1 minute' WHERE user_id = :id")
                .param("id", userId)
                .update();

        credits.releaseOverdueReservations();

        assertThat(balanceOf(userId)).isEqualTo(new CreditBalanceResponse(100, 0));
        assertThat(credits.settle(userId, "abandoned", 15)).isEqualTo(15);
        assertThat(balanceOf(userId).available()).isEqualTo(85);
    }

    @Test
    void chargesOnlyDeliveredPlatformResults() {
        UUID userId = newUser().userId();
        var delivered = operation(userId, KeySource.PLATFORM);
        var withheld = operation(userId, KeySource.PLATFORM);

        metering.begin(delivered);
        long charged = metering.complete(delivered, ESTIMATE, UsageOutcome.DELIVERED);
        metering.begin(withheld);
        long refused = metering.complete(withheld, ESTIMATE, UsageOutcome.WITHHELD);

        assertThat(charged).isEqualTo(4);
        assertThat(refused).isZero();
        assertThat(balanceOf(userId)).isEqualTo(new CreditBalanceResponse(96, 0));
        assertThat(metering.complete(delivered, ESTIMATE, UsageOutcome.DELIVERED)).isEqualTo(4);
        assertThat(balanceOf(userId).available()).isEqualTo(96);
    }

    @Test
    void neverChargesUsageOfAUsersOwnKey() {
        UUID userId = newUser().userId();
        var operation = operation(userId, KeySource.OWN);

        metering.begin(operation);
        long charged = metering.complete(operation, new TokenUsage(900_000, 100_000), UsageOutcome.DELIVERED);

        assertThat(charged).isZero();
        assertThat(balanceOf(userId).available()).isEqualTo(100);
    }

    @Test
    void stopsAUserAtTheDailyTokenLimit() {
        UUID userId = newUser().userId();
        var tooLarge = new MeteredOperation(
                userId, "huge", "deepseek-flash", KeySource.PLATFORM, new TokenUsage(60_000, 0));

        assertThatThrownBy(() -> metering.begin(tooLarge))
                .extracting("errorCode")
                .isEqualTo(ErrorCode.BUDGET_EXCEEDED);
        assertThat(balanceOf(userId)).isEqualTo(new CreditBalanceResponse(100, 0));
    }

    @Test
    void countsARepeatedStartAgainstTheDailyLimitOnlyOnce() {
        UUID userId = newUser().userId();
        var operation = new MeteredOperation(
                userId, "redelivered", "deepseek-flash", KeySource.PLATFORM, new TokenUsage(30_000, 0));

        metering.begin(operation);
        metering.begin(operation);
        metering.complete(operation, new TokenUsage(1_000, 0), UsageOutcome.DELIVERED);
        var next = new MeteredOperation(
                userId, "next", "deepseek-flash", KeySource.PLATFORM, new TokenUsage(40_000, 0));

        metering.begin(next);

        assertThat(balanceOf(userId).reserved()).isPositive();
    }

    @Test
    void refusesToRewriteTheLedger() {
        newUser();

        assertThatThrownBy(() -> jdbcClient.sql("UPDATE credit_ledger SET amount = 1000000").update())
                .hasMessageContaining("append-only");
    }

    @Test
    void letsAnAdministratorGrantCreditsExactlyOncePerRequest() {
        UUID userId = newUser().userId();
        Session admin = administrator();
        var request = new GrantCreditsRequest(UUID.randomUUID(), 50, "Support goodwill");

        grant(admin, userId, request);
        grant(admin, userId, request);

        assertThat(balanceOf(userId).available()).isEqualTo(150);
    }

    @Test
    void keepsOrdinaryUsersFromGrantingThemselvesCredits() {
        Session user = newUser();

        client.post()
                .uri("/api/v1/admin/users/{id}/credits", user.userId())
                .headers(headers -> headers.setBearerAuth(user.accessToken()))
                .body(new GrantCreditsRequest(UUID.randomUUID(), 1_000, "Free money"))
                .exchange()
                .expectStatus()
                .isForbidden();

        client.get()
                .uri("/api/v1/credits")
                .headers(headers -> headers.setBearerAuth(user.accessToken()))
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody()
                .jsonPath("$.available")
                .isEqualTo(100);
    }

    private void grant(Session admin, UUID userId, GrantCreditsRequest request) {
        client.post()
                .uri("/api/v1/admin/users/{id}/credits", userId)
                .headers(headers -> headers.setBearerAuth(admin.accessToken()))
                .body(request)
                .exchange()
                .expectStatus()
                .isOk();
    }

    private boolean tryReserve(UUID userId, String operationId, long amount) {
        try {
            credits.reserve(userId, operationId, amount);
            return true;
        } catch (ApplicationException exception) {
            return false;
        }
    }

    private CreditBalanceResponse balanceOf(UUID userId) {
        return credits.balance(userId);
    }

    private MeteredOperation operation(UUID userId, KeySource keySource) {
        return new MeteredOperation(userId, UUID.randomUUID().toString(), "deepseek-flash", keySource, ESTIMATE);
    }
}
