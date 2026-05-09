package com.example.Nurse.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name="nurses")
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Builder
public class Nurse {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;

    @ManyToMany
    @JoinTable(
            name = "nurse_schools",
            joinColumns = @JoinColumn(name = "nurse_id"),
            inverseJoinColumns = @JoinColumn(name = "school_id")
    )
    @Builder.Default
    private Set<School> schools = new HashSet<>();
}