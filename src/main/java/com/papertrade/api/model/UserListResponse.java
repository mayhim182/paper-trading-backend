package com.papertrade.api.model;

import java.util.List;

public record UserListResponse(
        List<UserResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages)
{

}