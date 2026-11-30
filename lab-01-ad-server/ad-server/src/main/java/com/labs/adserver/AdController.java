package com.labs.adserver;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.bind.annotation.*;
import java.net.InetAddress;
import java.time.Duration;
import java.util.*;

@RestController
@RequestMapping("/ads")
public class AdController {
    private final CampaignRepository repository;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    @Value("${app.cache.enabled:false}") private boolean cacheEnabled;
    @Value("${app.cache.lock-enabled:false}") private boolean lockEnabled;

    public AdController(CampaignRepository repository, StringRedisTemplate redisTemplate, ObjectMapper objectMapper) {
        this.repository = repository; this.redisTemplate = redisTemplate; this.objectMapper = objectMapper;
    }

    @GetMapping
    public Map<String, Object> getAds(@RequestParam(defaultValue = "tech") String category) throws Exception {
        String instanceId = InetAddress.getLocalHost().getHostName();
        String cacheKey = "ads:" + category;
        if (!cacheEnabled) {
            return Map.of("instance", instanceId, "source", "POSTGRES", "ads", repository.findTopAdsByCategory(category));
        }
        String cached = redisTemplate.opsForValue().get(cacheKey);
        if (cached != null) {
            return Map.of("instance", instanceId, "source", "REDIS_HIT", "ads", objectMapper.readValue(cached, new TypeReference<List<Campaign>>() {}));
        }
        if (lockEnabled) {
            Boolean acquired = redisTemplate.opsForValue().setIfAbsent("lock:" + cacheKey, UUID.randomUUID().toString(), Duration.ofSeconds(3));
            if (Boolean.FALSE.equals(acquired)) {
                Thread.sleep(60);
                String retry = redisTemplate.opsForValue().get(cacheKey);
                if (retry != null) {
                    return Map.of("instance", instanceId, "source", "REDIS_WAIT_HIT", "ads", objectMapper.readValue(retry, new TypeReference<List<Campaign>>() {}));
                }
            }
        }
        List<Campaign> ads = repository.findTopAdsByCategory(category);
        redisTemplate.opsForValue().set(cacheKey, objectMapper.writeValueAsString(ads), Duration.ofSeconds(5));
        return Map.of("instance", instanceId, "source", "POSTGRES_MISS", "ads", ads);
    }
}
