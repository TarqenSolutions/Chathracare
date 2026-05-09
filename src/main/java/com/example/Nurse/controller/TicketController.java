package com.example.Nurse.controller;

import com.example.Nurse.dto.TicketRequestDTO;
import com.example.Nurse.entity.SupportTicket;
import com.example.Nurse.repository.SupportTicketRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/tickets")
@Slf4j
public class TicketController {

    @Autowired
    private SupportTicketRepository supportTicketRepository;

    @PostMapping
    public ResponseEntity<?> submitTicket(@RequestBody TicketRequestDTO request) {
        log.info("=== SUPPORT TICKET RECEIVED ===");
        log.info("From: {} <{}>", request.getName(), request.getEmail());
        log.info("Type: {} | Priority: {}", request.getTicketType(), request.getPriority());
        
        SupportTicket ticket = SupportTicket.builder()
                .name(request.getName())
                .email(request.getEmail())
                .school(request.getSchool())
                .message(request.getMessage())
                .ticketType(request.getTicketType())
                .priority(request.getPriority())
                .status("OPEN") // Default status
                .build();
                
        supportTicketRepository.save(ticket);

        return ResponseEntity.ok(Map.of(
                "message", "Ticket submitted successfully!",
                "success", true));
    }

    @GetMapping
    public ResponseEntity<List<SupportTicket>> getAllTickets() {
        return ResponseEntity.ok(supportTicketRepository.findAllByOrderByCreatedAtDesc());
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<?> updateTicketStatus(@PathVariable Long id, @RequestBody Map<String, String> body) {
        String newStatus = body.get("status");
        return supportTicketRepository.findById(id).map(ticket -> {
            ticket.setStatus(newStatus);
            supportTicketRepository.save(ticket);
            return ResponseEntity.ok(Map.of("message", "Ticket status updated to " + newStatus, "success", true));
        }).orElseGet(() -> ResponseEntity.notFound().build());
    }
}
