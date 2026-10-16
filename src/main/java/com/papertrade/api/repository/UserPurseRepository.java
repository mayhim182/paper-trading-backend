package com.papertrade.api.repository;

import com.papertrade.api.domain.UserPurse;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserPurseRepository extends JpaRepository<UserPurse, Long> {
}
