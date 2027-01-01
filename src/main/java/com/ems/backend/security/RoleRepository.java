package com.ems.backend.security;

import org.springframework.data.repository.Repository;

interface RoleRepository extends Repository<Role, String> {
    boolean existsByNameAndPermissionsName(String name, String permission);
}
