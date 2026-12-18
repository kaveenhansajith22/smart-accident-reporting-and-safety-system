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

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getAccidentId() { return accidentId; }
    public void setAccidentId(Long accidentId) { this.accidentId = accidentId; }

    public Long getVolunteerId() { return volunteerId; }
    public void setVolunteerId(Long volunteerId) { this.volunteerId = volunteerId; }

    public VolunteerResponseStatus getStatus() { return status; }
    public void setStatus(VolunteerResponseStatus status) { this.status = status; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}