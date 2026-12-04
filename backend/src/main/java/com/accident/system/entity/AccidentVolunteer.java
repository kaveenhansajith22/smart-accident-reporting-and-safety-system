package com.accident.system.entity;

import com.accident.system.enums.VolunteerResponseStatus;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "accident_volunteers")
public class AccidentVolunteer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long accidentId;
    private Long volunteerId;

    @Enumerated(EnumType.STRING)
    private VolunteerResponseStatus status = VolunteerResponseStatus.ACCEPTED;

    private LocalDateTime createdAt;
}