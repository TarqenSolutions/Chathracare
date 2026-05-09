package com.example.Nurse.dto;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TicketRequestDTO {
    private String name;
    private String email;
    private String school;
    private String message;
    private String ticketType;
    private String priority;
}
