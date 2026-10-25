package com.papertrade.api.purse.query;

import com.papertrade.api.domain.User;
import com.papertrade.api.domain.UserProfile;
import com.papertrade.api.enums.FilterOperator;
import com.papertrade.api.enums.UserStatus;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class PurseBalancePredicateBuilder {

    public List<Predicate> buildPredicates(
            Root<User> root,
            Join<User, UserProfile> profileJoin,
            CriteriaQuery<?> criteriaQuery,
            CriteriaBuilder criteriaBuilder,
            List<PurseBalanceListFilter> filters) {
        Expression<Long> userIdPath = root.get("userId");
        Expression<BigDecimal> currentBalance =
                PurseBalanceExpressions.currentBalance(criteriaQuery, criteriaBuilder, userIdPath);
        Expression<Instant> balanceAsOf = PurseBalanceExpressions.balanceAsOf(criteriaQuery, criteriaBuilder, userIdPath);

        List<Predicate> predicates = new ArrayList<>();
        for (PurseBalanceListFilter filter : filters) {
            predicates.add(buildPredicate(
                    root, profileJoin, criteriaBuilder, currentBalance, balanceAsOf, filter));
        }
        return predicates;
    }

    private Predicate buildPredicate(
            Root<User> root,
            Join<User, UserProfile> profileJoin,
            CriteriaBuilder criteriaBuilder,
            Expression<BigDecimal> currentBalance,
            Expression<Instant> balanceAsOf,
            PurseBalanceListFilter filter) {
        if (filter.field().entityPart() == PurseBalanceEntityPart.COMPUTED) {
            return buildComputedPredicate(criteriaBuilder, currentBalance, balanceAsOf, filter);
        }
        Path<?> path = resolvePath(root, profileJoin, filter.field());
        FilterOperator operator = filter.operator();
        return switch (filter.field().valueType()) {
            case STRING -> buildStringPredicate(
                    criteriaBuilder, path, operator, PurseBalanceFilterValueCoercer.asString(filter));
            case LONG -> buildLongPredicate(criteriaBuilder, path, operator, PurseBalanceFilterValueCoercer.asLong(filter));
            case USER_STATUS -> buildStatusPredicate(criteriaBuilder, path, operator, filter);
            default -> throw new IllegalStateException("Unexpected value type: " + filter.field().valueType());
        };
    }

    private Predicate buildComputedPredicate(
            CriteriaBuilder criteriaBuilder,
            Expression<BigDecimal> currentBalance,
            Expression<Instant> balanceAsOf,
            PurseBalanceListFilter filter) {
        if (filter.field() == PurseBalanceListField.CURRENT_BALANCE) {
            return buildBigDecimalPredicate(
                    criteriaBuilder,
                    currentBalance,
                    filter.operator(),
                    PurseBalanceFilterValueCoercer.asBigDecimal(filter));
        }
        if (filter.field() == PurseBalanceListField.BALANCE_AS_OF) {
            return buildInstantPredicate(
                    criteriaBuilder, balanceAsOf, filter.operator(), PurseBalanceFilterValueCoercer.asInstant(filter));
        }
        throw new IllegalStateException("Unknown computed field: " + filter.field());
    }

    private Path<?> resolvePath(Root<User> root, Join<User, UserProfile> profileJoin, PurseBalanceListField field) {
        if (field.entityPart() == PurseBalanceEntityPart.USER) {
            return root.get(field.attributeName());
        }
        return profileJoin.get(field.attributeName());
    }

    private Predicate buildStringPredicate(
            CriteriaBuilder criteriaBuilder, Path<?> path, FilterOperator operator, String value) {
        Expression<String> expression = path.as(String.class);
        Expression<String> lowerExpression = criteriaBuilder.lower(expression);
        String lowerValue = value.toLowerCase();
        return switch (operator) {
            case EQ -> criteriaBuilder.equal(lowerExpression, lowerValue);
            case NE -> criteriaBuilder.notEqual(lowerExpression, lowerValue);
            case CONTAINS -> criteriaBuilder.like(lowerExpression, "%" + escapeLike(lowerValue) + "%", '\\');
            case STARTS_WITH -> criteriaBuilder.like(lowerExpression, escapeLike(lowerValue) + "%", '\\');
            default -> throw unsupported(operator);
        };
    }

    private Predicate buildLongPredicate(
            CriteriaBuilder criteriaBuilder, Path<?> path, FilterOperator operator, Long value) {
        Expression<Long> expression = path.as(Long.class);
        return switch (operator) {
            case EQ -> criteriaBuilder.equal(expression, value);
            case GT -> criteriaBuilder.greaterThan(expression, value);
            case GTE -> criteriaBuilder.greaterThanOrEqualTo(expression, value);
            case LT -> criteriaBuilder.lessThan(expression, value);
            case LTE -> criteriaBuilder.lessThanOrEqualTo(expression, value);
            default -> throw unsupported(operator);
        };
    }

    private Predicate buildBigDecimalPredicate(
            CriteriaBuilder criteriaBuilder,
            Expression<BigDecimal> expression,
            FilterOperator operator,
            BigDecimal value) {
        return switch (operator) {
            case EQ -> criteriaBuilder.equal(expression, value);
            case GT -> criteriaBuilder.greaterThan(expression, value);
            case GTE -> criteriaBuilder.greaterThanOrEqualTo(expression, value);
            case LT -> criteriaBuilder.lessThan(expression, value);
            case LTE -> criteriaBuilder.lessThanOrEqualTo(expression, value);
            default -> throw unsupported(operator);
        };
    }

    private Predicate buildInstantPredicate(
            CriteriaBuilder criteriaBuilder, Expression<Instant> expression, FilterOperator operator, Instant value) {
        return switch (operator) {
            case GT -> criteriaBuilder.greaterThan(expression, value);
            case GTE -> criteriaBuilder.greaterThanOrEqualTo(expression, value);
            case LT -> criteriaBuilder.lessThan(expression, value);
            case LTE -> criteriaBuilder.lessThanOrEqualTo(expression, value);
            default -> throw unsupported(operator);
        };
    }

    @SuppressWarnings("unchecked")
    private Predicate buildStatusPredicate(
            CriteriaBuilder criteriaBuilder, Path<?> path, FilterOperator operator, PurseBalanceListFilter filter) {
        Expression<UserStatus> expression = (Expression<UserStatus>) path;
        return switch (operator) {
            case EQ -> criteriaBuilder.equal(expression, PurseBalanceFilterValueCoercer.asUserStatus(filter));
            case NE -> criteriaBuilder.notEqual(expression, PurseBalanceFilterValueCoercer.asUserStatus(filter));
            case IN -> expression.in(PurseBalanceFilterValueCoercer.asUserStatusList(filter));
            default -> throw unsupported(operator);
        };
    }

    private static String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    private static IllegalStateException unsupported(FilterOperator operator) {
        return new IllegalStateException("Unsupported operator: " + operator);
    }
}
