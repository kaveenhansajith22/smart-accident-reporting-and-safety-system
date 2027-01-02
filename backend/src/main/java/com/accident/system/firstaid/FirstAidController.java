package com.accident.system.firstaid;

import com.accident.system.enums.AccidentType;
import com.accident.system.enums.Severity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class FirstAidController {

    private final FirstAidService firstAidService;

    public FirstAidController(FirstAidService firstAidService) {
        this.firstAidService = firstAidService;
    }

    @GetMapping("/api/firstaid")
    public FirstAidGuide getGuide(@RequestParam AccidentType type,
            @RequestParam Severity severity) {
        return firstAidService.get(type, severity);
    }
}
