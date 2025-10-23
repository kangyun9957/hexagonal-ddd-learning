# Domain-Driven Design (DDD) 핵심 개념

## 개요

DDD는 Eric Evans가 제안한 소프트웨어 개발 접근법으로, **복잡한 도메인을 다루는 방법**에 집중합니다.

> "소프트웨어의 핵심은 사용자를 위해 도메인 관련 문제를 해결하는 능력이다"

## 전술적 패턴 (Tactical Patterns)

### 1. Value Object (값 객체)

**특징**:
- 불변(Immutable)
- 식별자가 없음
- 값으로 비교 (동등성)

**이 프로젝트 예시**:

```java
// domain/task/TaskTitle.java
public class TaskTitle implements Serializable {
    private static final int MAX_LENGTH = 200;
    private final String value;

    private TaskTitle(String value) {
        validate(value);  // 생성 시 자가 검증
        this.value = value.trim();
    }

    public static TaskTitle of(String value) {
        return new TaskTitle(value);
    }

    private void validate(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Title cannot be null or empty");
        }
        if (value.trim().length() > MAX_LENGTH) {
            throw new IllegalArgumentException("Title too long");
        }
    }

    // equals/hashCode는 value로 비교
}
```

**왜 Value Object를 사용하는가?**

❌ **안 좋은 예** (Primitive Obsession):
```java
public class Task {
    private String title;  // 검증 로직 없음, 의미 불명확

    public void setTitle(String title) {
        this.title = title;  // 어떤 값이든 들어갈 수 있음
    }
}

// 호출 측
task.setTitle("");  // 빈 문자열도 가능?
task.setTitle("a".repeat(10000));  // 길이 제한 없음
```

✅ **좋은 예** (Value Object):
```java
public class Task {
    private TaskTitle title;  // 의미 명확, 항상 유효한 값

    public void changeTitle(TaskTitle newTitle) {
        if (isCompleted()) {
            throw new IllegalStateException("Cannot modify completed task");
        }
        this.title = newTitle;  // TaskTitle은 이미 검증됨
    }
}

// 호출 측
TaskTitle title = TaskTitle.of("유효한 제목");  // 생성 시점에 검증
task.changeTitle(title);
```

**Value Object의 장점**:
1. **자가 검증**: 생성 시점에 유효성 보장
2. **의미 전달**: `String`보다 `TaskTitle`이 의도가 명확
3. **불변성**: 생성 후 변경 불가로 안전성 보장
4. **응집도**: 관련 로직이 한 곳에 모임

### 2. Entity (엔티티)

**특징**:
- 식별자가 있음
- 생명주기가 있음
- 식별자로 비교

```java
// domain/common/AggregateRoot.java
public abstract class AggregateRoot<ID> {
    protected ID id;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        AggregateRoot<?> that = (AggregateRoot<?>) o;
        return id != null && id.equals(that.id);  // ID로 비교
    }
}
```

**Entity vs Value Object**:

| 특성 | Entity | Value Object |
|------|--------|--------------|
| 식별자 | ✅ 있음 | ❌ 없음 |
| 비교 기준 | ID | 값 (모든 필드) |
| 가변성 | 가변 가능 | 불변 |
| 예시 | Task, User | TaskTitle, Money, Email |

### 3. Aggregate (애그리거트)

**정의**: 관련 객체들을 하나의 단위로 묶은 것

**핵심 규칙**:
1. **Aggregate Root**를 통해서만 접근
2. **트랜잭션 경계** = Aggregate 경계
3. **일관성 보장**은 Aggregate 내부에서만

```java
// domain/task/Task.java
public class Task extends AggregateRoot<TaskId> {
    private TaskTitle title;
    private TaskDescription description;
    private TaskStatus status;

    // ✅ 좋은 예: Aggregate Root를 통한 변경
    public void complete() {
        // 불변식(invariant) 검증
        if (status.isCompleted()) {
            throw new IllegalStateException("Already completed");
        }

        // 상태 변경
        this.status = TaskStatus.COMPLETED;
        this.completedAt = LocalDateTime.now();

        // 도메인 이벤트 발행
        registerEvent(new TaskCompletedEvent(this.id, this.completedAt));
    }
}
```

❌ **안티패턴**: Aggregate 외부에서 내부 상태 직접 변경
```java
// 나쁜 예
Task task = repository.findById(taskId);
task.status = TaskStatus.COMPLETED;  // 직접 변경 (불변식 우회)
task.completedAt = LocalDateTime.now();
repository.save(task);
```

✅ **올바른 방법**: Aggregate Root의 메서드 사용
```java
// 좋은 예
Task task = repository.findById(taskId);
task.complete();  // 메서드를 통한 변경 (불변식 보장)
repository.save(task);
```

