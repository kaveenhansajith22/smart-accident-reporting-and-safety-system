package com.accident.system.volunteer;

import java.util.Map;

import com.accident.system.security.CurrentUser;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/accidents/{id}/volunteer")
public class VolunteerResponseController {

    private final VolunteerResponseService responseService;
    private final CurrentUser currentUser;

    public VolunteerResponseController(VolunteerResponseService responseService, CurrentUser currentUser) {
        this.responseService = responseService;
        this.currentUser = currentUser;
    }

    @PostMapping("/accept")
    public Map<String, Object> accept(@PathVariable Long id) {
        return responseService.accept(currentUser.userId(), id);
    }

    @PatchMapping("/arrived")
    public Map<String, String> arrived(@PathVariable Long id) {
        responseService.arrived(currentUser.userId(), id);
        return Map.of("message", "Marked as arrived");
    }
}