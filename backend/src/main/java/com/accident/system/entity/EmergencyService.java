package com.accident.system.entity;

import com.accident.system.enums.ServiceType;
import jakarta.persistence.*;

@Entity
@Table(name = "emergency_services")
public class EmergencyService {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long userId;      // the SERVICE user who logs in for this unit
    private String name;

    @Enumerated(EnumType.STRING)
    private ServiceType type;

    private String phone;
    private double latitude;
    private double longitude;
    private boolean available = true;
}