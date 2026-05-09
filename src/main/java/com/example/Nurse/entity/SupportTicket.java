package com.example.Nurse.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import java.time.LocalDateTime;

@Entity
@Table(name = "support_tickets")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SupportTicket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;
    private String email;
    private String school;
    
    @Column(length = 2000)
    private String message;

    private String ticketType; // e.g., "Hardware", "Software", "Access", "Other"
    private String priority; // e.g., "45 mins", "1-2 hrs", "2-3 hrs"
    private String status; // e.g., "OPEN", "PENDING", "RESOLVED"

    @CreationTimestamp
    private LocalDateTime createdAt;
}
