package com.Roomly.hotel_management_system.security.ratelimit;

import java.nio.ByteBuffer;
import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.github.bucket4j.distributed.ExpirationAfterWriteStrategy;
import io.github.bucket4j.distributed.proxy.ProxyManager;
import io.github.bucket4j.redis.lettuce.Bucket4jLettuce;
import io.lettuce.core.RedisClient;
import io.lettuce.core.RedisURI;
import io.lettuce.core.codec.ByteArrayCodec;
import io.lettuce.core.codec.RedisCodec;
import io.lettuce.core.codec.StringCodec;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Configuration
public class RateLimitConfig {
    @Bean(destroyMethod = "shutdown")
    public RedisClient rateLimitRedisClient(
            @Value("${spring.data.redis.host:localhost}") String host,
            @Value("${spring.data.redis.port:6379}") int port) {

        log.info("[RateLimit] Configuring RedisClient for Rate Limiting at {}:{}", host, port);

        return RedisClient.create(RedisURI.builder()
                .withHost(host)
                .withPort(port)
                .build());
    }

    @Bean
    public ProxyManager<String> rateLimitProxyManager(RedisClient rateLimitRedisClient) {
        log.info("[RateLimit] Initializing Bucket4j Lettuce ProxyManager for distributed rate limiting");
        var connection = rateLimitRedisClient.connect(new RedisCodec<String, byte[]>() {
            private final StringCodec keyCodec = StringCodec.UTF8;

            @Override
            public String decodeKey(ByteBuffer bytes) {
                return keyCodec.decodeKey(bytes);
            }

            @Override
            public byte[] decodeValue(ByteBuffer bytes) {
                return bytes == null ? null : ByteArrayCodec.INSTANCE.decodeValue(bytes);
            }

            @Override
            public ByteBuffer encodeKey(String key) {
                return keyCodec.encodeKey(key);
            }

            @Override
            public ByteBuffer encodeValue(byte[] value) {
                return ByteArrayCodec.INSTANCE.encodeValue(value);
            }
        });

        return Bucket4jLettuce.casBasedBuilder(connection)
                .expirationAfterWrite(
                        ExpirationAfterWriteStrategy.basedOnTimeForRefillingBucketUpToMax(Duration.ofHours(24)))
                .build();
    }
}
