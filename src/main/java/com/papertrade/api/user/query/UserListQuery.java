package com.papertrade.api.user.query;

import java.util.List;

public record UserListQuery(int page, int size, List<UserListFilter> filters, List<UserListSort> sorts) {}
