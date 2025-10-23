# 베스트 프랙티스

## 도메인 레이어

### 1. Value Object는 적극적으로 사용하라

❌ **Primitive Obsession (원시 타입 집착)**:
```java
public class Task {
    private String id;
    private String title;
    private String email;

    public void setTitle(String title) {
        if (title.length() > 200) {  // 검증 로직이 여러 곳에
            throw new IllegalArgumentException();
        }
        this.title = title;
    }
}
```

✅ **Value Objects 사용**:
```java
public class Task {
    private TaskId id;
    private TaskTitle title;  // 항상 유효한 값
    private Email email;

    public void changeTitle(TaskTitle newTitle) {
        // 이미 검증된 객체이므로 비즈니스 로직에만 집중
        if (this.isCompleted()) {
            throw new IllegalStateException("Cannot modify completed task");
        }
        this.title = newTitle;
    }
}
```

### 2. 불변성(Immutability)을 유지하라

✅ **Value Object는 불변**:
```java
public class TaskTitle {
    private final String value;  // final

    private TaskTitle(String value) {  // private constructor
        validate(value);
        this.value = value;
    }

    public static TaskTitle of(String value) {  // factory method
        return new TaskTitle(value);
    }

    // getter만 제공, setter 없음
    public String getValue() {
        return value;
    }
}
```

### 3. 도메인 로직은 도메인 객체에

❌ **빈약한 도메인 모델 (Anemic Domain Model)**:
```java
// Task.java - 단순 데이터 홀더
public class Task {
    private TaskStatus status;

    public TaskStatus getStatus() { return status; }
    public void setStatus(TaskStatus status) { this.status = status; }
}

// TaskService.java - 비즈니스 로직이 서비스에
@Service
public class TaskService {
    public void complete(Task task) {
        if (task.getStatus() == TaskStatus.COMPLETED) {
            throw new IllegalStateException("Already completed");
        }
        task.setStatus(TaskStatus.COMPLETED);
        task.setCompletedAt(LocalDateTime.now());
    }
}
```

✅ **풍부한 도메인 모델 (Rich Domain Model)**:
```java
// Task.java - 비즈니스 로직 포함
public class Task {
    private TaskStatus status;
    private LocalDateTime completedAt;

    public void complete() {
        if (status.isCompleted()) {
            throw new IllegalStateException("Already completed");
        }
        this.status = TaskStatus.COMPLETED;
        this.completedAt = LocalDateTime.now();
        registerEvent(new TaskCompletedEvent(this.id, this.completedAt));
    }
}

// TaskApplicationService.java - 오케스트레이션만
@Service
public class TaskApplicationService {
    public void completeTask(CompleteTaskCommand command) {
        Task task = repository.findById(command.taskId());
        task.complete();  // 도메인 객체에 위임
        repository.save(task);
    }
}
```

### 4. Aggregate는 작게 유지하라

❌ **너무 큰 Aggregate**:
```java
public class Project {
    private ProjectId id;
    private List<Task> tasks;  // 수백 개의 Task
    private List<Member> members;
    private List<Comment> comments;

    public void addTask(Task task) {
        // 하나의 Task 추가에도 전체 Project 로딩 필요
        this.tasks.add(task);
    }
}
```

✅ **작은 Aggregate**:
```java
// Task Aggregate
public class Task {
    private TaskId id;
    private TaskTitle title;
    private ProjectId projectId;  // 참조만 유지
}

// Project Aggregate
public class Project {
    private ProjectId id;
    private ProjectName name;
    // Task 목록은 포함하지 않음
}

// 연관 조회는 Repository나 Query에서
public interface TaskQuery {
    List<Task> findByProjectId(ProjectId projectId);
}
```

### 5. 도메인 이벤트로 Aggregate 간 통신

❌ **직접 의존**:
```java
public class Task {
    private NotificationService notificationService;

    public void complete() {
        this.status = TaskStatus.COMPLETED;
        notificationService.sendEmail(...);  // 외부 의존
    }
}
```

✅ **도메인 이벤트 사용**:
```java
// Task.java
public void complete() {
    this.status = TaskStatus.COMPLETED;
    registerEvent(new TaskCompletedEvent(this.id, LocalDateTime.now()));
}

// TaskEventListener.java
@Component
public class TaskEventListener {
    private final NotificationService notificationService;

    @EventListener
    @Async
    public void handleTaskCompleted(TaskCompletedEvent event) {
        notificationService.sendEmail(...);
    }
}
```

## 애플리케이션 레이어

### 6. Use Case 인터페이스는 명확한 의도를 표현

❌ **일반적인 이름**:
```java
public interface TaskService {
    void update(Task task);
}
```

✅ **구체적인 의도**:
```java
public interface CompleteTaskUseCase {
    void completeTask(CompleteTaskCommand command);
}

public interface AssignTaskUseCase {
    void assignTask(AssignTaskCommand command);
}

public interface ReopenTaskUseCase {
    void reopenTask(ReopenTaskCommand command);
}
```

