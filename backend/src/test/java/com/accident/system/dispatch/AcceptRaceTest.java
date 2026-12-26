package com.accident.system.dispatch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.accident.system.entity.Accident;
import com.accident.system.entity.EmergencyService;
import com.accident.system.entity.ServiceNeed;
import com.accident.system.enums.AccidentType;
import com.accident.system.enums.NeedStatus;
import com.accident.system.enums.ServiceType;
import com.accident.system.enums.Severity;
import com.accident.system.report.AccidentRepository;
import com.accident.system.repository.EmergencyServiceRepository;

// Real database, real threads. No @Transactional on the test itself,
// because the two threads must see data that is already committed.
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:racetest;DB_CLOSE_DELAY=-1")
class AcceptRaceTest {

    private static final int ROUNDS = 20;

    @Autowired
    private AcceptService acceptService;
    @Autowired
    private ServiceNeedRepository needRepository;
    @Autowired
    private AccidentRepository accidentRepository;
    @Autowired
    private EmergencyServiceRepository serviceRepository;

    private EmergencyService newAmbulance(String name) {
        EmergencyService s = new EmergencyService();
        s.setName(name);
        s.setType(ServiceType.AMBULANCE);
        s.setLatitude(7.21);
        s.setLongitude(79.84);
        return serviceRepository.save(s);
    }

    private Long newCaseWithWaitingAmbulanceNeed() {
        Accident accident = new Accident();
        accident.setType(AccidentType.COLLISION);
        accident.setSeverity(Severity.SERIOUS);
        accident.setInjured(true);
        accident.setLatitude(7.21);
        accident.setLongitude(79.84);
        accident = accidentRepository.save(accident);

        ServiceNeed need = new ServiceNeed();
        need.setAccidentId(accident.getId());
        need.setServiceType(ServiceType.AMBULANCE);
        need.setStatus(NeedStatus.WAITING);
        needRepository.save(need);
        return accident.getId();
    }

    @Test
    void exactlyOneOfTwoSimultaneousAcceptsWins() throws Exception {
        Long serviceA = newAmbulance("Race ambulance A").getId();
        Long serviceB = newAmbulance("Race ambulance B").getId();

        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            for (int round = 0; round < ROUNDS; round++) {
                Long accidentId = newCaseWithWaitingAmbulanceNeed();

                CountDownLatch ready = new CountDownLatch(2);
                CountDownLatch go = new CountDownLatch(1);

                // Each thread says "ready", then waits for the starting signal.
                List<Future<Boolean>> results = new ArrayList<>();
                for (Long serviceId : List.of(serviceA, serviceB)) {
                    results.add(pool.submit(() -> {
                        ready.countDown();
                        go.await();
                        return acceptService.accept(accidentId, serviceId);
                    }));
                }

                ready.await();
                go.countDown();   // both press Accept now

                int wins = 0;
                for (Future<Boolean> result : results) {
                    if (result.get(10, TimeUnit.SECONDS)) {
                        wins++;
                    }
                }
                assertEquals(1, wins, "Round " + round + ": exactly one service must win");

                // The database must agree with the winner.
                List<ServiceNeed> needs = needRepository.findByAccidentId(accidentId);
                assertEquals(1, needs.size());
                ServiceNeed need = needs.get(0);
                assertEquals(NeedStatus.ACCEPTED, need.getStatus());
                assertTrue(need.getAcceptedByServiceId().equals(serviceA)
                        || need.getAcceptedByServiceId().equals(serviceB));
            }
        } finally {
            pool.shutdownNow();
        }
    }
}