package com.accident.system.firstaid;

import com.accident.system.enums.AccidentType;
import com.accident.system.enums.Severity;

public interface FirstAidService {
    FirstAidGuide get(AccidentType type, Severity severity);
}