### 7. Command 객체로 파라미터 캡슐화

❌ **여러 파라미터**:
```java
public interface CreateTaskUseCase {
    TaskId createTask(String title, String description, String assignee, Priority priority);
}
```

✅ **Command 객체**:
```java
public record CreateTaskCommand(
    String title,
    String description,
    String assignee,
    Priority priority
) {
    public CreateTaskCommand {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Title is required");
        }
    }
}

public interface CreateTaskUseCase {
    TaskId createTask(CreateTaskCommand command);
}
```

### 8. 트랜잭션은 Application Service에서

✅ **Application Service에 @Transactional**:
```java
@Service
@Transactional(readOnly = true)
public class TaskApplicationService {

    @Transactional  // Command는 쓰기 트랜잭션
    public TaskId createTask(CreateTaskCommand command) {
        Task task = Task.create(...);
        Task saved = taskPersistencePort.save(task);
        publishEvents(saved);
        return saved.getId();
    }

    // Query는 읽기 전용 트랜잭션 (클래스 레벨)
    public TaskResponse getTask(String taskId) {
        // ...
    }
}
```

### 9. 도메인 이벤트는 트랜잭션 내에서 발행

```java
@Service
@Transactional
public class TaskApplicationService {

    public TaskId createTask(CreateTaskCommand command) {
        // 1. 도메인 객체 생성 및 저장
        Task task = Task.create(...);
        Task saved = taskPersistencePort.save(task);

        // 2. 이벤트 발행 (같은 트랜잭션 내)
        publishEvents(saved);

        return saved.getId();
    }

    private void publishEvents(Task task) {
        for (DomainEvent event : task.getDomainEvents()) {
            eventPublisherPort.publish(event);
        }
        task.clearDomainEvents();
    }
}
```

## Infrastructure 레이어

### 10. 도메인 모델과 영속성 모델 분리

✅ **분리된 모델**:
```java
// Domain Model
public class Task extends AggregateRoot<TaskId> {
    private TaskTitle title;
    private TaskDescription description;
    // 순수 도메인 로직
}

// Persistence Model (JPA Entity)
@Entity
@Table(name = "tasks")
public class TaskJpaEntity {
    @Id
    private String id;

    @Column(name = "title")
    private String title;

    // 도메인 → JPA
    public static TaskJpaEntity from(Task task) {
        TaskJpaEntity entity = new TaskJpaEntity();
        entity.id = task.getId().getValue();
        entity.title = task.getTitle().getValue();
        return entity;
    }

    // JPA → 도메인
    public Task toDomain() {
        return Task.reconstruct(
            TaskId.of(this.id),
            TaskTitle.of(this.title),
            // ...
        );
    }
}
```

**장점**:
- 도메인 모델이 JPA 어노테이션으로 오염되지 않음
- 영속성 기술 변경 시 도메인 영향 없음
- 테스트 용이성

### 11. Repository는 Aggregate Root만

✅ **Aggregate Root만 Repository 제공**:
```java
// ✅ Task는 Aggregate Root → Repository 있음
public interface TaskRepository {
    Task save(Task task);
    Optional<Task> findById(TaskId id);
}

// ❌ Value Object는 Repository 없음
// public interface TaskTitleRepository { }  (X)

// ❌ Entity 내부 객체는 Repository 없음
// Aggregate Root를 통해서만 접근
```

### 12. 캐싱 전략 명확히

```java
@Component
public class TaskCacheAdapter implements TaskCachePort {
    private static final Duration CACHE_TTL = Duration.ofMinutes(30);

    @Override
    public Optional<Task> get(TaskId taskId) {
        String key = buildKey(taskId);
        String json = redisTemplate.opsForValue().get(key);

        if (json == null) {
            log.debug("Cache miss: {}", taskId);
            return Optional.empty();
        }

        log.debug("Cache hit: {}", taskId);
        return Optional.of(deserialize(json));
    }

    @Override
    public void put(Task task) {
        String key = buildKey(task.getId());
        String json = serialize(task);
        redisTemplate.opsForValue().set(key, json, CACHE_TTL);
    }

    @Override
    public void evict(TaskId taskId) {
        redisTemplate.delete(buildKey(taskId));
    }
}
```

## Interfaces 레이어

### 13. 도메인 객체를 직접 노출하지 말라

❌ **도메인 객체 노출**:
```java
@RestController
public class TaskController {
    @GetMapping("/tasks/{id}")
    public Task getTask(@PathVariable String id) {
        return taskQuery.getTask(id);  // 도메인 객체 반환
    }
}
```

✅ **DTO 사용**:
```java
@RestController
public class TaskController {
    @GetMapping("/tasks/{id}")
    public TaskResponse getTask(@PathVariable String id) {
        return taskQuery.getTask(id);  // DTO 반환
    }
}

public record TaskResponse(
    String id,
    String title,
    TaskStatus status
    // 필요한 필드만
) {
    public static TaskResponse from(Task task) {
        return new TaskResponse(
            task.getId().getValue(),
            task.getTitle().getValue(),
            task.getStatus()
        );
    }
}
```

