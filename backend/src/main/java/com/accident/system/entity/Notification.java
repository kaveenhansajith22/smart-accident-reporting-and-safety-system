package com.accident.system.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "notifications")
public class Notification {

    public enum Channel { WEBSOCKET, SMS }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long serviceId;
    private Long accidentId;

    @Enumerated(EnumType.STRING)
    private Channel channel;

    @Column(name = "is_read")   // "read" is a reserved word in MySQL
    private boolean read;

    private LocalDateTime createdAt;
}