package com.papertrade.api.repository;

import com.papertrade.api.domain.UserPurse;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserPurseRepository extends JpaRepository<UserPurse, Long> {

    Optional<UserPurse> findFirstByUserIdOrderByPurseEntryIdDesc(Long userId);

    List<UserPurse> findByUserIdOrderByPurseEntryIdAsc(Long userId);

    List<UserPurse> findByUserIdAndUpdatedAtBetweenOrderByPurseEntryIdAsc(
            Long userId, java.time.Instant from, java.time.Instant to);
}
