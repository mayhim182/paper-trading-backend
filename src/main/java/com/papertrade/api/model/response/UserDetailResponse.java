package com.papertrade.api.model.response;

import com.fasterxml.jackson.annotation.JsonUnwrapped;

/** Single-user view: the same fields as the list item, plus the consolidated unrealised P&amp;L. */
public record UserDetailResponse(
        @JsonUnwrapped UserResponse user,
        UnrealisedPnlSummaryResponse unrealisedPnlSummary) {}
