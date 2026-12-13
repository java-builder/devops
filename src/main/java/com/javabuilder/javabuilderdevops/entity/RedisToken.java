package com.javabuilder.javabuilderdevops.entity;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.redis.core.RedisHash;
import org.springframework.data.redis.core.TimeToLive;
import java.util.concurrent.TimeUnit;

@RedisHash("redis_token")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RedisToken {

    @Id
    private String jti;

    private String userId;

    @TimeToLive(unit = TimeUnit.SECONDS)
    private long ttl;
}
