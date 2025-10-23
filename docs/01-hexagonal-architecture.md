# 헥사고날 아키텍처 (Hexagonal Architecture)

## 개요

헥사고날 아키텍처는 **포트-어댑터 아키텍처(Ports and Adapters)** 라고도 불리며, Alistair Cockburn이 제안한 소프트웨어 설계 패턴입니다.

### 핵심 개념

> "도메인 로직을 외부 세계로부터 격리하여 테스트 가능하고 유지보수하기 쉬운 시스템을 만든다"

## 왜 헥사고날 아키텍처인가?

### 전통적인 계층형 아키텍처의 문제점

```
┌─────────────────┐
│   Presentation  │  (UI Layer)
├─────────────────┤
│    Business     │  (Business Logic)
├─────────────────┤
│   Persistence   │  (Database)
└─────────────────┘
```

**문제점:**
1. **단방향 의존성**: 상위 레이어가 하위 레이어에 의존 (Business → Persistence)
2. **데이터베이스 중심 설계**: 비즈니스 로직이 DB 기술에 종속
3. **테스트 어려움**: DB 없이는 비즈니스 로직 테스트 불가
4. **변경의 어려움**: DB 기술 변경 시 비즈니스 로직까지 영향

### 헥사고날 아키텍처의 해결

```
          ┌─────────────────────┐
          │    Adapter (Web)    │
          └──────────┬──────────┘
                     │ Inbound Port
          ┌──────────▼──────────┐
          │                     │
          │   Application       │
          │   (Use Cases)       │
          │                     │
          └──────────┬──────────┘
                     │ Outbound Port
          ┌──────────▼──────────┐
          │  Adapter (DB/Redis) │
          └─────────────────────┘
```

## 주요 구성 요소

### 1. 도메인 (Domain / Core)

**위치**: 중심부 (육각형의 중앙)

**책임**:
- 비즈니스 규칙과 로직
- 엔티티, 값 객체, 도메인 서비스
- 외부 의존성 **제로**

**예시 (이 프로젝트)**:
```java
// domain/task/Task.java
public class Task extends AggregateRoot<TaskId> {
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

### 2. 포트 (Ports)

**Inbound Port (입력 포트)**:
- 애플리케이션으로 **들어오는** 진입점
- Use Case 인터페이스
- "애플리케이션이 제공하는 기능"

```java
// application/port/in/CreateTaskUseCase.java
public interface CreateTaskUseCase {
    TaskId createTask(CreateTaskCommand command);
}
```

**Outbound Port (출력 포트)**:
- 애플리케이션에서 **나가는** 의존성
- 외부 시스템에 대한 인터페이스
- "애플리케이션이 필요로 하는 것"

```java
// application/port/out/TaskPersistencePort.java
public interface TaskPersistencePort {
    Task save(Task task);
    Optional<Task> findById(TaskId taskId);
}
```

### 3. 어댑터 (Adapters)

**Inbound Adapter (입력 어댑터)**:
- 외부에서 오는 요청을 포트에 맞게 변환
- 예: REST Controller, CLI, 메시징 컨슈머

```java
// interfaces/rest/TaskController.java
@RestController
public class TaskController {
    private final CreateTaskUseCase createTaskUseCase;

    @PostMapping("/tasks")
    public ResponseEntity<?> createTask(@RequestBody CreateTaskRequest request) {
        CreateTaskCommand command = new CreateTaskCommand(...);
        TaskId taskId = createTaskUseCase.createTask(command);
        return ResponseEntity.created(...).build();
    }
}
```

**Outbound Adapter (출력 어댑터)**:
- 포트 인터페이스를 실제 기술로 구현
- 예: JPA Repository, Redis Client, HTTP Client

```java
// infrastructure/persistence/TaskPersistenceAdapter.java
@Component
public class TaskPersistenceAdapter implements TaskPersistencePort {
    private final TaskJpaRepository jpaRepository;

    @Override
    public Task save(Task task) {
        TaskJpaEntity entity = TaskJpaEntity.from(task);
        TaskJpaEntity saved = jpaRepository.save(entity);
        return saved.toDomain();
    }
}
```

## 의존성 규칙

### Dependency Inversion Principle (DIP)

```
┌─────────────────────────────────────┐
│         Interfaces (Adapter)        │
│      ↓ depends on                   │
├─────────────────────────────────────┤
│         Application (Ports)         │
│      ↓ depends on                   │
├─────────────────────────────────────┤
│         Domain (Core)               │
│      (의존성 없음)                    │
└─────────────────────────────────────┘

