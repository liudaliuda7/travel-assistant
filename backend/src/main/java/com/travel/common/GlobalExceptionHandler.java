package com.travel.common;

import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseBody;

@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    @ResponseBody
    public Result<Void> handleBiz(BusinessException e) {
        if (e.getErrorCode() != null) {
            return Result.error(e.getErrorCode(), e.getCode(), e.getMessage());
        }
        return Result.error(e.getCode(), e.getMessage());
    }

    @ExceptionHandler(Exception.class)
    @ResponseBody
    public Result<Void> handle(Exception e) {
        e.printStackTrace();
        return Result.error(ErrorCode.SERVER_ERROR, 500, e.getMessage() == null ? "服务异常" : e.getMessage());
    }
}
