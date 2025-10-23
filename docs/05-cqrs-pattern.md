# CQRS 패턴 (Command Query Responsibility Segregation)

## 개요

CQRS는 **명령(Command)과 조회(Query)의 책임을 분리**하는 아키텍처 패턴입니다.

> "데이터를 변경하는 작업과 데이터를 읽는 작업을 다른 모델로 처리한다"

## CQRS의 핵심 개념

### 기본 원칙

```
┌─────────────────────────────────────┐
│            Client                   │
└────────┬───────────────┬────────────┘
         │               │
    Command          Query
         │               │
         ▼               ▼
┌─────────────┐   ┌─────────────┐
│  Command    │   │   Query     │
│   Model     │   │   Model     │
│  (Write)    │   │   (Read)    │
└─────────────┘   └─────────────┘
         │               │
         ▼               ▼
┌─────────────┐   ┌─────────────┐
│  Write DB   │   │   Read DB   │
│  (Master)   │   │  (Replica)  │
└─────────────┘   └─────────────┘
```

### 이 프로젝트에서의 적용

## Command (명령)

**특징**:
- 시스템 상태를 **변경**
- 반환 값이 없거나 최소한 (ID 정도)
- 비즈니스 규칙 검증

### Command 인터페이스

```java
// application/port/in/CreateTaskUseCase.java
public interface CreateTaskUseCase {
    TaskId createTask(CreateTaskCommand command);
}

// application/port/in/CompleteTaskUseCase.java
public interface CompleteTaskUseCase {
    void completeTask(CompleteTaskCommand command);  // void 반환
}
```

### Command 객체

```java
// CreateTaskCommand.java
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

// CompleteTaskCommand.java
public record CompleteTaskCommand(String taskId) {
    public CompleteTaskCommand {
        if (taskId == null || taskId.isBlank()) {
            throw new IllegalArgumentException("TaskId is required");
        }
    }
}
```

### Command Handler (Application Service)

```java
@Service
@Transactional
public class TaskApplicationService implements CreateTaskUseCase, CompleteTaskUseCase {

    private final TaskPersistencePort taskPersistencePort;
    private final EventPublisherPort eventPublisherPort;

    @Override
    public TaskId createTask(CreateTaskCommand command) {
        // 1. 도메인 객체 생성
        Task task = Task.create(
            TaskTitle.of(command.title()),
            TaskDescription.of(command.description())
        );

        // 2. 영속화
        Task saved = taskPersistencePort.save(task);

        // 3. 이벤트 발행
        publishEvents(saved);

        // 4. ID만 반환
        return saved.getId();
    }

    @Override
    public void completeTask(CompleteTaskCommand command) {
        // 1. 조회
        Task task = taskPersistencePort.findById(TaskId.of(command.taskId()))
            .orElseThrow(() -> new TaskNotFoundException(...));

        // 2. 비즈니스 로직 실행
        task.complete();

        // 3. 저장
        taskPersistencePort.save(task);

        // 4. 이벤트 발행
        publishEvents(task);

        // void - 반환 값 없음
    }
}
```

## Query (조회)

**특징**:
- 시스템 상태를 **변경하지 않음**
- DTO로 데이터 반환
- 최적화된 조회 (캐싱, 인덱스 등)

### Query 인터페이스

```java
// application/port/in/GetTaskQuery.java
public interface GetTaskQuery {
    /**
     * 조회 전용 - 상태 변경 없음
     */
    TaskResponse getTask(String taskId);
}

// 확장 예시
public interface SearchTasksQuery {
    List<TaskResponse> searchTasks(SearchCriteria criteria);
    Page<TaskResponse> findTasksByStatus(TaskStatus status, Pageable pageable);
}
```

### Query 응답 DTO

```java
// application/port/in/response/TaskResponse.java
public record TaskResponse(
    String id,
    String title,
    String description,
    TaskStatus status,
    LocalDateTime createdAt,
    LocalDateTime completedAt
) {
    /**
     * 도메인 객체 → DTO 변환
     */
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

### Query Handler (Application Service)

```java
@Service
@Transactional(readOnly = true)  // 읽기 전용 트랜잭션
public class TaskApplicationService implements GetTaskQuery {

