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
    public Long getId() {
        return id;
    }
    public Long getUserId() {
        return userId;
    }
    public String getQualification() {
        return qualification;
    }
    public String getCertificateNo() {
        return certificateNo;
    }
    public VolunteerStatus getStatus() {
        return status;
    }
    public boolean isAvailable() {
        return available;
    }
    public Double getLatitude() {
        return latitude;
    }
    public Double getLongitude() {
        return longitude;
    }
    public LocalDateTime getLocationUpdatedAt() {
        return locationUpdatedAt;
    }
    public void setId(Long id) {
        this.id = id;
    }
    public void setUserId(Long userId) {
        this.userId = userId;
    }
    public void setQualification(String qualification) {
        this.qualification = qualification;
    }
    public void setCertificateNo(String certificateNo) {
        this.certificateNo = certificateNo;
    }
    public void setStatus(VolunteerStatus status) {
        this.status = status;
    }
    public void setAvailable(boolean available) {
        this.available = available;
    }
    public void setLatitude(Double latitude) {
        this.latitude = latitude;
    }
    public void setLongitude(Double longitude) {
        this.longitude = longitude;
    }
    public void setLocationUpdatedAt(LocalDateTime locationUpdatedAt) {
        this.locationUpdatedAt = locationUpdatedAt;
    }
}