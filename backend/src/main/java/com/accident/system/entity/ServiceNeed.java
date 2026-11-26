package com.accident.system.entity;

import com.accident.system.enums.*;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "service_needs")
public class ServiceNeed {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long accidentId;

    @Enumerated(EnumType.STRING)
    private ServiceType serviceType;

    @Enumerated(EnumType.STRING)
    private NeedStatus status = NeedStatus.WAITING;

    private Long acceptedByServiceId;   // null until someone accepts
    private LocalDateTime acceptedAt;
    private LocalDateTime arrivedAt;
    private LocalDateTime doneAt;
    private LocalDateTime createdAt;
}