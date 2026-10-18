package com.papertrade.api.user.query;

import com.papertrade.api.enums.FilterOperator;

public record UserListFilter(UserListField field, FilterOperator operator, String value) {}
