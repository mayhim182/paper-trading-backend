package com.papertrade.api.user.query;

import com.papertrade.api.domain.User;
import com.papertrade.api.enums.FilterOperator;
import com.papertrade.api.domain.UserProfile;
import com.papertrade.api.enums.BrokerageType;
import com.papertrade.api.enums.UserStatus;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

@Component
public class UserSpecificationBuilder {

    public Specification<User> build(UserListQuery query) {
        return (root, criteriaQuery, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();
            Join<User, UserProfile> profileJoin = null;
            for (UserListFilter filter : query.filters()) {
                if (filter.field().entityPart() == UserEntityPart.PROFILE && profileJoin == null) {
                    profileJoin = root.join("profile", JoinType.LEFT);
                }
                predicates.add(buildPredicate(root, profileJoin, criteriaBuilder, filter));
            }
            return criteriaBuilder.and(predicates.toArray(Predicate[]::new));
        };
    }

    private Predicate buildPredicate(
            Root<User> root,
            Join<User, UserProfile> profileJoin,
            CriteriaBuilder criteriaBuilder,
            UserListFilter filter) {
        Path<?> path = resolvePath(root, profileJoin, filter.field());
        FilterOperator operator = filter.operator();
        return switch (filter.field().valueType()) {
            case STRING -> buildStringPredicate(criteriaBuilder, path, operator, UserFilterValueCoercer.asString(filter));
            case LOCAL_DATE -> buildLocalDatePredicate(criteriaBuilder, path, operator, UserFilterValueCoercer.asLocalDate(filter));
            case INSTANT -> buildInstantPredicate(criteriaBuilder, path, operator, UserFilterValueCoercer.asInstant(filter));
            case USER_STATUS -> buildStatusPredicate(criteriaBuilder, path, operator, filter);
            case BROKERAGE_TYPE -> buildBrokerageTypePredicate(criteriaBuilder, path, operator, filter);
            case BIG_DECIMAL -> buildBigDecimalPredicate(criteriaBuilder, path, operator, UserFilterValueCoercer.asBigDecimal(filter));
        };
    }

    @SuppressWarnings("unchecked")
    private Predicate buildBrokerageTypePredicate(
            CriteriaBuilder criteriaBuilder, Path<?> path, FilterOperator operator, UserListFilter filter) {
        Expression<BrokerageType> expression = (Expression<BrokerageType>) path;
        return switch (operator) {
            case EQ -> criteriaBuilder.equal(expression, UserFilterValueCoercer.asBrokerageType(filter));
            case NE -> criteriaBuilder.notEqual(expression, UserFilterValueCoercer.asBrokerageType(filter));
            case IN -> expression.in(UserFilterValueCoercer.asBrokerageTypeList(filter));
            default -> throw unsupported(operator);
        };
    }

    private Predicate buildBigDecimalPredicate(
            CriteriaBuilder criteriaBuilder, Path<?> path, FilterOperator operator, BigDecimal value) {
        Expression<BigDecimal> expression = path.as(BigDecimal.class);
        return switch (operator) {
            case EQ -> criteriaBuilder.equal(expression, value);
            case GT -> criteriaBuilder.greaterThan(expression, value);
            case GTE -> criteriaBuilder.greaterThanOrEqualTo(expression, value);
            case LT -> criteriaBuilder.lessThan(expression, value);
            case LTE -> criteriaBuilder.lessThanOrEqualTo(expression, value);
            default -> throw unsupported(operator);
        };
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

    private Predicate buildLocalDatePredicate(
            CriteriaBuilder criteriaBuilder, Path<?> path, FilterOperator operator, LocalDate value) {
        Expression<LocalDate> expression = path.as(LocalDate.class);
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
            CriteriaBuilder criteriaBuilder, Path<?> path, FilterOperator operator, Instant value) {
        Expression<Instant> expression = path.as(Instant.class);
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
            CriteriaBuilder criteriaBuilder, Path<?> path, FilterOperator operator, UserListFilter filter) {
        Expression<UserStatus> expression = (Expression<UserStatus>) path;
        return switch (operator) {
            case EQ -> criteriaBuilder.equal(expression, UserFilterValueCoercer.asUserStatus(filter));
            case NE -> criteriaBuilder.notEqual(expression, UserFilterValueCoercer.asUserStatus(filter));
            case IN -> expression.in(UserFilterValueCoercer.asUserStatusList(filter));
            default -> throw unsupported(operator);
        };
    }

    private Path<?> resolvePath(Root<User> root, Join<User, UserProfile> profileJoin, UserListField field) {
        if (field.entityPart() == UserEntityPart.USER) {
            return root.get(field.attributeName());
        }
        return profileJoin.get(field.attributeName());
    }

    private static String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    private static IllegalStateException unsupported(FilterOperator operator) {
        return new IllegalStateException("Unsupported operator: " + operator);
    }
}
