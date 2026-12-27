package com.ticketingmesh.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;

import jakarta.annotation.PostConstruct;

@Configuration
public class RedisConfig {

    @Autowired
    private RedisConnectionFactory connectionFactory;

    @PostConstruct
    public void enableKeyspaceNotifications() {
        try {
            connectionFactory.getConnection().setConfig("notify-keyspace-events", "Ex");
        } catch (Exception e) {
            // Ignore if Redis doesn't support CONFIG or notifications are already set
        }
    }
}
