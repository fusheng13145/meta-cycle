package com.metacycle.common.exception;

import org.springframework.http.HttpStatus;

public enum ErrorCode {
    BAD_REQUEST(HttpStatus.BAD_REQUEST, 40000, "请求参数不合法"),
    VALIDATION_ERROR(HttpStatus.BAD_REQUEST, 40001, "参数校验失败"),
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, 40100, "请先登录"),
    INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED, 40101, "学号或密码错误"),
    FORBIDDEN(HttpStatus.FORBIDDEN, 40300, "无权执行该操作"),
    IDENTITY_NOT_VERIFIED(HttpStatus.FORBIDDEN, 40301, "校园身份审核通过后才能执行该操作"),
    PAYLOAD_TOO_LARGE(HttpStatus.PAYLOAD_TOO_LARGE, 40002, "上传文件大小超出限制"),
    RESOURCE_NOT_FOUND(HttpStatus.NOT_FOUND, 40400, "资源不存在"),
    STUDENT_NO_EXISTS(HttpStatus.CONFLICT, 40901, "该学号已注册"),
    RESOURCE_CONFLICT(HttpStatus.CONFLICT, 40900, "资源状态已变更，请刷新后重试"),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, 50000, "服务器内部错误");

    private final HttpStatus status;
    private final int code;
    private final String defaultMessage;

    ErrorCode(HttpStatus status, int code, String defaultMessage) {
        this.status = status;
        this.code = code;
        this.defaultMessage = defaultMessage;
    }

    public HttpStatus status() {
        return status;
    }

    public int code() {
        return code;
    }

    public String defaultMessage() {
        return defaultMessage;
    }
}
