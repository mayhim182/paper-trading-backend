package com.papertrade.api.web;

import com.papertrade.api.constant.ApplicationConstants;
import com.papertrade.api.exception.AssetNotFoundException;
import com.papertrade.api.exception.DuplicateAssetIdentifierException;
import com.papertrade.api.exception.DuplicateUsernameException;
import com.papertrade.api.exception.EmptyPatchRequestException;
import com.papertrade.api.exception.InvalidAssetListQueryException;
import com.papertrade.api.exception.InvalidBrokerageException;
import com.papertrade.api.exception.InvalidHoldingListQueryException;
import com.papertrade.api.exception.InvalidLeaderboardQueryException;
import com.papertrade.api.exception.InvalidTradeListQueryException;
import com.papertrade.api.exception.InvalidPurseBalanceListQueryException;
import com.papertrade.api.exception.InvalidUserListQueryException;
import com.papertrade.api.exception.UserNotFoundException;
import com.papertrade.api.exception.InvalidLogoutTokenException;
import com.papertrade.api.exception.MissingBearerTokenException;
import com.papertrade.api.exception.AssetImportException;
import com.papertrade.api.exception.PurseImportException;
import com.papertrade.api.exception.TradeValidationException;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AccountExpiredException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.CredentialsExpiredException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(BadCredentialsException.class)
    ResponseEntity<Map<String, String>> handleBadCredentials(BadCredentialsException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Map.of("message", "Invalid username or password"));
    }

    @ExceptionHandler({
        DisabledException.class,
        LockedException.class,
        AccountExpiredException.class,
        CredentialsExpiredException.class
    })
    ResponseEntity<Map<String, String>> handleAccountStatus(AuthenticationException ex) {
        return ResponseEntity
                .status(HttpStatus.FORBIDDEN)
                .body(Map.of("message", ApplicationConstants.ACCOUNT_UNAVAILABLE_MESSAGE));
    }

    @ExceptionHandler({MissingBearerTokenException.class, InvalidLogoutTokenException.class})
    ResponseEntity<Map<String, String>> handleBearerTokenProblems(RuntimeException ex) {
        return ResponseEntity
                .status(HttpStatus.UNAUTHORIZED)
                .body(Map.of("message", ApplicationConstants.UNAUTHORIZED_MESSAGE));
    }

    @ExceptionHandler(PurseImportException.class)
    ResponseEntity<Map<String, String>> handlePurseImport(PurseImportException ex) {
        return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
    }

    @ExceptionHandler(AssetImportException.class)
    ResponseEntity<Map<String, String>> handleAssetImport(AssetImportException ex) {
        return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
    }

    @ExceptionHandler(TradeValidationException.class)
    ResponseEntity<Map<String, String>> handleTradeValidation(TradeValidationException ex) {
        log.debug("event=trade.validation.failed message={}", ex.getMessage());
        return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
    }

    @ExceptionHandler(DuplicateUsernameException.class)
    ResponseEntity<Map<String, String>> handleDuplicateUsername(DuplicateUsernameException ex) {
        log.debug("event=user.registration.conflict message={}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("message", "Username already exists"));
    }

    @ExceptionHandler(DuplicateAssetIdentifierException.class)
    ResponseEntity<Map<String, String>> handleDuplicateAssetIdentifier(DuplicateAssetIdentifierException ex) {
        log.debug("event=asset.creation.conflict message={}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("message", "Asset identifier already exists"));
    }

    @ExceptionHandler(UserNotFoundException.class)
    ResponseEntity<Map<String, String>> handleUserNotFound(UserNotFoundException ex) {
        log.debug("event=user.not_found message={}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "User not found"));
    }

    @ExceptionHandler(AssetNotFoundException.class)
    ResponseEntity<Map<String, String>> handleAssetNotFound(AssetNotFoundException ex) {
        log.debug("event=asset.not_found message={}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "Asset not found"));
    }

    @ExceptionHandler(InvalidBrokerageException.class)
    ResponseEntity<Map<String, String>> handleInvalidBrokerage(InvalidBrokerageException ex) {
        log.debug("event=user.brokerage.invalid message={}", ex.getMessage());
        return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
    }

    @ExceptionHandler(EmptyPatchRequestException.class)
    ResponseEntity<Map<String, String>> handleEmptyPatch(EmptyPatchRequestException ex) {
        return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
    }

    @ExceptionHandler(InvalidUserListQueryException.class)
    ResponseEntity<Map<String, String>> handleInvalidUserListQuery(InvalidUserListQueryException ex) {
        log.debug("event=user.list.invalid_query message={}", ex.getMessage());
        return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
    }

    @ExceptionHandler(InvalidAssetListQueryException.class)
    ResponseEntity<Map<String, String>> handleInvalidAssetListQuery(InvalidAssetListQueryException ex) {
        log.debug("event=asset.list.invalid_query message={}", ex.getMessage());
        return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
    }

    @ExceptionHandler(InvalidTradeListQueryException.class)
    ResponseEntity<Map<String, String>> handleInvalidTradeListQuery(InvalidTradeListQueryException ex) {
        log.debug("event=trade.list.invalid_query message={}", ex.getMessage());
        return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
    }

    @ExceptionHandler(InvalidHoldingListQueryException.class)
    ResponseEntity<Map<String, String>> handleInvalidHoldingListQuery(InvalidHoldingListQueryException ex) {
        log.debug("event=holding.list.invalid_query message={}", ex.getMessage());
        return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
    }

    @ExceptionHandler(InvalidLeaderboardQueryException.class)
    ResponseEntity<Map<String, String>> handleInvalidLeaderboardQuery(InvalidLeaderboardQueryException ex) {
        log.debug("event=leaderboard.invalid_query message={}", ex.getMessage());
        return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
    }

    @ExceptionHandler(InvalidPurseBalanceListQueryException.class)
    ResponseEntity<Map<String, String>> handleInvalidPurseBalanceListQuery(InvalidPurseBalanceListQueryException ex) {
        log.debug("event=purse.balance_list.invalid_query message={}", ex.getMessage());
        return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
    }

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<Map<String, String>> handleResponseStatus(ResponseStatusException ex) {
        String message = ex.getReason() != null ? ex.getReason() : ex.getStatusCode().toString();
        return ResponseEntity.status(ex.getStatusCode()).body(Map.of("message", message));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<Map<String, String>> handleValidation(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .orElse("Validation failed");
        log.debug("event=request.validation.failed message={}", message);
        return ResponseEntity.badRequest().body(Map.of("message", message));
    }
}
