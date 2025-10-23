# Hexagonal DDD Learning

Spring Boot 3, Java 21 기반으로 헥사고날 아키텍처와 도메인 주도 설계를 학습하기 위한 완전한 실습 프로젝트입니다.

## 🎯 프로젝트 목표

- ✅ **헥사고날 아키텍처** (Ports & Adapters) 완전 이해
- ✅ **도메인 주도 설계** (DDD) 전술적 패턴 학습
- ✅ **CQRS 패턴** 실전 적용
- ✅ **실무 수준의 코드** 구현 및 테스트
- ✅ **포트폴리오용** 완성도 높은 프로젝트

## 🏗️ 아키텍처 개요

```
┌────────────────────────────────────────────────────────┐
│                  Interfaces Layer                      │
│         (REST API, Controllers, DTOs)                  │
└────────────────┬───────────────────────────────────────┘
                 │ Inbound Ports
┌────────────────▼───────────────────────────────────────┐
│                Application Layer                       │
│     (Use Cases, Commands/Queries, Services)            │
└────────────────┬───────────────────────────────────────┘
                 │ Outbound Ports
┌────────────────▼───────────────────────────────────────┐
│                  Domain Layer                          │
│  (Entities, Value Objects, Aggregates, Events)         │
└────────────────────────────────────────────────────────┘
                 ▲
┌────────────────┴───────────────────────────────────────┐
│              Infrastructure Layer                      │
│    (JPA, Redis, Event Publisher, Adapters)             │
└────────────────────────────────────────────────────────┘
```

## 📁 프로젝트 구조

```
hexagonal-ddd-learning/
├── src/
│   ├── main/
│   │   ├── java/com/example/learning/
│   │   │   ├── domain/                # 도메인 레이어
│   │   │   │   ├── common/
│   │   │   │   │   ├── AggregateRoot.java
│   │   │   │   │   └── DomainEvent.java
│   │   │   │   └── task/
│   │   │   │       ├── Task.java               # Aggregate Root
│   │   │   │       ├── TaskId.java             # Value Object
│   │   │   │       ├── TaskTitle.java          # Value Object
│   │   │   │       ├── TaskDescription.java    # Value Object
│   │   │   │       ├── TaskStatus.java         # Enum
│   │   │   │       └── event/
│   │   │   │           ├── TaskCreatedEvent.java
│   │   │   │           ├── TaskStartedEvent.java
│   │   │   │           └── TaskCompletedEvent.java
│   │   │   │
│   │   │   ├── application/           # 애플리케이션 레이어
│   │   │   │   ├── port/
│   │   │   │   │   ├── in/            # Inbound Ports (Use Cases)
│   │   │   │   │   │   ├── CreateTaskUseCase.java
│   │   │   │   │   │   ├── CreateTaskCommand.java
│   │   │   │   │   │   ├── CompleteTaskUseCase.java
│   │   │   │   │   │   ├── GetTaskQuery.java
│   │   │   │   │   │   └── response/
│   │   │   │   │   │       └── TaskResponse.java
│   │   │   │   │   └── out/           # Outbound Ports
│   │   │   │   │       ├── TaskPersistencePort.java
│   │   │   │   │       ├── TaskCachePort.java
│   │   │   │   │       └── EventPublisherPort.java
│   │   │   │   └── service/
│   │   │   │       ├── TaskApplicationService.java
│   │   │   │       └── TaskNotFoundException.java
│   │   │   │
│   │   │   ├── infrastructure/        # 인프라 레이어
│   │   │   │   ├── persistence/
│   │   │   │   │   ├── jpa/
│   │   │   │   │   │   ├── TaskJpaEntity.java
│   │   │   │   │   │   └── TaskJpaRepository.java
│   │   │   │   │   └── TaskPersistenceAdapter.java
│   │   │   │   ├── cache/
│   │   │   │   │   ├── TaskCacheAdapter.java
│   │   │   │   │   └── TaskCacheData.java
│   │   │   │   └── event/
│   │   │   │       ├── SpringEventPublisherAdapter.java
│   │   │   │       └── TaskEventListener.java
│   │   │   │
│   │   │   ├── interfaces/            # 인터페이스 레이어
│   │   │   │   └── rest/
│   │   │   │       ├── TaskController.java
│   │   │   │       ├── GlobalExceptionHandler.java
│   │   │   │       └── dto/
│   │   │   │           ├── CreateTaskRequest.java
│   │   │   │           └── TaskApiResponse.java
│   │   │   │
│   │   │   ├── config/                # 설정
│   │   │   │   ├── RedisConfig.java
│   │   │   │   ├── AsyncConfig.java
│   │   │   │   └── JpaConfig.java
│   │   │   │
│   │   │   └── Application.java       # 메인 클래스
│   │   │
│   │   └── resources/
│   │       └── application.yml
│   │
│   └── test/                          # 테스트
│       └── java/com/example/learning/
│           ├── domain/
│           │   └── task/
│           │       └── TaskTest.java               # 도메인 단위 테스트
│           ├── application/
│           │   └── service/
│           │       └── TaskApplicationServiceTest.java  # 서비스 테스트
│           └── interfaces/
│               └── rest/
│                   └── TaskControllerTest.java     # API 테스트
│
├── docs/                              # 학습 자료
│   ├── 01-hexagonal-architecture.md   # 헥사고날 아키텍처 상세 설명
│   ├── 02-domain-driven-design.md     # DDD 핵심 개념
│   ├── 03-implementation-guide.md     # 구현 가이드
│   ├── 04-testing-strategy.md         # 테스트 전략
│   ├── 05-cqrs-pattern.md             # CQRS 패턴
│   ├── 06-best-practices.md           # 베스트 프랙티스
│   ├── 07-quick-start.md              # 빠른 시작 가이드
│   └── architecture.md                # 전체 아키텍처
│
├── build.gradle                       # Gradle 빌드 설정
├── settings.gradle
└── README.md
```

