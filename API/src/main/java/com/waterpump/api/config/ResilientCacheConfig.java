package com.waterpump.api.config;

import org.slf4j.Logger; import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.Cache; import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.*; import org.springframework.data.redis.cache.*; import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import java.time.Duration; import java.util.*; import java.util.concurrent.*; import java.util.concurrent.atomic.*;

@Configuration
@EnableCaching
@Primary
public class ResilientCacheConfig {
  private static final Logger log = LoggerFactory.getLogger(ResilientCacheConfig.class);

  @Bean
  @Primary
  public CacheManager resilientCacheManager(ObjectProvider<RedisConnectionFactory> cfProvider, @Value("${app.cache.ttl-seconds:300}") long ttl) {
    ConcurrentMapCacheManager local = new ConcurrentMapCacheManager("products","customers","dashboard");
    CacheManager redis = null;
    RedisConnectionFactory cf = cfProvider.getIfAvailable();
    if (cf != null) {
      try {
        RedisCacheConfiguration def = RedisCacheConfiguration.defaultCacheConfig().entryTtl(Duration.ofSeconds(ttl)).disableCachingNullValues();
        Map<String, RedisCacheConfiguration> configs = new HashMap<>();
        configs.put("products", def.entryTtl(Duration.ofMinutes(10)));
        configs.put("customers", def.entryTtl(Duration.ofMinutes(5)));
        configs.put("dashboard", def.entryTtl(Duration.ofMinutes(1)));
        redis = RedisCacheManager.builder(cf).cacheDefaults(def).withInitialCacheConfigurations(configs).build();
      } catch (Exception e) { log.warn("Redis cache manager unavailable, using local cache: {}", e.toString()); }
    }
    return new ResilientCacheManager(redis, local);
  }

  static class ResilientCacheManager implements CacheManager {
    private final CacheManager redis; private final CacheManager local;
    private final AtomicBoolean redisUp = new AtomicBoolean(true);
    private final AtomicLong lastCheck = new AtomicLong(0);
    private final long checkIntervalMs = 5000;
    ResilientCacheManager(CacheManager redis, CacheManager local){ this.redis=redis; this.local=local; if(redis==null) redisUp.set(false); }

    boolean canUseRedis(){
      if(redis==null) return false;
      long now=System.currentTimeMillis(), last=lastCheck.get();
      if(redisUp.get() && now-last < checkIntervalMs) return true;
      if(now-last < checkIntervalMs) return redisUp.get();
      if(lastCheck.compareAndSet(last, now)){
        try { Cache c = redis.getCache("products"); if(c!=null) c.get("__health__", String.class); redisUp.set(true); }
        catch(Exception e){ redisUp.set(false); }
      }
      return redisUp.get();
    }

    @Override public Cache getCache(String name) {
      Cache l = local.getCache(name);
      if(l==null) return null;
      if(canUseRedis()){
        try { Cache r = redis.getCache(name); if(r!=null) return new ResilientCache(name, r, l, redisUp); } catch(Exception e){ redisUp.set(false); }
      }
      return l;
    }
    @Override public Collection<String> getCacheNames(){ return local.getCacheNames(); }
  }

  static class ResilientCache implements Cache {
    private final String name; private final Cache redis; private final Cache local; private final AtomicBoolean redisUp;
    ResilientCache(String name, Cache redis, Cache local, AtomicBoolean redisUp){ this.name=name; this.redis=redis; this.local=local; this.redisUp=redisUp; }
    @Override public String getName(){ return name; }
    @Override public Object getNativeCache(){ return redisUp.get()?redis.getNativeCache():local.getNativeCache(); }
    @Override public ValueWrapper get(Object key){
      if(redisUp.get()){ try { ValueWrapper v=redis.get(key); if(v!=null){ local.put(key, v.get()); return v; } } catch(Exception e){ redisUp.set(false); } }
      return local.get(key);
    }
    @Override public <T> T get(Object key, Class<T> type){
      if(redisUp.get()){ try { T v=redis.get(key,type); if(v!=null){ local.put(key,v); return v; } } catch(Exception e){ redisUp.set(false); } }
      return local.get(key,type);
    }
    @Override public <T> T get(Object key, Callable<T> valueLoader){
      ValueWrapper v=get(key);
      if(v!=null) return (T) v.get();
      try { T val=valueLoader.call(); put(key,val); return val; }
      catch(Exception e){ throw new ValueRetrievalException(key, valueLoader, e); }
    }
    @Override public void put(Object key, Object value){
      local.put(key,value);
      if(redisUp.get()){ try { redis.put(key,value); } catch(Exception e){ redisUp.set(false); } }
    }
    @Override public void evict(Object key){ local.evict(key); if(redisUp.get()){ try { redis.evict(key); } catch(Exception e){ redisUp.set(false); } } }
    @Override public void clear(){ local.clear(); if(redisUp.get()){ try { redis.clear(); } catch(Exception e){ redisUp.set(false); } } }
  }
}