Infrastructure → Application → Domain
```

**핵심 원칙**:
1. **도메인은 아무것도 의존하지 않는다**
2. **애플리케이션은 도메인만 의존한다**
3. **인프라는 애플리케이션 포트를 구현한다**
4. **인터페이스는 애플리케이션 포트를 호출한다**

## 이 프로젝트의 패키지 구조

```
com.example.learning
├── domain                    # 도메인 레이어 (의존성 없음)
│   ├── common
│   │   ├── AggregateRoot.java
│   │   └── DomainEvent.java
│   └── task
│       ├── Task.java         # Aggregate Root
│       ├── TaskId.java       # Value Object
│       ├── TaskTitle.java    # Value Object
│       ├── TaskStatus.java   # Enum
│       └── event
│           ├── TaskCreatedEvent.java
│           └── TaskCompletedEvent.java
│
├── application               # 애플리케이션 레이어
│   ├── port
│   │   ├── in                # Inbound Ports
│   │   │   ├── CreateTaskUseCase.java
│   │   │   ├── CreateTaskCommand.java
│   │   │   └── GetTaskQuery.java
│   │   └── out               # Outbound Ports
│   │       ├── TaskPersistencePort.java
│   │       ├── TaskCachePort.java
│   │       └── EventPublisherPort.java
│   └── service
│       └── TaskApplicationService.java
│
├── infrastructure            # 인프라 레이어 (Outbound Adapters)
│   ├── persistence
│   │   ├── jpa
│   │   │   ├── TaskJpaEntity.java
│   │   │   └── TaskJpaRepository.java
│   │   └── TaskPersistenceAdapter.java
│   ├── cache
│   │   └── TaskCacheAdapter.java
│   └── event
│       └── SpringEventPublisherAdapter.java
│
└── interfaces                # 인터페이스 레이어 (Inbound Adapters)
    └── rest
        ├── TaskController.java
        ├── dto
        │   └── CreateTaskRequest.java
        └── GlobalExceptionHandler.java
```

## 헥사고날 아키텍처의 장점

### 1. 테스트 용이성
```java
// 도메인 테스트: 외부 의존성 없이 순수 Java 테스트
@Test
void completeTask() {
    Task task = Task.create(TaskTitle.of("test"), TaskDescription.empty());
    task.complete();
    assertThat(task.isCompleted()).isTrue();
}
```

### 2. 기술 독립성
- DB를 H2 → PostgreSQL → MongoDB로 변경해도 도메인 로직 불변
- REST → gRPC → GraphQL로 변경해도 애플리케이션 로직 불변

### 3. 유지보수성
- 도메인 로직이 중앙에 명확히 위치
- 변경 영향 범위가 명확함

### 4. 비즈니스 로직 집중
- 기술 세부사항이 아닌 비즈니스 규칙에 집중

## 실제 적용 시 고려사항

### 언제 사용하는가?
✅ **적합한 경우**:
- 복잡한 비즈니스 로직이 있는 시스템
- 장기간 유지보수해야 하는 시스템
- 여러 인터페이스(Web, CLI, API)를 제공하는 시스템
- 테스트 가능성이 중요한 시스템

❌ **과한 경우**:
- 단순 CRUD 애플리케이션
- 프로토타입이나 일회성 프로젝트
- 팀의 학습 곡선을 고려하지 않은 경우

### 주의사항

1. **과도한 추상화 경계**: 너무 많은 레이어는 복잡도를 증가시킴
2. **보일러플레이트**: DTO 변환 코드 등이 많아질 수 있음
3. **학습 곡선**: 팀원들이 개념을 이해하는데 시간 필요

## 다음 단계

- [02-domain-driven-design.md](./02-domain-driven-design.md) - DDD 핵심 개념
- [03-implementation-guide.md](./03-implementation-guide.md) - 실제 구현 가이드
- [04-testing-strategy.md](./04-testing-strategy.md) - 테스트 전략