## 🚀 빠른 시작

### 1. 사전 준비

- Java 21+
- Gradle 8.x
- Redis (Docker 사용 권장)

### 2. Redis 시작

```bash
# Docker 사용
docker run -d --name redis-learning -p 6379:6379 redis:7-alpine
```

### 3. 애플리케이션 실행

```bash
# 빌드
./gradlew build

# 실행
./gradlew bootRun
```

### 4. API 테스트

#### 작업 생성
```bash
curl -X POST http://localhost:8080/api/v1/tasks \
  -H "Content-Type: application/json" \
  -d '{
    "title": "헥사고날 아키텍처 학습",
    "description": "DDD와 함께 완전히 이해하기"
  }'
```

#### 작업 조회
```bash
curl http://localhost:8080/api/v1/tasks/{taskId}
```

#### 작업 완료
```bash
curl -X POST http://localhost:8080/api/v1/tasks/{taskId}/complete
```

자세한 내용은 **[빠른 시작 가이드](./docs/07-quick-start.md)** 참고

## 📚 학습 자료

### 단계별 학습 가이드

1. **[헥사고날 아키텍처](./docs/01-hexagonal-architecture.md)**
   - 포트-어댑터 아키텍처 이해
   - 의존성 역전 원칙 (DIP)
   - 레이어별 책임

2. **[도메인 주도 설계 (DDD)](./docs/02-domain-driven-design.md)**
   - Aggregate, Entity, Value Object
   - 도메인 이벤트
   - 불변식 보호

3. **[구현 가이드](./docs/03-implementation-guide.md)**
   - 실제 코드 구현 방법
   - 데이터 흐름
   - 설정 파일

4. **[테스트 전략](./docs/04-testing-strategy.md)**
   - 단위/통합/E2E 테스트
   - 테스트 피라미드
   - Mock 사용법

5. **[CQRS 패턴](./docs/05-cqrs-pattern.md)**
   - Command/Query 분리
   - 캐싱 전략
   - Event Sourcing

6. **[베스트 프랙티스](./docs/06-best-practices.md)**
   - 코드 작성 원칙
   - 안티패턴 회피
   - 실전 팁

## 🎓 핵심 학습 포인트

### 도메인 레이어

