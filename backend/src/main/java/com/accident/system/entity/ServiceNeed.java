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

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getAccidentId() { return accidentId; }
    public void setAccidentId(Long accidentId) { this.accidentId = accidentId; }

    public ServiceType getServiceType() { return serviceType; }
    public void setServiceType(ServiceType serviceType) { this.serviceType = serviceType; }

    public NeedStatus getStatus() { return status; }
    public void setStatus(NeedStatus status) { this.status = status; }

    public Long getAcceptedByServiceId() { return acceptedByServiceId; }
    public void setAcceptedByServiceId(Long acceptedByServiceId) { this.acceptedByServiceId = acceptedByServiceId; }

    public LocalDateTime getAcceptedAt() { return acceptedAt; }
    public void setAcceptedAt(LocalDateTime acceptedAt) { this.acceptedAt = acceptedAt; }

    public LocalDateTime getArrivedAt() { return arrivedAt; }
    public void setArrivedAt(LocalDateTime arrivedAt) { this.arrivedAt = arrivedAt; }

    public LocalDateTime getDoneAt() { return doneAt; }
    public void setDoneAt(LocalDateTime doneAt) { this.doneAt = doneAt; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}