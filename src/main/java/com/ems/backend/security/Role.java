package com.ems.backend.security;

import java.util.Set;
import jakarta.persistence.*;

@Entity
@Table(name = "ems_roles")
class Role {
    @Id String name;

    @ManyToMany
    @JoinTable(name = "role_permissions", joinColumns = @JoinColumn(name = "role_name"),
            inverseJoinColumns = @JoinColumn(name = "permission_name"))
    Set<Permission> permissions;

    protected Role() {}
}