    private final TaskPersistencePort taskPersistencePort;
    private final TaskCachePort taskCachePort;

    @Override
    public TaskResponse getTask(String taskId) {
        TaskId id = TaskId.of(taskId);

        // 캐시 우선 조회 (Cache-Aside 패턴)
        Task task = taskCachePort.get(id)
            .orElseGet(() -> {
                // 캐시 미스 시 DB 조회
                Task found = taskPersistencePort.findById(id)
                    .orElseThrow(() -> new TaskNotFoundException(id));

                // 캐시에 저장
                taskCachePort.put(found);

                return found;
            });

        // 도메인 객체를 DTO로 변환하여 반환
        return TaskResponse.from(task);
    }
}
```

## CQRS의 장점

### 1. 관심사의 명확한 분리

```java
// ✅ Command: 비즈니스 규칙에 집중
public interface CreateTaskUseCase {
    TaskId createTask(CreateTaskCommand command);
}

// ✅ Query: 조회 성능에 집중
public interface GetTaskQuery {
    TaskResponse getTask(String taskId);
}
```

### 2. 독립적인 확장

```
Command Side (Write)           Query Side (Read)
├─ 트랜잭션 보장              ├─ 캐싱 최적화
├─ 비즈니스 규칙 검증         ├─ 인덱스 활용
├─ 이벤트 발행               ├─ 읽기 전용 복제본
└─ 정규화된 스키마            └─ 비정규화된 뷰
```

### 3. 조회 성능 최적화

```java
@Service
@Transactional(readOnly = true)
public class TaskQueryService implements GetTaskQuery {

    // Write DB와 별도로 Read 전용 DB 사용 가능
    private final TaskReadRepository readRepository;
    private final TaskCachePort cachePort;

    @Override
    public TaskResponse getTask(String taskId) {
        // 1차: 캐시 조회
        return cachePort.get(TaskId.of(taskId))
            .map(TaskResponse::from)
            .orElseGet(() -> {
                // 2차: Read DB 조회 (복제본)
                Task task = readRepository.findById(taskId)
                    .orElseThrow(TaskNotFoundException::new);

                // 캐시 갱신
                cachePort.put(task);

                return TaskResponse.from(task);
            });
    }
}
```

## 이 프로젝트에서의 CQRS 적용

### Command Side

```
POST /api/v1/tasks
├─ CreateTaskCommand
├─ CreateTaskUseCase
├─ TaskApplicationService.createTask()
│  ├─ Task.create()        (도메인 로직)
│  ├─ save to Write DB
│  ├─ put to Cache
│  └─ publish TaskCreatedEvent
└─ return TaskId
```

### Query Side

```
GET /api/v1/tasks/{id}
├─ GetTaskQuery
├─ TaskApplicationService.getTask()
│  ├─ get from Cache       (캐시 우선)
│  ├─ if miss: get from DB
│  └─ put to Cache
└─ return TaskResponse (DTO)
```

## 고급 CQRS: Event Sourcing과 함께

### Event Sourcing 개념

현재 상태를 저장하는 대신 **모든 변경 이벤트를 저장**:

```java
// 전통적 방식
Task {
  id: "123",
  title: "작업",
  status: "COMPLETED",
  completedAt: "2024-10-21T10:00:00"
}

// Event Sourcing 방식
Events:
1. TaskCreatedEvent(id: "123", title: "작업", createdAt: "...")
2. TaskStartedEvent(id: "123", startedAt: "...")
3. TaskCompletedEvent(id: "123", completedAt: "...")

→ 이벤트를 재생하면 현재 상태를 복원
```

### Event Sourcing 구현 예시

```java
public class Task extends AggregateRoot<TaskId> {
    private TaskTitle title;
    private TaskStatus status;
    private LocalDateTime createdAt;

    /**
     * 이벤트로부터 상태 복원
     */
    public static Task fromEvents(List<DomainEvent> events) {
        Task task = new Task();
        for (DomainEvent event : events) {
            task.apply(event);
        }
        return task;
    }

