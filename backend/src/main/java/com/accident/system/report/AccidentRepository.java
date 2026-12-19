package com.accident.system.report;

import com.accident.system.entity.Accident;
import com.accident.system.enums.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;

import java.util.List;
import java.util.Optional;

public interface AccidentRepository
        extends JpaRepository<Accident, Long> {

    // Serialize confirmations for the same accident until the transaction commits.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Accident a where a.id = ?1")
    Optional<Accident> findForConfirmation(Long id);

    interface MapRow {

        Accident getAccident();

        ServiceType getServiceType();

        NeedStatus getNeedStatus();

        long getResponders();
    }

    @Query("""
            select a as accident,
                   n.serviceType as serviceType,
                   n.status as needStatus,
                   count(distinct v.volunteerId) as responders
            from Accident a
            left join ServiceNeed n on n.accidentId = a.id
            left join AccidentVolunteer v on v.accidentId = a.id
                and v.status in (ACCEPTED, ARRIVED)
            where a.status in (REPORTED, IN_PROGRESS)
            group by a, n.serviceType, n.status
            order by a.id desc, n.serviceType
            """)
    List<MapRow> findActiveMapRows();

    List<MyReport> findByReporterIdOrderByCreatedAtDescIdDesc(
            Long reporterId);
}