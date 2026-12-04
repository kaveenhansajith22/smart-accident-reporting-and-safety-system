package com.accident.system.entity;

import com.accident.system.enums.*;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "accidents")
public class Accident {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long reporterId;

    @Enumerated(EnumType.STRING)
    private AccidentType type;

    @Enumerated(EnumType.STRING)
    private Severity severity;

    private boolean injured;
    private String description;
    private double latitude;
    private double longitude;
    private String photoUrl;

    @Enumerated(EnumType.STRING)
    private AccidentStatus status = AccidentStatus.REPORTED;

    private int confirmationCount = 1;   // the reporter counts as the first
    private LocalDateTime createdAt;
    private LocalDateTime resolvedAt;
}