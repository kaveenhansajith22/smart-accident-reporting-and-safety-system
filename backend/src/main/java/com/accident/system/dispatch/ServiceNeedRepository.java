package com.accident.system.dispatch;

import org.springframework.data.jpa.repository.JpaRepository;

import com.accident.system.entity.ServiceNeed;

// Spring builds the implementation for us: save(), findById(), findAll() come for free.
// The atomic "accept" update will be added here later.
public interface ServiceNeedRepository extends JpaRepository<ServiceNeed, Long> {
}
