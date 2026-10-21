package com.papertrade.api.asset.query;

import com.papertrade.api.enums.FilterOperator;
import com.papertrade.api.exception.InvalidAssetListQueryException;
import jakarta.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

@Component
public class AssetListQueryParser {

    private static final Pattern FILTER_PARAMETER = Pattern.compile("^filter\\[([^\\]]+)\\]\\[([^\\]]+)\\]$");

    public AssetListQuery parse(HttpServletRequest request, int page, int size) {
        List<AssetListFilter> filters = parseFilters(request);
        List<AssetListSort> sorts = parseSorts(request);
        return new AssetListQuery(page, size, filters, sorts);
    }

    private List<AssetListFilter> parseFilters(HttpServletRequest request) {
        List<AssetListFilter> filters = new ArrayList<>();
        request.getParameterMap().forEach((name, values) -> {
            Matcher matcher = FILTER_PARAMETER.matcher(name);
            if (!matcher.matches()) {
                return;
            }
            String fieldName = matcher.group(1);
            String operatorName = matcher.group(2);
            AssetListField field = AssetListField.fromApiName(fieldName).orElseThrow(() -> new InvalidAssetListQueryException("Unknown filter field: " + fieldName));
            FilterOperator operator = FilterOperator.fromApiName(operatorName).orElseThrow(() -> new InvalidAssetListQueryException("Unknown filter operator: " + operatorName));
            if (values == null || values.length == 0 || values[0] == null || values[0].isBlank()) {
                throw new InvalidAssetListQueryException("Filter value is required for field: " + fieldName);
            }
            filters.add(new AssetListFilter(field, operator, values[0]));
        });
        return filters;
    }

    private List<AssetListSort> parseSorts(HttpServletRequest request) {
        String[] sortParameters = request.getParameterValues("sort");
        if (sortParameters == null || sortParameters.length == 0) {
            return List.of();
        }
        List<AssetListSort> sorts = new ArrayList<>();
        Set<String> seenFields = new HashSet<>();
        for (String sortParameter : sortParameters) {
            AssetListSort sort = parseSortToken(sortParameter);
            if (!seenFields.add(sort.field().apiName())) {
                throw new InvalidAssetListQueryException("Duplicate sort field: " + sort.field().apiName());
            }
            sorts.add(sort);
        }
        return sorts;
    }

    private AssetListSort parseSortToken(String sortParameter) {
        if (sortParameter == null || sortParameter.isBlank()) {
            throw new InvalidAssetListQueryException("Sort parameter must not be blank");
        }
        String token = sortParameter.trim();
        Sort.Direction direction = Sort.Direction.ASC;
        String fieldName = token;

        if (token.startsWith("-")) {
            direction = Sort.Direction.DESC;
            fieldName = token.substring(1).trim();
        } else if (token.contains(":")) {
            String[] parts = token.split(":", 2);
            fieldName = parts[0].trim();
            direction = parseDirection(parts[1].trim(), fieldName);
        } else if (token.contains(",")) {
            String[] parts = token.split(",", 2);
            fieldName = parts[0].trim();
            direction = parseDirection(parts[1].trim(), fieldName);
        }

        final String sortFieldName = fieldName;
        if (sortFieldName.isEmpty()) {
            throw new InvalidAssetListQueryException("Sort field must not be blank");
        }
        AssetListField field = AssetListField.fromApiName(sortFieldName).orElseThrow(() -> new InvalidAssetListQueryException("Unknown sort field: " + sortFieldName));
        return new AssetListSort(field, direction);
    }

    private Sort.Direction parseDirection(String directionValue, String fieldName) {
        if (directionValue.isBlank()) {
            throw new InvalidAssetListQueryException("Invalid sort direction for field: " + fieldName);
        }
        return Sort.Direction.fromOptionalString(directionValue).orElseThrow(() -> new InvalidAssetListQueryException("Invalid sort direction for field: " + fieldName));
    }
}
