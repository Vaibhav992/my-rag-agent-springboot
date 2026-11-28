package com.airesearch.service.impl;

import com.airesearch.service.RateLimitService;
import io.github.bucket4j.BucketConfiguration;
import io.github.bucket4j.ConsumptionProbe;
import io.github.bucket4j.distributed.ExpirationAfterWriteStrategy;
import io.github.bucket4j.distributed.proxy.ProxyManager;
import io.github.bucket4j.redis.lettuce.Bucket4jLettuce;
import io.lettuce.core.RedisClient;
import io.lettuce.core.codec.ByteArrayCodec;
import io.lettuce.core.codec.RedisCodec;
import io.lettuce.core.codec.StringCodec;
import java.time.Duration;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class RateLimitServiceImpl implements RateLimitService {

    private static final String KEY_PREFIX = "rate-limit:";
    private static final Duration EXPIRY_JITTER = Duration.ofSeconds(10);
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(2);

    private final LettuceConnectionFactory connectionFactory;
    private ProxyManager<String> buckets;

    public RateLimitServiceImpl(LettuceConnectionFactory connectionFactory) {
        this.connectionFactory = connectionFactory;
    }

    @Override
    public Optional<Duration> tryConsume(String key, int capacity, Duration period) {
        try {
            ConsumptionProbe probe = buckets()
                    .builder()
                    .build(KEY_PREFIX + key, () -> bucketOf(capacity, period))
                    .tryConsumeAndReturnRemaining(1);

            if (probe.isConsumed()) {
                return Optional.empty();
            }
            return Optional.of(Duration.ofNanos(probe.getNanosToWaitForRefill()));
        } catch (RuntimeException exception) {
            log.warn("Rate limiting is unavailable, allowing the request", exception);
            return Optional.empty();
        }
    }

    private BucketConfiguration bucketOf(int capacity, Duration period) {
        return BucketConfiguration.builder()
                .addLimit(limit -> limit.capacity(capacity).refillGreedy(capacity, period))
                .build();
    }

    private synchronized ProxyManager<String> buckets() {
        if (buckets == null) {
            var client = (RedisClient) connectionFactory.getRequiredNativeClient();
            var connection = client.connect(RedisCodec.of(StringCodec.UTF8, ByteArrayCodec.INSTANCE));
            var expiry = ExpirationAfterWriteStrategy.basedOnTimeForRefillingBucketUpToMax(EXPIRY_JITTER);

            buckets = Bucket4jLettuce.casBasedBuilder(connection)
                    .requestTimeout(REQUEST_TIMEOUT)
                    .expirationAfterWrite(expiry)
                    .build();
        }
        return buckets;
    }
}
