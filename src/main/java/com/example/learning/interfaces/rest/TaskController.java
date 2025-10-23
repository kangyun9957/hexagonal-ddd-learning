package com.example.learning.interfaces.rest;

import com.example.learning.application.port.in.*;
import com.example.learning.application.port.in.response.TaskResponse;
import com.example.learning.domain.task.TaskId;
import com.example.learning.interfaces.rest.dto.CreateTaskRequest;
import com.example.learning.interfaces.rest.dto.TaskApiResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;

/**
 * TaskController - REST API 컨트롤러
 *
 * Interfaces 레이어의 진입점입니다.
 * 책임:
 * - HTTP 요청/응답 처리
 * - DTO 변환
 * - Use Case 호출
 * - HTTP 상태 코드 설정
 *
 * 주의:
 * - 비즈니스 로직을 포함하지 않음
 * - 도메인 객체를 직접 노출하지 않음
 */
@RestController
@RequestMapping("/api/v1/tasks")
public class TaskController {

    private final CreateTaskUseCase createTaskUseCase;
    private final CompleteTaskUseCase completeTaskUseCase;
    private final GetTaskQuery getTaskQuery;

    public TaskController(
        CreateTaskUseCase createTaskUseCase,
        CompleteTaskUseCase completeTaskUseCase,
        GetTaskQuery getTaskQuery
    ) {
        this.createTaskUseCase = createTaskUseCase;
        this.completeTaskUseCase = completeTaskUseCase;
        this.getTaskQuery = getTaskQuery;
    }

    /**
     * 작업 생성 API
     *
     * POST /api/v1/tasks
     */
    @PostMapping
    public ResponseEntity<TaskApiResponse> createTask(@Valid @RequestBody CreateTaskRequest request) {
        // 1. DTO -> Command 변환
        CreateTaskCommand command = new CreateTaskCommand(
            request.title(),
            request.description()
        );

        // 2. Use Case 실행
        TaskId taskId = createTaskUseCase.createTask(command);

        // 3. 응답 생성
        TaskApiResponse response = new TaskApiResponse(
            taskId.getValue(),
            "Task created successfully"
        );

        // 4. HTTP 201 Created 응답
        return ResponseEntity
            .created(URI.create("/api/v1/tasks/" + taskId.getValue()))
            .body(response);
    }

    /**
     * 작업 조회 API
     *
     * GET /api/v1/tasks/{taskId}
     */
    @GetMapping("/{taskId}")
    public ResponseEntity<TaskResponse> getTask(@PathVariable String taskId) {
        TaskResponse response = getTaskQuery.getTask(taskId);
        return ResponseEntity.ok(response);
    }

    /**
     * 작업 완료 API
     *
     * POST /api/v1/tasks/{taskId}/complete
     */
    @PostMapping("/{taskId}/complete")
    public ResponseEntity<TaskApiResponse> completeTask(@PathVariable String taskId) {
        // 1. Command 생성
        CompleteTaskCommand command = new CompleteTaskCommand(taskId);

        // 2. Use Case 실행
        completeTaskUseCase.completeTask(command);

        // 3. 응답 생성
        TaskApiResponse response = new TaskApiResponse(
            taskId,
            "Task completed successfully"
        );

        return ResponseEntity.ok(response);
    }
}
