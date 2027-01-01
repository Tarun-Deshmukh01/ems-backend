package com.ems.backend.security;

import com.ems.backend.auth.AuthenticatedUser;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

@Component
public class RoleAccess {
    private final RoleRepository roles;

    RoleAccess(RoleRepository roles) {
        this.roles = roles;
    }

    public boolean allows(Authentication auth, String permission) {
        return auth.getPrincipal() instanceof AuthenticatedUser account
                && roles.existsByNameAndPermissionsName(account.role().name(), permission);
    }
}
