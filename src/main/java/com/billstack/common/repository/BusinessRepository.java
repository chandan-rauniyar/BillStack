package com.billstack.common.repository;

import com.billstack.common.entity.Business;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface BusinessRepository extends JpaRepository<Business, Long> {

    // Used during registration to check duplicate email
    boolean existsByBusinessEmail(String email);

    // Used to find business by email
    Optional<Business> findByBusinessEmail(String email);}
