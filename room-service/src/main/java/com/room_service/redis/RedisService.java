package com.room_service.redis;

import java.time.Duration;
import java.util.Optional;
import java.util.Set;

import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class RedisService {
    private final StringRedisTemplate stringRedisTemplate;

    public void set(String key, String value, Duration ttl) {
        if (key != null && value != null && ttl != null) {
            stringRedisTemplate.opsForValue().set(key, value, ttl);
        }
    }

    public Optional<String> get(String key) {
        if (key == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(stringRedisTemplate.opsForValue().get(key));

    }

    public void delete(String key) {
        if (key != null) {
            stringRedisTemplate.delete(key);
        }
    }

    public boolean hasKey(String key) {
        if (key == null) {
            return false;
        }
        Boolean exists = stringRedisTemplate.hasKey(key);

        return Boolean.TRUE.equals(exists);
    }

    public Set<String> scanKeys(String pattern) {
        if (pattern == null) {
            return java.util.Collections.emptySet();
        }
        return stringRedisTemplate.execute((org.springframework.data.redis.core.RedisCallback<Set<String>>) connection -> {
            Set<String> keys = new java.util.HashSet<>();
            ScanOptions scanOptions = ScanOptions.scanOptions()
                    .match(pattern)
                    .count(100)
                    .build();

            try (var cursor = connection.keyCommands().scan(scanOptions)) {
                while (cursor.hasNext()) {
                    keys.add(new String(cursor.next(), java.nio.charset.StandardCharsets.UTF_8));
                }
            }
            return keys;
        });
    }

    public void deletePattern(String pattern) {
        Set<String> keys = scanKeys(pattern);
        if (keys != null && !keys.isEmpty()) {
            stringRedisTemplate.delete(keys);
        }
    }
}
