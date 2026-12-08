package com.ms_proximity_detection.ms_proximity_detection;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.Set;

@Service
public class ProximityRulesService {
    private final StringRedisTemplate redisTemplate;

    public ProximityRulesService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public Set<String> getRestrictedUsers(String userId) {
        Set<String> members = redisTemplate.opsForSet()
                .members("restricted:users:" + userId);
        return members == null ? Collections.emptySet() : members;
    }

    public Double getThreshold(String userId, String otherUserId) {
        String value = redisTemplate.opsForValue()
                .get("restricted:threshold:" + userId + ":" + otherUserId);
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
