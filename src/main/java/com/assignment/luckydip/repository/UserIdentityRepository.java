package com.assignment.luckydip.repository;

import com.assignment.luckydip.entity.UserIdentity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserIdentityRepository extends JpaRepository<UserIdentity, Long> {

    Optional<UserIdentity> findByAadhaarHash(String aadhaarHash);
}
