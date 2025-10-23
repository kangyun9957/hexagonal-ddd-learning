package com.example.learning.infrastructure.cache;

import com.example.learning.application.port.out.TaskCachePort;
import com.example.learning.domain.task.Task;
import com.example.learning.domain.task.TaskId;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Optional;

/**
 * TaskCacheAdapter - Redis 캐시 어댑터
 *
 * TaskCachePort의 구현체입니다.
 * - Redis를 사용한 캐싱
 * - JSON 직렬화/역직렬화
 * - TTL(Time To Live) 설정
 */
@Component
public class TaskCacheAdapter implements TaskCachePort {

    private static final Logger log = LoggerFactory.getLogger(TaskCacheAdapter.class);
    private static final String CACHE_KEY_PREFIX = "task:";
    private static final Duration CACHE_TTL = Duration.ofMinutes(30);

    private final RedisTemplate<String, String> redisTemplate;
    private final ObjectMapper objectMapper;

    public TaskCacheAdapter(RedisTemplate<String, String> redisTemplate) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
    }

    @Override
    public Optional<Task> get(TaskId taskId) {
        try {
            String key = buildKey(taskId);
            String json = redisTemplate.opsForValue().get(key);

            if (json == null) {
                log.debug("Cache miss for task: {}", taskId.getValue());
                return Optional.empty();
            }

            log.debug("Cache hit for task: {}", taskId.getValue());
            TaskCacheData cacheData = objectMapper.readValue(json, TaskCacheData.class);
            return Optional.of(cacheData.toDomain());

        } catch (JsonProcessingException e) {
            log.error("Failed to deserialize task from cache: {}", taskId.getValue(), e);
            return Optional.empty();
        }
    }

    @Override
    public void put(Task task) {
        try {
            String key = buildKey(task.getId());
            TaskCacheData cacheData = TaskCacheData.from(task);
            String json = objectMapper.writeValueAsString(cacheData);

            redisTemplate.opsForValue().set(key, json, CACHE_TTL);
            log.debug("Cached task: {}", task.getId().getValue());

        } catch (JsonProcessingException e) {
            log.error("Failed to serialize task to cache: {}", task.getId().getValue(), e);
        }
    }

    @Override
    public void evict(TaskId taskId) {
        String key = buildKey(taskId);
        redisTemplate.delete(key);
        log.debug("Evicted task from cache: {}", taskId.getValue());
    }

    private String buildKey(TaskId taskId) {
        return CACHE_KEY_PREFIX + taskId.getValue();
    }
}
