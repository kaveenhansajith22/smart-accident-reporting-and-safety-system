package com.accident.system.report;

import com.accident.system.entity.Accident;
import com.accident.system.enums.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface AccidentRepository
        extends JpaRepository<Accident, Long> {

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