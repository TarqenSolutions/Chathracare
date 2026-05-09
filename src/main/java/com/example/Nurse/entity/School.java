package com.example.Nurse.entity;

import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.*;
import lombok.*;

import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "schools", indexes = {
    @Index(name = "idx_school_govt_id", columnList = "govt_reg_id", unique = true)
})
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class School {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    private String address;
    @Column(name = "principal_name")
    private String principalName;
    @Column(name = "phone_no")
    private String phoneNumber;
    @Column(name = "govt_reg_id", unique = true)
    private String govtRegId;

    @Column(name = "is_screening_unlocked")
    @Getter(AccessLevel.NONE)
    @Setter(AccessLevel.NONE)
    @Builder.Default
    @com.fasterxml.jackson.annotation.JsonProperty("isScreeningUnlocked")
    private Boolean isScreeningUnlocked = false;

    @com.fasterxml.jackson.annotation.JsonProperty("isScreeningUnlocked")
    public boolean isScreeningUnlocked() {
        return isScreeningUnlocked != null && isScreeningUnlocked;
    }

    public void setScreeningUnlocked(Boolean screeningUnlocked) {
        isScreeningUnlocked = screeningUnlocked;
    }

    @ManyToMany(mappedBy = "schools")
    @JsonBackReference
    @Builder.Default
    private Set<Nurse> nurses = new HashSet<>();

    @Override
    public boolean equals(Object o) {
        if (this == o)
            return true;
        if (!(o instanceof School))
            return false;
        School school = (School) o;
        return id != null && id.equals(school.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
