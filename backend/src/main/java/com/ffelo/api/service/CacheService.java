package com.ffelo.api.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import java.util.Set;
import java.util.concurrent.TimeUnit;

@Service
public class CacheService {
    
    @Autowired
    private RedisTemplate<String, Object> redisTemplate;
    
    @Autowired
    private CacheManager cacheManager;
    
    // Player data caching methods
    @Cacheable(value = "playerData", key = "'player:' + #playerId")
    public Object cachePlayerData(Long playerId, Object data) {
        return data;
    }
    
    @CacheEvict(value = "playerData", key = "'player:' + #playerId")
    public void evictPlayerData(Long playerId) {
        // Cache eviction handled by annotation
    }
    
    @CacheEvict(value = "playerData", allEntries = true)
    public void evictAllPlayerData() {
        // Evict all player data cache
    }
    
    // ELO calculations caching
    @Cacheable(value = "eloCalculations", key = "'elo:' + #playerId + ':' + #season + ':' + #week")
    public Object cacheEloCalculation(Long playerId, Integer season, Integer week, Object calculation) {
        return calculation;
    }
    
    @CacheEvict(value = "eloCalculations", key = "'elo:' + #playerId + ':' + #season + ':' + #week")
    public void evictEloCalculation(Long playerId, Integer season, Integer week) {
        // Cache eviction handled by annotation
    }
    
    // Analytics caching
    @Cacheable(value = "analytics", key = "'analytics:' + #analyticsType")
    public Object cacheAnalytics(String analyticsType, Object data) {
        return data;
    }
    
    @CacheEvict(value = "analytics", allEntries = true)
    public void evictAllAnalytics() {
        // Evict all analytics cache
    }
    
    // Team data caching
    @Cacheable(value = "teams", key = "'teams:all'")
    public Object cacheAllTeams(Object teams) {
        return teams;
    }
    
    @Cacheable(value = "teams", key = "'team:' + #teamId")
    public Object cacheTeam(Long teamId, Object team) {
        return team;
    }
    
    // Historical data caching
    @Cacheable(value = "historicalData", key = "'history:' + #playerId + ':' + #season")
    public Object cachePlayerHistory(Long playerId, Integer season, Object history) {
        return history;
    }
    
    // Projections caching
    @Cacheable(value = "projections", key = "'projection:' + #playerId + ':' + #week")
    public Object cachePlayerProjection(Long playerId, Integer week, Object projection) {
        return projection;
    }
    
    // Manual cache operations
    public void setWithExpiry(String key, Object value, long timeout, TimeUnit unit) {
        redisTemplate.opsForValue().set(key, value, timeout, unit);
    }
    
    public Object get(String key) {
        return redisTemplate.opsForValue().get(key);
    }
    
    public void delete(String key) {
        redisTemplate.delete(key);
    }
    
    public void deletePattern(String pattern) {
        Set<String> keys = redisTemplate.keys(pattern);
        if (keys != null && !keys.isEmpty()) {
            redisTemplate.delete(keys);
        }
    }
    
    public boolean exists(String key) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(key));
    }
    
    public void expire(String key, long timeout, TimeUnit unit) {
        redisTemplate.expire(key, timeout, unit);
    }
    
    // Batch operations
    public void setMultiple(String keyPrefix, Object... values) {
        for (int i = 0; i < values.length; i++) {
            redisTemplate.opsForValue().set(keyPrefix + ":" + i, values[i]);
        }
    }
    
    // Clear all caches
    public void clearAllCaches() {
        cacheManager.getCacheNames().forEach(cacheName -> {
            var cache = cacheManager.getCache(cacheName);
            if (cache != null) {
                cache.clear();
            }
        });
    }
    
    // Get cache statistics (if available)
    public String getCacheStats() {
        StringBuilder stats = new StringBuilder();
        cacheManager.getCacheNames().forEach(cacheName -> {
            var cache = cacheManager.getCache(cacheName);
            if (cache != null) {
                stats.append("Cache: ").append(cacheName).append(" - Native Cache: ")
                     .append(cache.getNativeCache().getClass().getSimpleName()).append("\n");
            }
        });
        return stats.toString();
    }
    
    // Rate limiting using Redis
    public boolean isRateLimited(String identifier, int maxRequests, long windowSeconds) {
        String key = "rate_limit:" + identifier;
        String currentCount = (String) redisTemplate.opsForValue().get(key);
        
        if (currentCount == null) {
            redisTemplate.opsForValue().set(key, "1", windowSeconds, TimeUnit.SECONDS);
            return false;
        }
        
        int count = Integer.parseInt(currentCount);
        if (count >= maxRequests) {
            return true; // Rate limited
        }
        
        redisTemplate.opsForValue().increment(key);
        return false;
    }
    
    // Session-like data storage
    public void storeUserSession(String sessionId, Object sessionData, long timeoutMinutes) {
        String key = "session:" + sessionId;
        redisTemplate.opsForValue().set(key, sessionData, timeoutMinutes, TimeUnit.MINUTES);
    }
    
    public Object getUserSession(String sessionId) {
        String key = "session:" + sessionId;
        return redisTemplate.opsForValue().get(key);
    }
    
    public void invalidateUserSession(String sessionId) {
        String key = "session:" + sessionId;
        redisTemplate.delete(key);
    }
}