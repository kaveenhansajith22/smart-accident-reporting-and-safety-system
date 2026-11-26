package com.accident.system.entity;

import com.accident.system.enums.VolunteerStatus;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "volunteer_profiles")
public class VolunteerProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true)
    private Long userId;

    private String qualification;
    private String certificateNo;

    @Enumerated(EnumType.STRING)
    private VolunteerStatus status = VolunteerStatus.PENDING;

    private boolean available;
    private Double latitude;              // Double (not double) so it can be null
    private Double longitude;
    private LocalDateTime locationUpdatedAt;
}