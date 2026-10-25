package com.papertrade.api.holding.query;

import com.papertrade.api.enums.FilterOperator;
import com.papertrade.api.exception.InvalidHoldingListQueryException;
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
public class HoldingListQueryParser {

    private static final Pattern FILTER_PARAMETER = Pattern.compile("^filter\\[([^\\]]+)\\]\\[([^\\]]+)\\]$");

    public HoldingListQuery parse(HttpServletRequest request, int page, int size) {
        return new HoldingListQuery(page, size, parseFilters(request), parseSorts(request));
    }

    private List<HoldingListFilter> parseFilters(HttpServletRequest request) {
        List<HoldingListFilter> filters = new ArrayList<>();
        request.getParameterMap().forEach((name, values) -> {
            Matcher matcher = FILTER_PARAMETER.matcher(name);
            if (!matcher.matches()) {
                return;
            }
            String fieldName = matcher.group(1);
            String operatorName = matcher.group(2);
            HoldingListField field = HoldingListField.fromApiName(fieldName)
                    .orElseThrow(() -> new InvalidHoldingListQueryException("Unknown filter field: " + fieldName));
            FilterOperator operator = FilterOperator.fromApiName(operatorName)
                    .orElseThrow(() -> new InvalidHoldingListQueryException("Unknown filter operator: " + operatorName));
            if (values == null || values.length == 0 || values[0] == null || values[0].isBlank()) {
                throw new InvalidHoldingListQueryException("Filter value is required for field: " + fieldName);
            }
            filters.add(new HoldingListFilter(field, operator, values[0]));
        });
        return filters;
    }

    private List<HoldingListSort> parseSorts(HttpServletRequest request) {
        String[] sortParameters = request.getParameterValues("sort");
        if (sortParameters == null || sortParameters.length == 0) {
            return List.of();
        }
        List<HoldingListSort> sorts = new ArrayList<>();
        Set<String> seenFields = new HashSet<>();
        for (String sortParameter : sortParameters) {
            HoldingListSort sort = parseSortToken(sortParameter);
            if (!seenFields.add(sort.field().apiName())) {
                throw new InvalidHoldingListQueryException("Duplicate sort field: " + sort.field().apiName());
            }
            sorts.add(sort);
        }
        return sorts;
    }

    private HoldingListSort parseSortToken(String sortParameter) {
        if (sortParameter == null || sortParameter.isBlank()) {
            throw new InvalidHoldingListQueryException("Sort parameter must not be blank");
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
            throw new InvalidHoldingListQueryException("Sort field must not be blank");
        }
        HoldingListField field = HoldingListField.fromApiName(sortFieldName)
                .orElseThrow(() -> new InvalidHoldingListQueryException("Unknown sort field: " + sortFieldName));
        return new HoldingListSort(field, direction);
    }

    private Sort.Direction parseDirection(String directionValue, String fieldName) {
        if (directionValue.isBlank()) {
            throw new InvalidHoldingListQueryException("Invalid sort direction for field: " + fieldName);
        }
        return Sort.Direction.fromOptionalString(directionValue)
                .orElseThrow(() -> new InvalidHoldingListQueryException("Invalid sort direction for field: " + fieldName));
    }
}
