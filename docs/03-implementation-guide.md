# 실전 구현 가이드

## 프로젝트 구현 완벽 가이드

이 문서는 헥사고날 아키텍처와 DDD를 적용한 실제 구현 과정을 단계별로 설명합니다.

## 구현 순서

### 1단계: 도메인 모델링

#### 1.1 도메인 이해하기

먼저 비즈니스 요구사항을 분석합니다:

```
요구사항:
- 사용자는 작업(Task)을 생성할 수 있다
- 작업은 제목과 설명을 가진다
- 작업은 대기 → 진행 중 → 완료 상태로 전환된다
- 완료된 작업은 수정할 수 없다
```

#### 1.2 Value Objects 식별

**원칙**: 식별자가 없고 값으로만 비교되는 개념

```java
// TaskId.java - 식별자를 Value Object로
public class TaskId implements Serializable {
    private final String value;

    private TaskId(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("TaskId cannot be null or empty");
        }
        this.value = value;
    }

    public static TaskId generate() {
        return new TaskId(UUID.randomUUID().toString());
    }

    public static TaskId of(String value) {
        return new TaskId(value);
    }

    // equals, hashCode, toString
}
```

**핵심 패턴**:
1. ✅ 생성자는 `private` → 팩토리 메서드 사용
2. ✅ 필드는 `final` → 불변성 보장
3. ✅ 생성 시 검증 → 항상 유효한 상태

#### 1.3 Aggregate Root 구현

```java
// Task.java
public class Task extends AggregateRoot<TaskId> {
    private TaskTitle title;
    private TaskDescription description;
    private TaskStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime completedAt;

    // JPA를 위한 기본 생성자 (protected)
    protected Task() {}

    // 팩토리 메서드: 생성 로직 캡슐화
    public static Task create(TaskTitle title, TaskDescription description) {
        if (title == null) {
            throw new IllegalArgumentException("Task title is required");
        }

        Task task = new Task();
        task.id = TaskId.generate();
        task.title = title;
        task.description = description != null ? description : TaskDescription.empty();
        task.status = TaskStatus.PENDING;
        task.createdAt = LocalDateTime.now();

        // 도메인 이벤트 발행
        task.registerEvent(new TaskCreatedEvent(task.id, task.title, task.createdAt));

        return task;
    }

    // 비즈니스 메서드
    public void complete() {
        if (status.isCompleted()) {
            throw new IllegalStateException("Task is already completed");
        }
        this.status = TaskStatus.COMPLETED;
        this.completedAt = LocalDateTime.now();
        registerEvent(new TaskCompletedEvent(this.id, this.completedAt));
    }
}
```

**주요 포인트**:
1. `create()` 팩토리 메서드로 생성 로직 캡슐화
2. `complete()` 등 비즈니스 메서드에 불변식 검증 포함
3. 도메인 이벤트는 상태 변경 후 즉시 등록

### 2단계: 애플리케이션 레이어 구현

#### 2.1 Ports 정의

**Inbound Port (Use Case)**:

```java
// CreateTaskUseCase.java
public interface CreateTaskUseCase {
    TaskId createTask(CreateTaskCommand command);
}

// Command 객체
public record CreateTaskCommand(
    String title,
    String description
) {
    public CreateTaskCommand {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Title is required");
        }
    }
}
```

**Outbound Port**:

```java
// TaskPersistencePort.java
public interface TaskPersistencePort {
    Task save(Task task);
    Optional<Task> findById(TaskId taskId);
    boolean existsById(TaskId taskId);
}
```

#### 2.2 Application Service 구현

