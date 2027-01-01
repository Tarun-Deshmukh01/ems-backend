package com.ems.backend.security;

import jakarta.persistence.*;

@Entity
@Table(name = "ems_permissions")
class Permission {
    @Id String name;
    protected Permission() {}
}
