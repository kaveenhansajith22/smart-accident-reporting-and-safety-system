package com.accident.system.dispatch;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import com.accident.system.entity.ServiceNeed;
import com.accident.system.enums.NeedStatus;
import com.accident.system.enums.ServiceType;

public interface ServiceNeedRepository extends JpaRepository<ServiceNeed, Long> {

    // One statement = check and write together. Returns how many rows changed:
    // 1 = you won the slot, 0 = someone else was first (or the type is not needed).
    // Parameters are bound by name (:x), so this is safe from SQL injection.
    @Transactional
    @Modifying(clearAutomatically = true)
    @Query("""
            UPDATE ServiceNeed n
               SET n.status = :accepted,
                   n.acceptedByServiceId = :serviceId,
                   n.acceptedAt = :now
             WHERE n.accidentId = :accidentId
               AND n.serviceType = :type
               AND n.status = :waiting
            """)
    int claim(@Param("accidentId") Long accidentId,
              @Param("type") ServiceType type,
              @Param("serviceId") Long serviceId,
              @Param("now") LocalDateTime now,
              @Param("accepted") NeedStatus accepted,
              @Param("waiting") NeedStatus waiting);

    // "Which need did THIS service accept for THIS accident?" Empty means it is not theirs.
    Optional<ServiceNeed> findByAccidentIdAndAcceptedByServiceId(Long accidentId, Long serviceId);

    // All needs of one accident, used to decide if the whole accident is resolved.
    List<ServiceNeed> findByAccidentId(Long accidentId);

        // Needs of one service type in one status, e.g. all WAITING ambulance needs.
    List<ServiceNeed> findByServiceTypeAndStatus(ServiceType serviceType, NeedStatus status);

    // Everything one service accepted, newest first.
    List<ServiceNeed> findByAcceptedByServiceIdOrderByAcceptedAtDesc(Long serviceId);
}
