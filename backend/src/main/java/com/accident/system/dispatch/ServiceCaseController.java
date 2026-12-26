package com.accident.system.dispatch;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.accident.system.security.CurrentUser;

@RestController
public class ServiceCaseController {

    private final ServiceCaseService caseService;
    private final CurrentUser currentUser;

    public ServiceCaseController(ServiceCaseService caseService, CurrentUser currentUser) {
        this.caseService = caseService;
        this.currentUser = currentUser;
    }

    // A's SecurityConfig limits /api/services/** to role SERVICE.
    @GetMapping("/api/services/me/pending")
    public List<ServiceCaseView> pending() {
        return caseService.pending(currentUser.serviceId());
    }

    @GetMapping("/api/services/me/history")
    public List<ServiceCaseView> history() {
        return caseService.history(currentUser.serviceId());
    }
}