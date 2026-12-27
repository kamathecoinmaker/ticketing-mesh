package com.ticketingmesh.config;
import org.springframework.amqp.core.FanoutExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {
    public static final String SEAT_UPDATES_EXCHANGE = "seat.updates";
    @Bean FanoutExchange seatUpdatesExchange() { return new FanoutExchange(SEAT_UPDATES_EXCHANGE, true, false); }
}
