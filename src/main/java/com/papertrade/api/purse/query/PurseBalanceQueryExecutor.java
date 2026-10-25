package com.papertrade.api.purse.query;

import com.papertrade.api.domain.User;
import com.papertrade.api.domain.UserProfile;
import com.papertrade.api.enums.Role;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Order;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

@Component
public class PurseBalanceQueryExecutor {

    private final EntityManager entityManager;
    private final PurseBalancePredicateBuilder predicateBuilder;

    public PurseBalanceQueryExecutor(EntityManager entityManager, PurseBalancePredicateBuilder predicateBuilder) {
        this.entityManager = entityManager;
        this.predicateBuilder = predicateBuilder;
    }

    public Page<PurseBalanceRow> find(PurseBalanceListQuery query) {
        CriteriaBuilder criteriaBuilder = entityManager.getCriteriaBuilder();

        CriteriaQuery<Object[]> dataQuery = criteriaBuilder.createQuery(Object[].class);
        Root<User> root = dataQuery.from(User.class);
        Join<User, UserProfile> profileJoin = root.join("profile", JoinType.LEFT);
        Expression<Long> userIdPath = root.get("userId");
        Expression<BigDecimal> currentBalance =
                PurseBalanceExpressions.currentBalance(dataQuery, criteriaBuilder, userIdPath);
        Expression<Instant> balanceAsOf =
                PurseBalanceExpressions.balanceAsOf(dataQuery, criteriaBuilder, userIdPath);

        List<Predicate> predicates = new ArrayList<>();
        predicates.add(criteriaBuilder.equal(root.get("role"), Role.USER));
        predicates.addAll(predicateBuilder.buildPredicates(root, profileJoin, dataQuery, criteriaBuilder, query.filters()));
        dataQuery.where(predicates.toArray(Predicate[]::new));
        dataQuery.multiselect(root, profileJoin, currentBalance, balanceAsOf);
        dataQuery.orderBy(buildOrders(criteriaBuilder, root, profileJoin, currentBalance, balanceAsOf, query.sorts()));

        TypedQuery<Object[]> typedQuery = entityManager.createQuery(dataQuery);
        typedQuery.setFirstResult(query.page() * query.size());
        typedQuery.setMaxResults(query.size());
        List<PurseBalanceRow> rows = typedQuery.getResultList().stream().map(this::toRow).toList();

        long total = count(criteriaBuilder, query);
        PageRequest pageable = PageRequest.of(query.page(), query.size());
        return new PageImpl<>(rows, pageable, total);
    }

    private long count(CriteriaBuilder criteriaBuilder, PurseBalanceListQuery query) {
        CriteriaQuery<Long> countQuery = criteriaBuilder.createQuery(Long.class);
        Root<User> root = countQuery.from(User.class);
        Join<User, UserProfile> profileJoin = root.join("profile", JoinType.LEFT);

        List<Predicate> predicates = new ArrayList<>();
        predicates.add(criteriaBuilder.equal(root.get("role"), Role.USER));
        predicates.addAll(predicateBuilder.buildPredicates(root, profileJoin, countQuery, criteriaBuilder, query.filters()));
        countQuery.select(criteriaBuilder.count(root));
        countQuery.where(predicates.toArray(Predicate[]::new));
        return entityManager.createQuery(countQuery).getSingleResult();
    }

    private List<Order> buildOrders(
            CriteriaBuilder criteriaBuilder,
            Root<User> root,
            Join<User, UserProfile> profileJoin,
            Expression<BigDecimal> currentBalance,
            Expression<Instant> balanceAsOf,
            List<PurseBalanceListSort> sorts) {
        if (sorts.isEmpty()) {
            return List.of(criteriaBuilder.asc(root.get("username")));
        }
        List<Order> orders = new ArrayList<>();
        for (PurseBalanceListSort sort : sorts) {
            Expression<?> expression = resolveSortExpression(root, profileJoin, currentBalance, balanceAsOf, sort.field());
            orders.add(sort.direction().isAscending() ? criteriaBuilder.asc(expression) : criteriaBuilder.desc(expression));
        }
        return orders;
    }

    private Expression<?> resolveSortExpression(
            Root<User> root,
            Join<User, UserProfile> profileJoin,
            Expression<BigDecimal> currentBalance,
            Expression<Instant> balanceAsOf,
            PurseBalanceListField field) {
        if (field.entityPart() == PurseBalanceEntityPart.USER) {
            return root.get(field.attributeName());
        }
        if (field.entityPart() == PurseBalanceEntityPart.PROFILE) {
            return profileJoin.get(field.attributeName());
        }
        if (field == PurseBalanceListField.CURRENT_BALANCE) {
            return currentBalance;
        }
        if (field == PurseBalanceListField.BALANCE_AS_OF) {
            return balanceAsOf;
        }
        throw new IllegalStateException("Unknown sort field: " + field);
    }

    private PurseBalanceRow toRow(Object[] row) {
        User user = (User) row[0];
        UserProfile profile = (UserProfile) row[1];
        BigDecimal balance = (BigDecimal) row[2];
        Instant asOf = (Instant) row[3];
        return new PurseBalanceRow(user, profile, balance, asOf);
    }

    public record PurseBalanceRow(User user, UserProfile profile, BigDecimal currentBalance, Instant balanceAsOf) {}
}
