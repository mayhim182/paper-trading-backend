package com.papertrade.api.asset.query;

import com.papertrade.api.domain.Asset;
import com.papertrade.api.enums.AssetStatus;
import com.papertrade.api.enums.AssetType;
import com.papertrade.api.enums.FilterOperator;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

@Component
public class AssetSpecificationBuilder {

    public Specification<Asset> build(AssetListQuery query) {
        return (root, criteriaQuery, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();
            for (AssetListFilter filter : query.filters()) {
                predicates.add(buildPredicate(root, criteriaBuilder, filter));
            }
            return criteriaBuilder.and(predicates.toArray(Predicate[]::new));
        };
    }

    private Predicate buildPredicate(Root<Asset> root, CriteriaBuilder criteriaBuilder, AssetListFilter filter) {
        Path<?> path = root.get(filter.field().attributeName());
        FilterOperator operator = filter.operator();
        
        return switch (filter.field().valueType()) {
            case STRING -> buildStringPredicate(criteriaBuilder, path, operator, AssetFilterValueCoercer.asString(filter));
            case BIG_DECIMAL -> buildBigDecimalPredicate(criteriaBuilder, path, operator, AssetFilterValueCoercer.asBigDecimal(filter));
            case ASSET_TYPE -> buildAssetTypePredicate(criteriaBuilder, path, operator, filter);
            case ASSET_STATUS -> buildAssetStatusPredicate(criteriaBuilder, path, operator, filter);
        };
    }

    private Predicate buildStringPredicate(CriteriaBuilder criteriaBuilder, Path<?> path, FilterOperator operator, String value) {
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

    private Predicate buildBigDecimalPredicate(CriteriaBuilder criteriaBuilder, Path<?> path, FilterOperator operator, BigDecimal value) {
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

    @SuppressWarnings("unchecked")
    private Predicate buildAssetTypePredicate(CriteriaBuilder criteriaBuilder, Path<?> path, FilterOperator operator, AssetListFilter filter) {
        Expression<AssetType> expression = (Expression<AssetType>) path;
        return switch (operator) {
            case EQ -> criteriaBuilder.equal(expression, AssetFilterValueCoercer.asAssetType(filter));
            case NE -> criteriaBuilder.notEqual(expression, AssetFilterValueCoercer.asAssetType(filter));
            case IN -> expression.in(AssetFilterValueCoercer.asAssetTypeList(filter));
            default -> throw unsupported(operator);
        };
    }

    @SuppressWarnings("unchecked")
    private Predicate buildAssetStatusPredicate(CriteriaBuilder criteriaBuilder, Path<?> path, FilterOperator operator, AssetListFilter filter) {
        Expression<AssetStatus> expression = (Expression<AssetStatus>) path;
        return switch (operator) {
            case EQ -> criteriaBuilder.equal(expression, AssetFilterValueCoercer.asAssetStatus(filter));
            case NE -> criteriaBuilder.notEqual(expression, AssetFilterValueCoercer.asAssetStatus(filter));
            case IN -> expression.in(AssetFilterValueCoercer.asAssetStatusList(filter));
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
