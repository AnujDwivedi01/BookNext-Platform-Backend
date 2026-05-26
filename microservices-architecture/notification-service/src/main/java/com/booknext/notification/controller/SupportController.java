package com.booknext.notification.controller;

import com.booknext.notification.dto.SupportTicketRequest;
import com.booknext.notification.entity.SupportTicket;
import com.booknext.notification.repository.SupportTicketRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/notifications/support")
@RequiredArgsConstructor
public class SupportController {

    private final SupportTicketRepository supportTicketRepository;

    @PostMapping("/send")
    public SupportTicket sendTicket(@RequestBody SupportTicketRequest request) {
        System.out.println("Received Support Ticket: " + request);
        SupportTicket ticket = SupportTicket.builder()
                .userId(request.getUserId())
                .userName(request.getUserName())
                .userEmail(request.getUserEmail())
                .message(request.getMessage())
                .status("OPEN")
                .build();
        SupportTicket saved = supportTicketRepository.save(ticket);
        System.out.println("Saved Ticket: " + saved);
        return saved;
    }

    @GetMapping("/my/{userId}")
    public List<SupportTicket> getMyTickets(@PathVariable Long userId) {
        System.out.println("Fetching tickets for user: " + userId);
        return supportTicketRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    @GetMapping("/all")
    public List<SupportTicket> getAllTickets() {
        System.out.println("Admin fetching all support tickets");
        return supportTicketRepository.findAllByOrderByCreatedAtDesc();
    }

    @PutMapping("/{id}/resolve")
    public SupportTicket resolveTicket(@PathVariable Long id) {
        SupportTicket ticket = supportTicketRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Ticket not found"));
        ticket.setStatus("RESOLVED");
        return supportTicketRepository.save(ticket);
    }
}