```java
@Service
@Transactional(readOnly = true)
public class TaskApplicationService
    implements CreateTaskUseCase, CompleteTaskUseCase, GetTaskQuery {

    private final TaskPersistencePort taskPersistencePort;
    private final TaskCachePort taskCachePort;
    private final EventPublisherPort eventPublisherPort;

    @Override
    @Transactional
    public TaskId createTask(CreateTaskCommand command) {
        // 1. Command → Value Object 변환
        TaskTitle title = TaskTitle.of(command.title());
        TaskDescription description = command.description() != null
            ? TaskDescription.of(command.description())
            : TaskDescription.empty();

        // 2. 도메인 객체 생성
        Task task = Task.create(title, description);

        // 3. 영속화
        Task savedTask = taskPersistencePort.save(task);

        // 4. 캐시 저장
        taskCachePort.put(savedTask);

        // 5. 이벤트 발행
        publishEvents(savedTask);

        return savedTask.getId();
    }

    private void publishEvents(Task task) {
        for (DomainEvent event : task.getDomainEvents()) {
            eventPublisherPort.publish(event);
        }
        task.clearDomainEvents();
    }
}
```

**Application Service의 책임**:
1. ✅ 트랜잭션 관리 (`@Transactional`)
2. ✅ 도메인 객체 조율
3. ✅ DTO ↔ 도메인 변환
4. ❌ 비즈니스 로직 (도메인으로 위임)

### 3단계: Infrastructure 레이어 구현

#### 3.1 JPA 엔티티 (영속성 모델)

```java
@Entity
@Table(name = "tasks")
public class TaskJpaEntity {
    @Id
    @Column(name = "task_id", length = 36)
    private String id;

    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private TaskStatus status;

    // 도메인 → JPA 변환
    public static TaskJpaEntity from(Task task) {
        TaskJpaEntity entity = new TaskJpaEntity();
        entity.id = task.getId().getValue();
        entity.title = task.getTitle().getValue();
        entity.status = task.getStatus();
        // ...
        return entity;
    }

    // JPA → 도메인 변환
    public Task toDomain() {
        return Task.reconstruct(
            TaskId.of(this.id),
            TaskTitle.of(this.title),
            // ...
        );
    }
}
```

**핵심 원칙**:
- 도메인 모델과 영속성 모델 분리
- `from()`: 도메인 → JPA
- `toDomain()`: JPA → 도메인

#### 3.2 Persistence Adapter 구현

```java
@Component
public class TaskPersistenceAdapter implements TaskPersistencePort {
    private final TaskJpaRepository jpaRepository;

    @Override
    public Task save(Task task) {
        TaskJpaEntity entity = TaskJpaEntity.from(task);
        TaskJpaEntity saved = jpaRepository.save(entity);
        return saved.toDomain();
    }

    @Override
    public Optional<Task> findById(TaskId taskId) {
        return jpaRepository.findById(taskId.getValue())
            .map(TaskJpaEntity::toDomain);
    }
}
```

#### 3.3 Cache Adapter 구현 (Redis)

```java
@Component
public class TaskCacheAdapter implements TaskCachePort {
    private static final String CACHE_KEY_PREFIX = "task:";
    private static final Duration CACHE_TTL = Duration.ofMinutes(30);

    private final RedisTemplate<String, String> redisTemplate;
    private final ObjectMapper objectMapper;

    @Override
    public Optional<Task> get(TaskId taskId) {
        String key = buildKey(taskId);
        String json = redisTemplate.opsForValue().get(key);

        if (json == null) {
            return Optional.empty();
        }

        TaskCacheData cacheData = objectMapper.readValue(json, TaskCacheData.class);
        return Optional.of(cacheData.toDomain());
    }

    @Override
    public void put(Task task) {
        String key = buildKey(task.getId());
        TaskCacheData cacheData = TaskCacheData.from(task);
        String json = objectMapper.writeValueAsString(cacheData);

        redisTemplate.opsForValue().set(key, json, CACHE_TTL);
    }

    private String buildKey(TaskId taskId) {
        return CACHE_KEY_PREFIX + taskId.getValue();
    }
}
```

