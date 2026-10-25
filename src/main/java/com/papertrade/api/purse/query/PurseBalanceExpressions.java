package com.papertrade.api.purse.query;

import com.papertrade.api.domain.UserPurse;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import java.math.BigDecimal;
import java.time.Instant;

final class PurseBalanceExpressions {

    private PurseBalanceExpressions() {}

    static Subquery<Long> latestEntryIdSubquery(
            CriteriaQuery<?> criteriaQuery, CriteriaBuilder criteriaBuilder, Expression<Long> userIdPath) {
        Subquery<Long> subquery = criteriaQuery.subquery(Long.class);
        Root<UserPurse> purse = subquery.from(UserPurse.class);
        subquery.select(criteriaBuilder.max(purse.get("purseEntryId")));
        subquery.where(criteriaBuilder.equal(purse.get("userId"), userIdPath));
        return subquery;
    }

    static Expression<BigDecimal> currentBalance(
            CriteriaQuery<?> criteriaQuery, CriteriaBuilder criteriaBuilder, Expression<Long> userIdPath) {
        Subquery<BigDecimal> subquery = criteriaQuery.subquery(BigDecimal.class);
        Root<UserPurse> purse = subquery.from(UserPurse.class);
        subquery.select(purse.get("balance"));
        subquery.where(
                criteriaBuilder.equal(purse.get("userId"), userIdPath),
                criteriaBuilder.equal(
                        purse.get("purseEntryId"), latestEntryIdSubquery(criteriaQuery, criteriaBuilder, userIdPath)));
        return criteriaBuilder.coalesce(subquery, criteriaBuilder.literal(BigDecimal.ZERO));
    }

    static Expression<Instant> balanceAsOf(
            CriteriaQuery<?> criteriaQuery, CriteriaBuilder criteriaBuilder, Expression<Long> userIdPath) {
        Subquery<Instant> subquery = criteriaQuery.subquery(Instant.class);
        Root<UserPurse> purse = subquery.from(UserPurse.class);
        subquery.select(purse.get("updatedAt"));
        subquery.where(
                criteriaBuilder.equal(purse.get("userId"), userIdPath),
                criteriaBuilder.equal(
                        purse.get("purseEntryId"), latestEntryIdSubquery(criteriaQuery, criteriaBuilder, userIdPath)));
        return subquery;
    }
}
