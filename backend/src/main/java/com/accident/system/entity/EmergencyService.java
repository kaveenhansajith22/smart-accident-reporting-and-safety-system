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
    public void setId(Long id) {
        this.id = id;
    }
    public void setUserId(Long userId) {
        this.userId = userId;
    }
    public void setName(String name) {
        this.name = name;
    }
    public void setType(ServiceType type) {
        this.type = type;
    }
    public void setPhone(String phone) {
        this.phone = phone;
    }
    public void setLatitude(double latitude) {
        this.latitude = latitude;
    }
    public void setLongitude(double longitude) {
        this.longitude = longitude;
    }
    public void setAvailable(boolean available) {
        this.available = available;
    }
    public Long getId() {
        return id;
    }
    public Long getUserId() {
        return userId;
    }
    public String getName() {
        return name;
    }
    public ServiceType getType() {
        return type;
    }
    public String getPhone() {
        return phone;
    }
    public double getLatitude() {
        return latitude;
    }
    public double getLongitude() {
        return longitude;
    }
    public boolean isAvailable() {
        return available;
    }
}