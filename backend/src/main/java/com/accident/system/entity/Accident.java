package com.accident.system.entity;

import com.accident.system.enums.AccidentStatus;
import com.accident.system.enums.AccidentType;
import com.accident.system.enums.Severity;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "accidents")
public class Accident {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // id of the user who reported it (a row in the users table)
    private Long reporterId;

    @Enumerated(EnumType.STRING)
    private AccidentType type;

    @Enumerated(EnumType.STRING)
    private Severity severity;

    private boolean injured;

    @Column(length = 1000)
    private String description;

    private double latitude;
    private double longitude;

    private String photoUrl;

    @Enumerated(EnumType.STRING)
    private AccidentStatus status = AccidentStatus.REPORTED;

    // starts at 1 (the reporter), goes up when people press "I also see this"
    private int confirmationCount = 1;

    private LocalDateTime createdAt = LocalDateTime.now();
    private LocalDateTime resolvedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getReporterId() { return reporterId; }
    public void setReporterId(Long reporterId) { this.reporterId = reporterId; }

    public AccidentType getType() { return type; }
    public void setType(AccidentType type) { this.type = type; }

    public Severity getSeverity() { return severity; }
    public void setSeverity(Severity severity) { this.severity = severity; }

    public boolean isInjured() { return injured; }
    public void setInjured(boolean injured) { this.injured = injured; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public double getLatitude() { return latitude; }
    public void setLatitude(double latitude) { this.latitude = latitude; }

    public double getLongitude() { return longitude; }
    public void setLongitude(double longitude) { this.longitude = longitude; }

    public String getPhotoUrl() { return photoUrl; }
    public void setPhotoUrl(String photoUrl) { this.photoUrl = photoUrl; }

    public AccidentStatus getStatus() { return status; }
    public void setStatus(AccidentStatus status) { this.status = status; }

    public int getConfirmationCount() { return confirmationCount; }
    public void setConfirmationCount(int confirmationCount) { this.confirmationCount = confirmationCount; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getResolvedAt() { return resolvedAt; }
    public void setResolvedAt(LocalDateTime resolvedAt) { this.resolvedAt = resolvedAt; }
}
