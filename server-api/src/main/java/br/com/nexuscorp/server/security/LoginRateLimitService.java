package br.com.nexuscorp.server.security;

import br.com.nexuscorp.server.config.SecurityProperties;
import br.com.nexuscorp.server.exception.RateLimitExceededException;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.ConsumptionProbe;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

@Service
public class LoginRateLimitService {

    private final SecurityProperties properties;
    private final ConcurrentHashMap<String, Bucket> buckets = new ConcurrentHashMap<>();

    public LoginRateLimitService(SecurityProperties properties) {
        this.properties = properties;
    }

    public void verificarTentativa(String ipOrigem, String login) {
        String key = ipOrigem + ":" + login.toLowerCase();
        Bucket bucket = buckets.computeIfAbsent(key, k -> criarBucket());
        ConsumptionProbe probe = bucket.tryConsumeAndReturnRemaining(1);

        if (!probe.isConsumed()) {
            long waitSeconds = Math.max(1L, TimeUnit.NANOSECONDS.toSeconds(probe.getNanosToWaitForRefill()));
            throw new RateLimitExceededException(
                    "Muitas tentativas de login falhas. Aguarde " + waitSeconds + " segundos e tente novamente.",
                    waitSeconds
            );
        }
    }

    public void limparAposSucesso(String ipOrigem, String login) {
        buckets.remove(ipOrigem + ":" + login.toLowerCase());
    }

    private Bucket criarBucket() {
        int capacity = properties.getRateLimit().getLoginCapacity();
        int refillMinutes = properties.getRateLimit().getLoginRefillMinutes();
        Bandwidth limit = Bandwidth.builder()
                .capacity(capacity)
                .refillIntervally(capacity, Duration.ofMinutes(refillMinutes))
                .build();
        return Bucket.builder().addLimit(limit).build();
    }
}