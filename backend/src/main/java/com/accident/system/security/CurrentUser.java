package com.accident.system.security;

import com.accident.system.enums.Role;

public interface CurrentUser {
    Long userId();
    Role role();
    Long serviceId();      // null unless role is SERVICE
}