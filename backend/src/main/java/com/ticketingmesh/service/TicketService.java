package com.ticketingmesh.service;
import com.ticketingmesh.entity.Seat;
import com.ticketingmesh.entity.SeatStatus;
import com.ticketingmesh.repository.SeatRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.concurrent.TimeUnit;

@Service @RequiredArgsConstructor @Slf4j
public class TicketService {
    private final SeatRepository seatRepository;
    private final RedissonClient redisson;
    private final StringRedisTemplate redisTemplate;
    private final RabbitTemplate rabbitTemplate;
    private final SimpMessagingTemplate messagingTemplate;

    @Transactional
    public void holdSeat(Long seatId) {
        Seat seat = seatRepository.findById(seatId).orElseThrow(() -> new RuntimeException("Seat not found"));
        if (seat.getStatus() != SeatStatus.AVAILABLE) throw new RuntimeException("Seat is not available for hold");
        seat.setStatus(SeatStatus.PENDING);
        seatRepository.save(seat);
        redisTemplate.opsForValue().set("hold:seat:" + seatId, "held", 10, TimeUnit.MINUTES);
        messagingTemplate.convertAndSend("/topic/seats", seat);
        rabbitTemplate.convertAndSend("seat.updates", "", seat);
        log.info("User '{}' held seat {}", getCurrentUsername(), seatId);
    }

    @Transactional
    public void purchaseTicket(Long seatId) {
        String lockKey = "lock:seat:" + seatId;
        RLock lock = redisson.getLock(lockKey);
        boolean acquired = false;
        try {
            acquired = lock.tryLock(2, 10, TimeUnit.SECONDS);
            if (!acquired) throw new RuntimeException("System busy");
            Seat seat = seatRepository.findById(seatId).orElseThrow(() -> new RuntimeException("Seat not found"));
            if (seat.getStatus() != SeatStatus.AVAILABLE) throw new RuntimeException("Seat not available");
            seat.setStatus(SeatStatus.SOLD);
            seatRepository.save(seat);
            rabbitTemplate.convertAndSend("seat.updates", "", seat);
            messagingTemplate.convertAndSend("/topic/seats", seat);
            log.info("User '{}' purchased seat {}", getCurrentUsername(), seatId);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Lock acquisition interrupted", e);
        } finally { if (acquired) lock.unlock(); }
    }

    @Transactional
    public void finalizePurchase(Long seatId) {
        Seat seat = seatRepository.findById(seatId).orElseThrow(() -> new RuntimeException("Seat not found"));
        if (seat.getStatus() != SeatStatus.PENDING) throw new RuntimeException("Seat must be in PENDING state to finalize");
        seat.setStatus(SeatStatus.SOLD);
        seatRepository.save(seat);
        redisTemplate.delete("hold:seat:" + seatId);
        rabbitTemplate.convertAndSend("seat.updates", "", seat);
        messagingTemplate.convertAndSend("/topic/seats", seat);
        log.info("User '{}' finalized purchase for seat {}", getCurrentUsername(), seatId);
    }

    private String getCurrentUsername() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        return (auth != null) ? auth.getName() : "anonymous";
    }
}
