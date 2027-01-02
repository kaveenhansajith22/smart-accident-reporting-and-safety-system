package com.accident.system.firstaid;

import com.accident.system.enums.AccidentType;
import com.accident.system.enums.Severity;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

// Sources: UK Highway Code Annex 7 (first aid on the road),
// St John Ambulance (traffic collision advice)
@Service
public class FirstAidServiceImpl implements FirstAidService {

    private static final String DISCLAIMER = "Basic guidance only. It does not replace 1990 or trained medical help.";

    // severity is not used yet: every level gets the same safe basic steps
    @Override
    public FirstAidGuide get(AccidentType type, Severity severity) {
        List<String> steps = new ArrayList<>();

        steps.add("Check that it is safe for you. Watch for traffic and fire.");
        steps.add("Call 1990 and tell them the exact location.");
        steps.add("Do not move injured people unless there is immediate danger. Support the head and neck.");

        if (type == AccidentType.MOTORCYCLE) {
            steps.add(
                    "Do not remove the helmet unless it is essential, for example if they are not breathing normally.");
        }

        steps.add("Check if they respond and are breathing normally.");
        steps.add("If they are not breathing normally, start CPR: push hard and fast in the centre of the chest.");
        steps.add(
                "If there is heavy bleeding, press firmly on the wound. Do not remove or press on objects stuck in it.");

        if (type == AccidentType.FIRE) {
            steps.add(
                    "Cool burns with clean, cool water for at least 20 minutes. Do not remove anything stuck to the burn.");
        }

        steps.add("Keep them warm and calm. Do not give food or drink. Stay with them.");

        return new FirstAidGuide(steps, DISCLAIMER);
    }
}