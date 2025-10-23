package com.example.learning.interfaces.rest.dto;

/**
 * TaskApiResponse - API 응답 DTO
 *
 * 작업 생성/완료 등의 응답을 표현
 */
public record TaskApiResponse(
    String taskId,
    String message
) {
}
