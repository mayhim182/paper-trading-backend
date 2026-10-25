package com.papertrade.api.trade.query;

import com.papertrade.api.domain.Asset;
import com.papertrade.api.domain.Transaction;
import com.papertrade.api.domain.User;
import com.papertrade.api.enums.FilterOperator;
import com.papertrade.api.enums.TransactionType;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

@Component
public class TradeSpecificationBuilder {

    private static final List<TransactionType> ASSET_TRADE_TYPES = List.of(TransactionType.BUY, TransactionType.SELL);

    public Specification<Transaction> build(TradeListQuery query, Long scopedUserId) {
        return (root, criteriaQuery, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(root.get("transactionType").in(ASSET_TRADE_TYPES));
            if (scopedUserId != null) {
                predicates.add(criteriaBuilder.equal(root.get("userId"), scopedUserId));
            }
            for (TradeListFilter filter : query.filters()) {
                predicates.add(buildPredicate(root, criteriaQuery, criteriaBuilder, filter));
            }
            return criteriaBuilder.and(predicates.toArray(Predicate[]::new));
        };
    }

    private Predicate buildPredicate(
            Root<Transaction> root,
            CriteriaQuery<?> criteriaQuery,
            CriteriaBuilder criteriaBuilder,
            TradeListFilter filter) {
        if (filter.field() == TradeListField.USERNAME) {
            return buildUsernamePredicate(root, criteriaQuery, criteriaBuilder, filter);
        }
        if (filter.field() == TradeListField.ASSET_NAME) {
            return buildAssetNamePredicate(root, criteriaQuery, criteriaBuilder, filter);
        }
        Path<?> path = root.get(filter.field().attributeName());
        FilterOperator operator = filter.operator();
        return switch (filter.field().valueType()) {
            case LONG -> buildLongPredicate(criteriaBuilder, path, operator, filter);
            case BIG_DECIMAL -> buildBigDecimalPredicate(
                    criteriaBuilder, path, operator, TradeFilterValueCoercer.asBigDecimal(filter));
            case INSTANT -> buildInstantPredicate(
                    criteriaBuilder, path, operator, TradeFilterValueCoercer.asInstant(filter));
            case TRANSACTION_TYPE -> buildTransactionTypePredicate(criteriaBuilder, path, operator, filter);
            case STRING -> buildStringPredicate(
                    criteriaBuilder, path, operator, TradeFilterValueCoercer.asString(filter));
        };
    }

    private Predicate buildUsernamePredicate(
            Root<Transaction> root,
            CriteriaQuery<?> criteriaQuery,
            CriteriaBuilder criteriaBuilder,
            TradeListFilter filter) {
        Subquery<Long> matchingUsers = criteriaQuery.subquery(Long.class);
        Root<User> userRoot = matchingUsers.from(User.class);
        Predicate userMatch = buildStringPredicate(
                criteriaBuilder,
                userRoot.get("username"),
                filter.operator(),
                TradeFilterValueCoercer.asString(filter));
        matchingUsers.select(userRoot.get("userId")).where(userMatch);
        return root.get("userId").in(matchingUsers);
    }

    private Predicate buildAssetNamePredicate(
            Root<Transaction> root,
            CriteriaQuery<?> criteriaQuery,
            CriteriaBuilder criteriaBuilder,
            TradeListFilter filter) {
        Subquery<Long> matchingAssets = criteriaQuery.subquery(Long.class);
        Root<Asset> assetRoot = matchingAssets.from(Asset.class);
        Predicate assetMatch = buildStringPredicate(
                criteriaBuilder,
                assetRoot.get("assetName"),
                filter.operator(),
                TradeFilterValueCoercer.asString(filter));
        matchingAssets.select(assetRoot.get("assetId")).where(assetMatch);
        return root.get("assetId").in(matchingAssets);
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
            CriteriaBuilder criteriaBuilder, Path<?> path, FilterOperator operator, TradeListFilter filter) {
        Expression<Long> expression = path.as(Long.class);
        return switch (operator) {
            case EQ -> criteriaBuilder.equal(expression, TradeFilterValueCoercer.asLong(filter));
            case NE -> criteriaBuilder.notEqual(expression, TradeFilterValueCoercer.asLong(filter));
            case IN -> expression.in(TradeFilterValueCoercer.asLongList(filter));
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

    private Predicate buildInstantPredicate(
            CriteriaBuilder criteriaBuilder, Path<?> path, FilterOperator operator, Instant value) {
        Expression<Instant> expression = path.as(Instant.class);
        return switch (operator) {
            case EQ -> criteriaBuilder.equal(expression, value);
            case GT -> criteriaBuilder.greaterThan(expression, value);
            case GTE -> criteriaBuilder.greaterThanOrEqualTo(expression, value);
            case LT -> criteriaBuilder.lessThan(expression, value);
            case LTE -> criteriaBuilder.lessThanOrEqualTo(expression, value);
            default -> throw unsupported(operator);
        };
    }

    @SuppressWarnings("unchecked")
    private Predicate buildTransactionTypePredicate(
            CriteriaBuilder criteriaBuilder, Path<?> path, FilterOperator operator, TradeListFilter filter) {
        Expression<TransactionType> expression = (Expression<TransactionType>) path;
        return switch (operator) {
            case EQ -> criteriaBuilder.equal(expression, TradeFilterValueCoercer.asTransactionType(filter));
            case NE -> criteriaBuilder.notEqual(expression, TradeFilterValueCoercer.asTransactionType(filter));
            case IN -> expression.in(TradeFilterValueCoercer.asTransactionTypeList(filter));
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
