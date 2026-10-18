package com.papertrade.api.web;

import com.papertrade.api.constant.ApplicationConstants;
import com.papertrade.api.exception.DuplicateUsernameException;
import com.papertrade.api.exception.EmptyPatchRequestException;
import com.papertrade.api.exception.InvalidUserListQueryException;
import com.papertrade.api.exception.UserNotFoundException;
import com.papertrade.api.exception.InvalidLogoutTokenException;
import com.papertrade.api.exception.MissingBearerTokenException;
import com.papertrade.api.asset.AssetNotFoundException;
import com.papertrade.api.purse.PurseImportException;
import com.papertrade.api.trade.TradeValidationException;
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

    @ExceptionHandler(TradeValidationException.class)
    ResponseEntity<Map<String, String>> handleTradeValidation(TradeValidationException ex) {
        return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
    }

    @ExceptionHandler(AssetNotFoundException.class)
    ResponseEntity<Map<String, String>> handleAssetNotFound(AssetNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", ex.getMessage()));
    }

    @ExceptionHandler(DuplicateUsernameException.class)
    ResponseEntity<Map<String, String>> handleDuplicateUsername(DuplicateUsernameException ex) {
        log.debug("event=user.registration.conflict message={}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("message", "Username already exists"));
    }

    @ExceptionHandler(UserNotFoundException.class)
    ResponseEntity<Map<String, String>> handleUserNotFound(UserNotFoundException ex) {
        log.debug("event=user.not_found message={}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "User not found"));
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
