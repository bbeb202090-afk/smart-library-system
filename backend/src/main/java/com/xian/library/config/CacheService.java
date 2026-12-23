package com.xian.library.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Optional;

/**
 * 可选缓存。CACHE_ENABLED=false 时不访问 Redis；Redis 异常时记录日志并回源 MySQL。
 */
@Service
public class CacheService {

    private static final Logger log = LoggerFactory.getLogger(CacheService.class);

    private final ObjectProvider<RedisTemplate<String, Object>> templateProvider;
    private final ObjectMapper objectMapper;

    public CacheService(ObjectProvider<RedisTemplate<String, Object>> templateProvider, ObjectMapper objectMapper) {
        this.templateProvider = templateProvider;
        this.objectMapper = objectMapper;
    }

    private RedisTemplate<String, Object> template() {
        return templateProvider.getIfAvailable();
    }

    public <T> Optional<T> get(String key, Class<T> type) {
        RedisTemplate<String, Object> template = template();
        if (template == null) {
            return Optional.empty();
        }
        try {
            Object cached = template.opsForValue().get(key);
            if (cached == null) {
                return Optional.empty();
            }
            return Optional.of(objectMapper.convertValue(cached, type));
        } catch (Exception e) {
            log.warn("Redis 读取失败，回源 MySQL：{}", e.getMessage());
            return Optional.empty();
        }
    }

    public void put(String key, Object value, Duration ttl) {
        RedisTemplate<String, Object> template = template();
        if (template == null) {
            return;
        }
        try {
            template.opsForValue().set(key, value, ttl);
        } catch (Exception e) {
            log.warn("Redis 写入失败，忽略缓存：{}", e.getMessage());
        }
    }

    public void evict(String key) {
        RedisTemplate<String, Object> template = template();
        if (template == null) {
            return;
        }
        try {
            template.delete(key);
        } catch (Exception e) {
            log.warn("Redis 删除失败：{}", e.getMessage());
        }
    }
}