### 4. Domain Event (도메인 이벤트)

**특징**:
- 과거형 명명 (TaskCreated, TaskCompleted)
- 불변 객체
- 도메인 내 중요한 사건 표현

```java
// domain/task/event/TaskCompletedEvent.java
public record TaskCompletedEvent(
    TaskId taskId,
    LocalDateTime occurredOn
) implements DomainEvent {
    // Record는 자동으로 불변
}
```

**사용 예**:
```java
// Task.java - 이벤트 발행
public void complete() {
    this.status = TaskStatus.COMPLETED;
    this.completedAt = LocalDateTime.now();

    // 도메인 이벤트 등록
    registerEvent(new TaskCompletedEvent(this.id, this.completedAt));
}

// TaskEventListener.java - 이벤트 처리
@EventListener
public void handleTaskCompleted(TaskCompletedEvent event) {
    // 사이드 이펙트 처리
    // - 알림 발송
    // - 통계 업데이트
    // - 다른 Aggregate 트리거
}
```

**도메인 이벤트의 장점**:
1. **느슨한 결합**: Aggregate 간 직접 의존 제거
2. **감사 로그**: 이벤트 저장으로 이력 추적
3. **확장성**: 새로운 기능을 이벤트 리스너로 추가

## DDD의 계층 구조

```
┌─────────────────────────────────────┐
│  Interfaces (User Interface)        │
│  - REST Controller                  │
│  - DTO, Request/Response            │
└─────────────┬───────────────────────┘
              │
┌─────────────▼───────────────────────┐
│  Application (Application Services) │
│  - Use Cases                        │
│  - Transaction Management           │
│  - Port Definitions                 │
└─────────────┬───────────────────────┘
              │
┌─────────────▼───────────────────────┐
│  Domain (Business Logic)            │
│  - Entities, Value Objects          │
│  - Aggregates                       │
│  - Domain Events                    │
│  - Business Rules                   │
└─────────────────────────────────────┘
              ▲
┌─────────────┴───────────────────────┐
│  Infrastructure                     │
│  - DB, Redis, Messaging             │
│  - Port Implementations             │
└─────────────────────────────────────┘
```

## 각 레이어의 책임

### Domain Layer (도메인 레이어)

**책임**:
- 비즈니스 규칙 구현
- 불변식(Invariant) 보호
- 도메인 이벤트 발행

**금지사항**:
- ❌ 외부 기술 의존 (Spring, JPA 등)
- ❌ 트랜잭션 관리
- ❌ 영속성 관련 코드

**예시**:
```java
public class Task extends AggregateRoot<TaskId> {
    // ✅ 비즈니스 규칙
    public void complete() {
        if (!status.canTransitionTo(TaskStatus.COMPLETED)) {
            throw new IllegalStateException("Invalid state transition");
        }
        this.status = TaskStatus.COMPLETED;
        registerEvent(new TaskCompletedEvent(this.id, LocalDateTime.now()));
    }

    // ❌ 이런 코드는 도메인에 있으면 안 됨
    // @Transactional  // Spring 의존
    // public void saveToDatabase() { ... }  // 영속성 관심사
}
```

### Application Layer (애플리케이션 레이어)

**책임**:
- Use Case 구현 (비즈니스 흐름)
- 트랜잭션 관리
- 도메인 객체 조율 (Orchestration)

**금지사항**:
- ❌ 비즈니스 규칙 구현 (도메인으로 위임)
- ❌ UI 관심사
- ❌ 직접적인 인프라 의존

```java
@Service
@Transactional
public class TaskApplicationService implements CreateTaskUseCase {

    @Override
    public TaskId createTask(CreateTaskCommand command) {
        // 1. Command → Value Object 변환
        TaskTitle title = TaskTitle.of(command.title());

        // 2. 도메인 객체 생성 (비즈니스 로직은 도메인이 담당)
        Task task = Task.create(title, description);

        // 3. 저장 (Port를 통한 추상화)
        Task saved = taskPersistencePort.save(task);

        // 4. 이벤트 발행
        publishEvents(saved);

        return saved.getId();
    }
}
```

### Infrastructure Layer (인프라 레이어)

**책임**:
- Port 구현 (Adapter)
- 기술적 세부사항 처리
- 도메인 ↔ 영속성 모델 변환

```java
@Component
public class TaskPersistenceAdapter implements TaskPersistencePort {
    private final TaskJpaRepository jpaRepository;

    @Override
    public Task save(Task task) {
        // 도메인 → JPA 엔티티 변환
        TaskJpaEntity entity = TaskJpaEntity.from(task);

        // JPA를 사용한 저장
        TaskJpaEntity saved = jpaRepository.save(entity);

        // JPA 엔티티 → 도메인 변환
        return saved.toDomain();
    }
}
```

