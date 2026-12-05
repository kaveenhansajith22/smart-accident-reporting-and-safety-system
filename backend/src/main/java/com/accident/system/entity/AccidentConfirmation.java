package com.accident.system.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "accident_confirmations",
       uniqueConstraints = @UniqueConstraint(columnNames = {"accidentId", "userId"}))
public class AccidentConfirmation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long accidentId;
    private Long userId;
    private LocalDateTime createdAt;
}