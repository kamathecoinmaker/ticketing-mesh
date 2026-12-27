package com.ticketingmesh.controller;
import com.ticketingmesh.entity.Seat;
import com.ticketingmesh.repository.SeatRepository;
import com.ticketingmesh.service.TicketService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/seats") @RequiredArgsConstructor
public class SeatController {
    private final TicketService ticketService;
    private final SeatRepository seatRepository;

    @PostMapping("/{id}/hold") public ResponseEntity<String> hold(@PathVariable Long id) {
        try { ticketService.holdSeat(id); return ResponseEntity.ok("Seat held"); }
        catch (RuntimeException e) { return ResponseEntity.status(HttpStatus.CONFLICT).body(e.getMessage()); }
    }
    @PostMapping("/{id}/purchase") public ResponseEntity<String> purchase(@PathVariable Long id) {
        try { ticketService.purchaseTicket(id); return ResponseEntity.ok("Purchased"); }
        catch (RuntimeException e) { return ResponseEntity.status(HttpStatus.CONFLICT).body(e.getMessage()); }
    }
    @PostMapping("/{id}/confirm") public ResponseEntity<String> confirm(@PathVariable Long id) {
        try { ticketService.finalizePurchase(id); return ResponseEntity.ok("Confirmed"); }
        catch (RuntimeException e) { return ResponseEntity.badRequest().body(e.getMessage()); }
    }
    @GetMapping("/{id}") public ResponseEntity<Seat> get(@PathVariable Long id) {
        return seatRepository.findById(id).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }
}