## 불변식 (Invariants) 보호

**불변식**: 항상 참이어야 하는 비즈니스 규칙

### 예시: Task의 불변식

```java
public class Task {
    // 불변식 1: 완료된 작업은 다시 완료할 수 없다
    public void complete() {
        if (status.isCompleted()) {
            throw new IllegalStateException("Already completed");
        }
        // ...
    }

    // 불변식 2: 완료된 작업은 수정할 수 없다
    public void changeTitle(TaskTitle newTitle) {
        if (status.isCompleted()) {
            throw new IllegalStateException("Cannot modify completed task");
        }
        this.title = newTitle;
    }

    // 불변식 3: 유효하지 않은 상태 전환은 불가
    public void start() {
        if (!status.canTransitionTo(TaskStatus.IN_PROGRESS)) {
            throw new IllegalStateException("Invalid state transition");
        }
        this.status = TaskStatus.IN_PROGRESS;
    }
}
```

## 도메인 모델 패턴 vs 빈약한 도메인 모델

### ❌ 빈약한 도메인 모델 (Anemic Domain Model)

```java
// 단순 데이터 홀더
public class Task {
    private String id;
    private String title;
    private TaskStatus status;

    // Getter/Setter만 있음
    public void setStatus(TaskStatus status) {
        this.status = status;
    }
}

// 비즈니스 로직이 서비스에 존재
@Service
public class TaskService {
    public void completeTask(String taskId) {
        Task task = repository.findById(taskId);
        if (task.getStatus() == TaskStatus.COMPLETED) {
            throw new IllegalStateException("Already completed");
        }
        task.setStatus(TaskStatus.COMPLETED);
        task.setCompletedAt(LocalDateTime.now());
        repository.save(task);
    }
}
```

**문제점**:
- 비즈니스 로직이 여러 곳에 흩어짐
- 도메인 객체가 단순 데이터 컨테이너
- 불변식 보호 어려움

### ✅ 풍부한 도메인 모델 (Rich Domain Model)

```java
// 비즈니스 로직을 포함한 도메인 객체
public class Task {
    private TaskId id;
    private TaskTitle title;
    private TaskStatus status;

    // 비즈니스 로직
    public void complete() {
        if (status.isCompleted()) {
            throw new IllegalStateException("Already completed");
        }
        this.status = TaskStatus.COMPLETED;
        this.completedAt = LocalDateTime.now();
        registerEvent(new TaskCompletedEvent(this.id, this.completedAt));
    }
}

// 서비스는 오케스트레이션만
@Service
public class TaskApplicationService {
    public void completeTask(CompleteTaskCommand command) {
        Task task = taskPersistencePort.findById(command.taskId());
        task.complete();  // 도메인 객체에 위임
        taskPersistencePort.save(task);
    }
}
```

## 실전 팁

### 1. Value Object는 적극적으로 사용하라

```java
// ❌ Primitive Obsession
public class Task {
    private String title;
    private String assigneeEmail;
}

// ✅ Value Objects
public class Task {
    private TaskTitle title;
    private Email assigneeEmail;
}
```

### 2. Aggregate는 작게 유지하라

```java
// ❌ 너무 큰 Aggregate
public class Project {
    private List<Task> tasks;  // 수백 개의 Task
    private List<Member> members;
    private List<Comment> comments;
    // ... 너무 많은 것을 포함
}

// ✅ 작은 Aggregate
public class Task {
    private TaskId id;
    private TaskTitle title;
    // Task에 필요한 것만
}
```

### 3. 도메인 이벤트로 Aggregate 간 통신하라

```java
// ❌ 직접 의존
public class Task {
    public void complete() {
        this.status = TaskStatus.COMPLETED;
        notificationService.sendEmail(...);  // 직접 호출
    }
}

// ✅ 이벤트 발행
public class Task {
    public void complete() {
        this.status = TaskStatus.COMPLETED;
        registerEvent(new TaskCompletedEvent(...));
    }
}

@EventListener
public class NotificationListener {
    public void handle(TaskCompletedEvent event) {
        notificationService.sendEmail(...);
    }
}
```

## 다음 단계

- [03-implementation-guide.md](./03-implementation-guide.md) - 실제 구현 가이드
- [04-testing-strategy.md](./04-testing-strategy.md) - 테스트 전략
- [05-cqrs-pattern.md](./05-cqrs-pattern.md) - CQRS 패턴
