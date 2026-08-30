package com.commerce.server.global.exception;

import com.commerce.server.global.common.ApiResponse;
import com.commerce.server.global.common.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 전역 예외 처리기. CustomException, Validation 오류, 미처리 예외를 ApiResponse 형태로 변환한다.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * 비즈니스 예외를 처리한다. ErrorCode의 HTTP 상태와 메시지를 그대로 응답한다.
     *
     * @param e 발생한 CustomException
     * @return ErrorCode에 정의된 상태코드와 메시지
     */
    @ExceptionHandler(CustomException.class)
    public ResponseEntity<ApiResponse<Void>> handleCustomException(CustomException e) {
        ErrorCode errorCode = e.getErrorCode();
        return ResponseEntity
                .status(errorCode.getStatus())
                .body(ApiResponse.fail(errorCode.getMessage()));
    }

    /**
     * @Valid 검증 실패 시 첫 번째 필드 오류 메시지를 반환한다.
     *
     * @param e 발생한 MethodArgumentNotValidException
     * @return 400 Bad Request + 첫 번째 필드 오류 메시지
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleValidationException(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .findFirst()
                .orElse(ErrorCode.INVALID_INPUT_VALUE.getMessage());
        return ResponseEntity
                .badRequest()
                .body(ApiResponse.fail(message));
    }

    /**
     * 처리되지 않은 예외를 500으로 응답한다. 예외는 로그로 기록한다.
     *
     * @param e 발생한 Exception
     * @return 500 Internal Server Error
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleException(Exception e) {
        log.error("Unhandled exception", e);
        return ResponseEntity
                .internalServerError()
                .body(ApiResponse.fail(ErrorCode.INTERNAL_SERVER_ERROR.getMessage()));
    }
}
