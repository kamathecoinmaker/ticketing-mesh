package com.ticketingmesh.listener;
import com.ticketingmesh.entity.Seat;
import com.ticketingmesh.entity.SeatStatus;
import com.ticketingmesh.repository.SeatRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.util.Optional;

@Slf4j @Component @RequiredArgsConstructor
public class SeatExpiryListener {
    private final SeatRepository seatRepository;
    private final RabbitTemplate rabbitTemplate;
    private final SimpMessagingTemplate messagingTemplate;

    public void handleMessage(String expiredKey) {
        if (expiredKey == null || !expiredKey.startsWith("hold:seat:")) return;
        try { releaseHold(Long.parseLong(expiredKey.substring("hold:seat:".length()))); }
        catch (NumberFormatException e) { log.error("Invalid hold key: {}", expiredKey); }
    }

    @Transactional
    void releaseHold(Long seatId) {
        Optional<Seat> seatOpt = seatRepository.findById(seatId);
        if (seatOpt.isEmpty()) return;
        Seat seat = seatOpt.get();
        if (seat.getStatus() == SeatStatus.PENDING) {
            seat.setStatus(SeatStatus.AVAILABLE);
            seatRepository.save(seat);
            rabbitTemplate.convertAndSend("seat.updates", "", seat);
            messagingTemplate.convertAndSend("/topic/seats", seat);
            log.info("Seat {} hold expired, reset to AVAILABLE", seatId);
        }
    }
}
