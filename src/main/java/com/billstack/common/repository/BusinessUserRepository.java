package com.billstack.common.repository;

import com.billstack.common.entity.BusinessUser;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface BusinessUserRepository
        extends JpaRepository<BusinessUser, Long> {

    // Login + JWT filter
    Optional<BusinessUser> findByEmail(String email);

    // Registration duplicate check
    boolean existsByEmail(String email);

    // Email verification
    Optional<BusinessUser> findByEmailVerifyToken(String token);

    // Password reset
    Optional<BusinessUser> findByResetToken(String token);
}