**Cache-Aside 패턴**:
```java
// Application Service에서의 사용
public TaskResponse getTask(String taskId) {
    TaskId id = TaskId.of(taskId);

    // 1. 캐시 조회
    Task task = taskCachePort.get(id)
        .orElseGet(() -> {
            // 2. 캐시 미스 시 DB 조회
            Task found = taskPersistencePort.findById(id)
                .orElseThrow(() -> new TaskNotFoundException(id));

            // 3. 캐시에 저장
            taskCachePort.put(found);

            return found;
        });

    return TaskResponse.from(task);
}
```

### 4단계: Interfaces 레이어 구현

#### 4.1 REST Controller

```java
@RestController
@RequestMapping("/api/v1/tasks")
public class TaskController {
    private final CreateTaskUseCase createTaskUseCase;
    private final CompleteTaskUseCase completeTaskUseCase;
    private final GetTaskQuery getTaskQuery;

    @PostMapping
    public ResponseEntity<TaskApiResponse> createTask(
        @Valid @RequestBody CreateTaskRequest request
    ) {
        // 1. DTO → Command 변환
        CreateTaskCommand command = new CreateTaskCommand(
            request.title(),
            request.description()
        );

        // 2. Use Case 실행
        TaskId taskId = createTaskUseCase.createTask(command);

        // 3. HTTP 응답 생성
        TaskApiResponse response = new TaskApiResponse(
            taskId.getValue(),
            "Task created successfully"
        );

        return ResponseEntity
            .created(URI.create("/api/v1/tasks/" + taskId.getValue()))
            .body(response);
    }
}
```

#### 4.2 요청/응답 DTO

```java
// CreateTaskRequest.java
public record CreateTaskRequest(
    @NotBlank(message = "Title is required")
    @Size(min = 1, max = 200)
    String title,

    @Size(max = 1000)
    String description
) {}

// TaskResponse.java (Application Layer)
public record TaskResponse(
    String id,
    String title,
    String description,
    TaskStatus status,
    LocalDateTime createdAt,
    LocalDateTime completedAt
) {
    public static TaskResponse from(Task task) {
        return new TaskResponse(
            task.getId().getValue(),
            task.getTitle().getValue(),
            task.getDescription().getValue(),
            task.getStatus(),
            task.getCreatedAt(),
            task.getCompletedAt()
        );
    }
}
```

#### 4.3 예외 처리

```java
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(TaskNotFoundException.class)
    public ProblemDetail handleTaskNotFoundException(TaskNotFoundException ex) {
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(
            HttpStatus.NOT_FOUND,
            ex.getMessage()
        );
        problemDetail.setTitle("Task Not Found");
        problemDetail.setProperty("taskId", ex.getTaskId().getValue());
        return problemDetail;
    }

    @ExceptionHandler(IllegalStateException.class)
    public ProblemDetail handleIllegalStateException(IllegalStateException ex) {
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(
            HttpStatus.BAD_REQUEST,
            ex.getMessage()
        );
        problemDetail.setTitle("Business Rule Violation");
        return problemDetail;
    }
}
```

## 데이터 흐름 예시

### 작업 생성 흐름

```
┌──────────────┐
│   Client     │
└──────┬───────┘
       │ POST /api/v1/tasks {"title": "...", "description": "..."}
       ▼
┌──────────────────────────┐
│   TaskController         │
│   (Interfaces Layer)     │
└──────┬───────────────────┘
       │ CreateTaskCommand
       ▼
┌──────────────────────────┐
│ TaskApplicationService   │
│   (Application Layer)    │
└──────┬───────────────────┘
       │ Task.create()
       ▼
┌──────────────────────────┐
│        Task              │
│   (Domain Layer)         │
└──────┬───────────────────┘
       │ Task 객체
       ▼
┌──────────────────────────┐
│ TaskPersistenceAdapter   │
│   (Infrastructure)       │
└──────┬───────────────────┘
       │ TaskJpaEntity
       ▼
┌──────────────────────────┐
│      Database            │
└──────────────────────────┘
```

### 작업 조회 흐름 (Cache-Aside)

