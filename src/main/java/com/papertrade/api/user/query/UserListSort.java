package com.papertrade.api.user.query;

import org.springframework.data.domain.Sort;

public record UserListSort(UserListField field, Sort.Direction direction) {}
