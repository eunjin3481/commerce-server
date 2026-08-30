package com.commerce.server.global.exception;

import com.commerce.server.global.common.ErrorCode;
import lombok.Getter;

/**
 * 비즈니스 로직 예외. ErrorCode를 통해 HTTP 상태와 메시지를 함께 전달한다.
 */
@Getter
public class CustomException extends RuntimeException {

    private final ErrorCode errorCode;

    /**
     * ErrorCode로 예외를 생성한다.
     *
     * @param errorCode 발생한 비즈니스 오류 코드
     */
    public CustomException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.errorCode = errorCode;
    }
}