```java
// Value Object: 불변성과 자가 검증
public class TaskTitle {
    private final String value;

    private TaskTitle(String value) {
        validate(value);  // 생성 시 검증
        this.value = value;
    }

    public static TaskTitle of(String value) {
        return new TaskTitle(value);
    }
}

// Aggregate Root: 비즈니스 로직과 불변식 보호
public class Task extends AggregateRoot<TaskId> {
    public void complete() {
        if (status.isCompleted()) {
            throw new IllegalStateException("Already completed");
        }
        this.status = TaskStatus.COMPLETED;
        registerEvent(new TaskCompletedEvent(this.id, LocalDateTime.now()));
    }
}
```

### 애플리케이션 레이어

```java
// Use Case 인터페이스 (Inbound Port)
public interface CreateTaskUseCase {
    TaskId createTask(CreateTaskCommand command);
}

// Outbound Port
public interface TaskPersistencePort {
    Task save(Task task);
    Optional<Task> findById(TaskId taskId);
}

// Application Service: 오케스트레이션
@Service
@Transactional
public class TaskApplicationService implements CreateTaskUseCase {
    public TaskId createTask(CreateTaskCommand command) {
        Task task = Task.create(TaskTitle.of(command.title()), ...);
        Task saved = taskPersistencePort.save(task);
        publishEvents(saved);
        return saved.getId();
    }
}
```

### Infrastructure 레이어

```java
// Adapter 패턴: Port 구현
@Component
public class TaskPersistenceAdapter implements TaskPersistencePort {
    public Task save(Task task) {
        TaskJpaEntity entity = TaskJpaEntity.from(task);
        TaskJpaEntity saved = jpaRepository.save(entity);
        return saved.toDomain();
    }
}
```

## 🧪 테스트

```bash
# 전체 테스트 실행
./gradlew test

# 특정 테스트만
./gradlew test --tests TaskTest

# 커버리지 리포트
./gradlew test jacocoTestReport
```

**테스트 커버리지 목표**:
- Domain Layer: 95%+
- Application Layer: 85%+
- Infrastructure: 70%+

## 🛠️ 기술 스택

- **Java**: 21
- **Spring Boot**: 3.2.5
- **Database**: H2 (in-memory)
- **Cache**: Redis
- **Testing**: JUnit 5, Mockito, AssertJ
- **Build**: Gradle

## 📖 주요 개념

### 헥사고날 아키텍처 (Hexagonal Architecture)

도메인 로직을 외부 세계로부터 격리하여 테스트 가능하고 유지보수하기 쉬운 시스템 구축

**핵심 원칙**:
- ✅ Domain은 어디에도 의존하지 않음
- ✅ Application은 Domain만 의존
- ✅ Infrastructure는 Application Port 구현
- ✅ Interfaces는 Application Port 호출

### DDD 전술적 패턴

- **Value Object**: 불변 객체, 값으로 비교
- **Entity**: 식별자로 비교, 생명주기 존재
- **Aggregate**: 일관성 경계, 트랜잭션 단위
- **Domain Event**: 중요한 비즈니스 사건

### CQRS 패턴

Command(쓰기)와 Query(읽기)의 책임 분리로 성능 최적화와 확장성 확보

## 🎯 실습 과제

### 기본 과제
1. Task 수정 기능 추가
2. Task 목록 조회 추가
3. Task 삭제 기능 추가

### 심화 과제
1. Task 상태 전환 추가 (PENDING → IN_PROGRESS)
2. Task 우선순위 기능
3. Task 검색 및 페이징

## 📞 문제 해결

문제가 발생하면:
1. [빠른 시작 가이드](./docs/07-quick-start.md) 확인
2. 로그 확인 (`application.yml`에서 DEBUG 레벨 설정)
3. 테스트 실행으로 검증

## 🙏 학습 후 다음 단계

1. ✅ 실제 프로젝트에 적용
2. ✅ 다른 도메인으로 확장 (User, Order 등)
3. ✅ 메시징 시스템 추가 (Kafka, RabbitMQ)
4. ✅ Event Sourcing 도입

## 📝 라이센스

이 프로젝트는 학습 목적으로 자유롭게 사용 가능합니다.

## 🤝 기여

이슈나 개선 제안은 언제든지 환영합니다!

---

**Happy Learning! 🚀**
