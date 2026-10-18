package com.papertrade.api.user.query;

import com.papertrade.api.enums.FilterOperator;
import com.papertrade.api.exception.InvalidUserListQueryException;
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
public class UserListQueryParser {

    private static final Pattern FILTER_PARAMETER =
            Pattern.compile("^filter\\[([^\\]]+)\\]\\[([^\\]]+)\\]$");

    public UserListQuery parse(HttpServletRequest request, int page, int size) {
        List<UserListFilter> filters = parseFilters(request);
        List<UserListSort> sorts = parseSorts(request);
        return new UserListQuery(page, size, filters, sorts);
    }

    private List<UserListFilter> parseFilters(HttpServletRequest request) {
        List<UserListFilter> filters = new ArrayList<>();
        request.getParameterMap().forEach((name, values) -> {
            Matcher matcher = FILTER_PARAMETER.matcher(name);
            if (!matcher.matches()) {
                return;
            }
            String fieldName = matcher.group(1);
            String operatorName = matcher.group(2);
            UserListField field = UserListField.fromApiName(fieldName)
                    .orElseThrow(() -> new InvalidUserListQueryException("Unknown filter field: " + fieldName));
            FilterOperator operator = FilterOperator.fromApiName(operatorName)
                    .orElseThrow(() ->
                            new InvalidUserListQueryException("Unknown filter operator: " + operatorName));
            if (values == null || values.length == 0 || values[0] == null || values[0].isBlank()) {
                throw new InvalidUserListQueryException("Filter value is required for field: " + fieldName);
            }
            filters.add(new UserListFilter(field, operator, values[0]));
        });
        return filters;
    }

    private List<UserListSort> parseSorts(HttpServletRequest request) {
        String[] sortParameters = request.getParameterValues("sort");
        if (sortParameters == null || sortParameters.length == 0) {
            return List.of();
        }
        List<UserListSort> sorts = new ArrayList<>();
        Set<String> seenFields = new HashSet<>();
        for (String sortParameter : sortParameters) {
            UserListSort sort = parseSortToken(sortParameter);
            if (!seenFields.add(sort.field().apiName())) {
                throw new InvalidUserListQueryException("Duplicate sort field: " + sort.field().apiName());
            }
            sorts.add(sort);
        }
        return sorts;
    }

    private UserListSort parseSortToken(String sortParameter) {
        if (sortParameter == null || sortParameter.isBlank()) {
            throw new InvalidUserListQueryException("Sort parameter must not be blank");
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
            throw new InvalidUserListQueryException("Sort field must not be blank");
        }
        UserListField field = UserListField.fromApiName(sortFieldName)
                .orElseThrow(() -> new InvalidUserListQueryException("Unknown sort field: " + sortFieldName));
        return new UserListSort(field, direction);
    }

    private Sort.Direction parseDirection(String directionValue, String fieldName) {
        if (directionValue.isBlank()) {
            throw new InvalidUserListQueryException("Invalid sort direction for field: " + fieldName);
        }
        return Sort.Direction.fromOptionalString(directionValue)
                .orElseThrow(() -> new InvalidUserListQueryException("Invalid sort direction for field: " + fieldName));
    }
}
