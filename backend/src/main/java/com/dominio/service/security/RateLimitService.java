package com.dominio.service.security;

import com.dominio.exception.TooManyRequestsException;
import io.github.bucket4j.Bucket;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class RateLimitService {

    private static final int CHECKOUT_PER_MINUTE = 5;
    private static final int LOGIN_MAX_FAILURES = 5;
    private static final Duration LOGIN_BLOCK = Duration.ofMinutes(15);

    private final Map<String, Bucket> checkoutBuckets = new ConcurrentHashMap<>();
    private final Map<String, Bucket> loginFailureBuckets = new ConcurrentHashMap<>();

    public void checkCheckout(String clientIp) {
        var bucket = checkoutBuckets.computeIfAbsent(key(clientIp), ip -> Bucket.builder()
                .addLimit(limit -> limit.capacity(CHECKOUT_PER_MINUTE).refillGreedy(CHECKOUT_PER_MINUTE, Duration.ofMinutes(1)))
                .build());
        var probe = bucket.tryConsumeAndReturnRemaining(1);
        if (!probe.isConsumed()) {
            throw new TooManyRequestsException(Duration.ofNanos(probe.getNanosToWaitForRefill()));
        }
    }

    public void checkLoginAllowed(String clientIp) {
        var bucket = loginFailureBuckets.get(key(clientIp));
        if (bucket != null && bucket.getAvailableTokens() <= 0) {
            var wait = bucket.estimateAbilityToConsume(1).getNanosToWaitForRefill();
            throw new TooManyRequestsException(Duration.ofNanos(wait));
        }
    }

    public void registerLoginFailure(String clientIp) {
        loginFailureBuckets.computeIfAbsent(key(clientIp), ip -> Bucket.builder()
                        .addLimit(limit -> limit.capacity(LOGIN_MAX_FAILURES).refillIntervally(LOGIN_MAX_FAILURES, LOGIN_BLOCK))
                        .build())
                .tryConsume(1);
    }

    public void resetLogin(String clientIp) {
        loginFailureBuckets.remove(key(clientIp));
    }

    @Scheduled(fixedDelay = 10, timeUnit = java.util.concurrent.TimeUnit.MINUTES)
    public void cleanup() {
        checkoutBuckets.values().removeIf(bucket -> bucket.getAvailableTokens() >= CHECKOUT_PER_MINUTE);
        loginFailureBuckets.values().removeIf(bucket -> bucket.getAvailableTokens() >= LOGIN_MAX_FAILURES);
    }

    private String key(String clientIp) {
        return clientIp == null ? "unknown" : clientIp;
    }
}