### 14. 입력 검증은 레이어별로

```java
// DTO 레벨: 형식 검증
public record CreateTaskRequest(
    @NotBlank(message = "Title is required")
    @Size(min = 1, max = 200)
    String title
) {}

// Command 레벨: 필수 값 검증
public record CreateTaskCommand(String title, String description) {
    public CreateTaskCommand {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Title is required");
        }
    }
}

// Domain 레벨: 비즈니스 규칙 검증
public class TaskTitle {
    private TaskTitle(String value) {
        validate(value);  // 비즈니스 규칙
        this.value = value;
    }
}
```

### 15. REST API는 RESTful하게

```java
@RestController
@RequestMapping("/api/v1/tasks")
public class TaskController {

    // ✅ RESTful
    @PostMapping  // POST /api/v1/tasks
    public ResponseEntity<TaskApiResponse> createTask(@RequestBody CreateTaskRequest request) {
        // ...
        return ResponseEntity.created(location).body(response);
    }

    @GetMapping("/{taskId}")  // GET /api/v1/tasks/{id}
    public ResponseEntity<TaskResponse> getTask(@PathVariable String taskId) {
        // ...
    }

    @PostMapping("/{taskId}/complete")  // POST /api/v1/tasks/{id}/complete
    public ResponseEntity<TaskApiResponse> completeTask(@PathVariable String taskId) {
        // ...
    }

    // ❌ 비RESTful
    // @PostMapping("/completeTask?id={id}")
    // @GetMapping("/task/get/{id}")
}
```

## 테스트

### 16. 테스트 피라미드를 따르라

```
     ┌────────┐
     │  E2E   │  10%
     ├────────┤
     │  통합   │  30%
     ├────────┤
     │  단위   │  60%
     └────────┘
```

### 17. 도메인 테스트는 외부 의존성 없이

```java
// ✅ 순수 Java 테스트
class TaskTest {
    @Test
    void completeTask() {
        // Given
        Task task = Task.create(TaskTitle.of("test"), TaskDescription.empty());

        // When
        task.complete();

        // Then
        assertThat(task.isCompleted()).isTrue();
    }
}
```

### 18. 테스트는 독립적이어야

```java
// ❌ 테스트 간 의존
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class BadTest {
    private static Task sharedTask;

    @Test
    @Order(1)
    void createTask() {
        sharedTask = Task.create(...);
    }

    @Test
    @Order(2)
    void completeTask() {
        sharedTask.complete();  // 첫 번째 테스트에 의존
    }
}

// ✅ 독립적인 테스트
class GoodTest {
    @Test
    void createTask() {
        Task task = Task.create(...);
        assertThat(task).isNotNull();
    }

    @Test
    void completeTask() {
        Task task = Task.create(...);
        task.complete();
        assertThat(task.isCompleted()).isTrue();
    }
}
```

## 코드 구성

### 19. 패키지 구조는 기능별로

✅ **기능 중심**:
```
com.example.learning
├── domain
│   └── task              # Task 관련 모든 것
│       ├── Task.java
│       ├── TaskId.java
│       └── event
├── application
│   └── port
│       ├── in
│       │   └── CreateTaskUseCase.java
│       └── out
│           └── TaskPersistencePort.java
```

❌ **기술 중심**:
```
com.example.learning
├── entities       # 모든 엔티티
├── services       # 모든 서비스
├── repositories   # 모든 리포지토리
└── controllers    # 모든 컨트롤러
```

### 20. 의존성 방향을 명확히

```
Interfaces ──→ Application ──→ Domain
                    ↑
Infrastructure ─────┘

Domain은 어디에도 의존하지 않음!
```

## 로깅

### 21. 적절한 로그 레벨 사용

```java
@Component
public class TaskCacheAdapter {
    private static final Logger log = LoggerFactory.getLogger(TaskCacheAdapter.class);

    public Optional<Task> get(TaskId taskId) {
        log.debug("Cache lookup for task: {}", taskId);  // DEBUG

        String json = redisTemplate.opsForValue().get(key);

        if (json == null) {
            log.debug("Cache miss: {}", taskId);  // DEBUG
            return Optional.empty();
        }

        log.debug("Cache hit: {}", taskId);  // DEBUG
        return Optional.of(deserialize(json));
    }
}

@Service
public class TaskApplicationService {
    private static final Logger log = LoggerFactory.getLogger(TaskApplicationService.class);

    @Transactional
    public TaskId createTask(CreateTaskCommand command) {
        log.info("Creating task: {}", command.title());  // INFO

        try {
            Task task = Task.create(...);
            // ...
            log.info("Task created: {}", task.getId());  // INFO
            return task.getId();

        } catch (Exception e) {
            log.error("Failed to create task: {}", command, e);  // ERROR
            throw e;
        }
    }
}
```

## 다음 단계

- [07-common-pitfalls.md](./07-common-pitfalls.md) - 흔한 실수들
- [architecture.md](./architecture.md) - 전체 아키텍처 다이어그램
