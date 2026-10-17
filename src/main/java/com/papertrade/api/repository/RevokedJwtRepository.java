package com.papertrade.api.repository;

import com.papertrade.api.domain.RevokedJwt;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RevokedJwtRepository extends JpaRepository<RevokedJwt, String> {

}
