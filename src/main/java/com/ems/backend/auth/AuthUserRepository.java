package com.ems.backend.auth;

import java.util.List;
import java.util.Optional;

import com.ems.backend.user.UserRole;
import com.ems.backend.user.UserStatus;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

public interface AuthUserRepository extends JpaRepository<AuthUser, Long> {

    Optional<AuthUser> findByEmail(String email);

    boolean existsByEmail(String email);

    Optional<AuthUser> findByEmployeeId(Long employeeId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select user from AuthUser user where user.role = :role and user.status = :status")
    List<AuthUser> lockByRoleAndStatus(
            @Param("role") UserRole role,
            @Param("status") UserStatus status);
}