```
Client → Controller → Application Service
                            │
                            ├─→ TaskCachePort.get()
                            │   └─→ Redis (Cache Hit)
                            │       └─→ Task 반환
                            │
                            └─→ Cache Miss
                                └─→ TaskPersistencePort.findById()
                                    └─→ Database
                                        └─→ Task 조회
                                            └─→ TaskCachePort.put()
                                                └─→ Redis에 저장
```

## 설정 파일

### application.yml

```yaml
spring:
  application:
    name: hexagonal-ddd-learning

  # H2 Database
  datasource:
    url: jdbc:h2:mem:taskdb
    driver-class-name: org.h2.Driver
    username: sa
    password:

  # JPA
  jpa:
    hibernate:
      ddl-auto: create-drop
    show-sql: true
    properties:
      hibernate:
        format_sql: true
    open-in-view: false  # OSIV 비활성화

  # Redis
  data:
    redis:
      host: localhost
      port: 6379

logging:
  level:
    com.example.learning: DEBUG
```

## 실행 방법

### 1. Redis 시작

```bash
# Docker 사용
docker run -d -p 6379:6379 redis:7-alpine

# 또는 로컬 Redis 설치 후 실행
redis-server
```

### 2. 애플리케이션 실행

```bash
./gradlew bootRun
```

### 3. API 테스트

#### 작업 생성
```bash
curl -X POST http://localhost:8080/api/v1/tasks \
  -H "Content-Type: application/json" \
  -d '{
    "title": "첫 번째 작업",
    "description": "헥사고날 아키텍처 학습하기"
  }'

# 응답
{
  "taskId": "550e8400-e29b-41d4-a716-446655440000",
  "message": "Task created successfully"
}
```

#### 작업 조회
```bash
curl http://localhost:8080/api/v1/tasks/550e8400-e29b-41d4-a716-446655440000

# 응답
{
  "id": "550e8400-e29b-41d4-a716-446655440000",
  "title": "첫 번째 작업",
  "description": "헥사고날 아키텍처 학습하기",
  "status": "PENDING",
  "createdAt": "2024-10-21T10:30:00",
  "completedAt": null
}
```

#### 작업 완료
```bash
curl -X POST http://localhost:8080/api/v1/tasks/550e8400-e29b-41d4-a716-446655440000/complete

# 응답
{
  "taskId": "550e8400-e29b-41d4-a716-446655440000",
  "message": "Task completed successfully"
}
```

## 구현 시 주의사항

### 1. 레이어 간 의존성

✅ **올바른 의존성**:
```
Interfaces → Application → Domain
Infrastructure → Application
```

❌ **잘못된 의존성**:
```
Domain → Infrastructure  (절대 안 됨!)
Application → Interfaces (안 됨!)
```

### 2. 트랜잭션 경계

```java
// ✅ Application Service에서 트랜잭션 관리
@Service
@Transactional
public class TaskApplicationService {
    public void completeTask(...) {
        // 전체가 하나의 트랜잭션
    }
}

// ❌ Domain에서 트랜잭션 (안 됨!)
public class Task {
    @Transactional  // 도메인은 기술 무관
    public void complete() { ... }
}
```

### 3. 도메인 이벤트 처리

```java
// Application Service에서 이벤트 발행
public TaskId createTask(CreateTaskCommand command) {
    Task task = Task.create(...);
    Task saved = taskPersistencePort.save(task);

    // 이벤트 발행
    publishEvents(saved);  // 트랜잭션 내에서

    return saved.getId();
}

// 이벤트 리스너는 비동기 처리
@EventListener
@Async
public void handleTaskCompleted(TaskCompletedEvent event) {
    // 사이드 이펙트 처리
}
```

## 다음 단계

- [04-testing-strategy.md](./04-testing-strategy.md) - 테스트 전략
- [05-cqrs-pattern.md](./05-cqrs-pattern.md) - CQRS 패턴
- [06-best-practices.md](./06-best-practices.md) - 베스트 프랙티스
