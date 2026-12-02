package com.waterpump.api.service;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.stereotype.Service;
import java.time.Instant; import java.util.*; import java.util.concurrent.atomic.*;
@Service
public class SystemStatusService {
  private final RedisConnectionFactory redisCf;
  private final AtomicBoolean redisUp = new AtomicBoolean(false);
  private final AtomicLong lastCheck = new AtomicLong(0);
  private volatile Instant lastOnlineAt;
  private volatile Instant lastOfflineAt;
  public SystemStatusService(org.springframework.beans.factory.ObjectProvider<RedisConnectionFactory> cf){ this.redisCf = cf.getIfAvailable(); check(); }

  public boolean redisAvailable(){
    long now=System.currentTimeMillis();
    if(now-lastCheck.get() > 5000) check();
    return redisUp.get();
  }
  public synchronized void check(){
    boolean up=false;
    if(redisCf!=null){ try(var c=redisCf.getConnection()){ c.ping(); up=true; } catch(Exception ignored){} }
    boolean prev = redisUp.getAndSet(up);
    lastCheck.set(System.currentTimeMillis());
    if(up) lastOnlineAt=Instant.now();
    if(prev && !up) lastOfflineAt=Instant.now();
  }
  public Map<String,Object> status(){
    boolean up=redisAvailable();
    Map<String,Object> m = new LinkedHashMap<>();
    m.put("mode", up?"ONLINE":"OFFLINE");
    m.put("redis", up);
    m.put("checkedAt", Instant.now().toString());
    m.put("lastOnlineAt", lastOnlineAt==null?null:lastOnlineAt.toString());
    m.put("lastOfflineAt", lastOfflineAt==null?null:lastOfflineAt.toString());
    return m;
  }
}