    /**
     * 이벤트 적용
     */
    private void apply(DomainEvent event) {
        switch (event) {
            case TaskCreatedEvent e -> {
                this.id = e.taskId();
                this.title = e.title();
                this.status = TaskStatus.PENDING;
                this.createdAt = e.occurredOn();
            }
            case TaskCompletedEvent e -> {
                this.status = TaskStatus.COMPLETED;
                this.completedAt = e.occurredOn();
            }
            // ... 다른 이벤트들
        }
    }
}
```

## CQRS 패턴의 복잡도 레벨

### Level 0: 단순 분리 (이 프로젝트)

```java
// Command
public interface CreateTaskUseCase {
    TaskId createTask(CreateTaskCommand command);
}

// Query
public interface GetTaskQuery {
    TaskResponse getTask(String taskId);
}

// 같은 DB, 같은 모델
```

### Level 1: 읽기 모델 최적화

```java
// Write Model: 정규화된 도메인 모델
public class Task extends AggregateRoot<TaskId> { ... }

// Read Model: 비정규화된 뷰
@Table(name = "task_read_view")
public class TaskReadModel {
    private String id;
    private String title;
    private String assigneeName;  // JOIN 결과 포함
    private int commentCount;     // 집계 데이터 포함
}
```

### Level 2: 분리된 데이터베이스

```
Write Side              Read Side
┌──────────┐           ┌──────────┐
│ Write DB │──Event──>│ Read DB  │
│ (Master) │           │(Replica) │
└──────────┘           └──────────┘
```

### Level 3: Event Sourcing

```
┌─────────────┐
│ Event Store │ (모든 이벤트 저장)
└──────┬──────┘
       │
       ├──> Write Model (현재 상태 복원)
       └──> Read Model (프로젝션 생성)
```

## CQRS 적용 시 고려사항

### ✅ CQRS가 적합한 경우

1. **읽기/쓰기 비율이 극단적**
   - 예: 읽기 90%, 쓰기 10%

2. **복잡한 비즈니스 로직**
   - Command Side에서 정교한 검증 필요

3. **성능 요구사항이 다름**
   - Write: 트랜잭션 보장
   - Read: 빠른 응답 속도

4. **확장 전략이 다름**
   - Write: 수직 확장
   - Read: 수평 확장 (복제본 추가)

### ❌ CQRS가 과한 경우

1. **단순 CRUD**
   ```java
   // 이런 경우는 CQRS 불필요
   public interface UserService {
       User create(User user);
       User findById(Long id);
       void update(User user);
       void delete(Long id);
   }
   ```

2. **작은 규모의 애플리케이션**
   - 복잡도 증가 대비 이점 미미

3. **팀의 학습 곡선**
   - CQRS 개념 이해 필요

## 실전 팁

### 1. Command는 의도를 명확히 표현

```java
// ❌ 나쁜 예: 일반적인 이름
public interface UpdateTaskUseCase {
    void update(UpdateTaskCommand command);
}

// ✅ 좋은 예: 구체적인 의도
public interface CompleteTaskUseCase {
    void completeTask(CompleteTaskCommand command);
}

public interface AssignTaskUseCase {
    void assignTask(AssignTaskCommand command);
}
```

### 2. Query는 DTO로 반환

```java
// ❌ 나쁜 예: 도메인 객체 노출
public interface GetTaskQuery {
    Task getTask(String taskId);  // 도메인 객체 반환
}

// ✅ 좋은 예: DTO 반환
public interface GetTaskQuery {
    TaskResponse getTask(String taskId);  // DTO 반환
}
```

### 3. Command와 Query 분리

```java
// ✅ 좋은 예: 명확한 분리
@Service
public class TaskCommandService implements CreateTaskUseCase, CompleteTaskUseCase {
    // Command만 처리
}

@Service
public class TaskQueryService implements GetTaskQuery, SearchTasksQuery {
    // Query만 처리
}
```

## 다음 단계

- [06-best-practices.md](./06-best-practices.md) - 베스트 프랙티스
- [07-common-pitfalls.md](./07-common-pitfalls.md) - 흔한 실수들
