# 빠른 시작 가이드 (Quick Start)

## 사전 준비

### 필요한 도구
- ✅ Java 21+
- ✅ Gradle 8.x
- ✅ Redis (Docker 사용 권장)
- ✅ IDE (IntelliJ IDEA, VS Code 등)

## 1. Redis 시작하기

### Docker 사용 (권장)

```bash
# Redis 컨테이너 실행
docker run -d \
  --name redis-learning \
  -p 6379:6379 \
  redis:7-alpine

# 실행 확인
docker ps
```

### 로컬 Redis 설치

```bash
# macOS
brew install redis
brew services start redis

# Ubuntu
sudo apt-get install redis-server
sudo systemctl start redis

# Windows
# https://github.com/microsoftarchive/redis/releases 에서 다운로드
```

## 2. 프로젝트 실행

```bash
# 프로젝트 디렉토리로 이동
cd hexagonal-ddd-learning

# 의존성 다운로드 및 빌드
./gradlew build

# 애플리케이션 실행
./gradlew bootRun
```

실행 성공 시 다음과 같은 로그가 표시됩니다:
```
Started Application in 3.456 seconds
```

## 3. API 테스트하기

### 3.1 작업 생성

```bash
curl -X POST http://localhost:8080/api/v1/tasks \
  -H "Content-Type: application/json" \
  -d '{
    "title": "헥사고날 아키텍처 학습하기",
    "description": "DDD와 함께 헥사고날 아키텍처를 완전히 이해한다"
  }'
```

**응답 예시**:
```json
{
  "taskId": "550e8400-e29b-41d4-a716-446655440000",
  "message": "Task created successfully"
}
```

### 3.2 작업 조회

```bash
# taskId를 위에서 받은 값으로 변경
curl http://localhost:8080/api/v1/tasks/550e8400-e29b-41d4-a716-446655440000
```

**응답 예시**:
```json
{
  "id": "550e8400-e29b-41d4-a716-446655440000",
  "title": "헥사고날 아키텍처 학습하기",
  "description": "DDD와 함께 헥사고날 아키텍처를 완전히 이해한다",
  "status": "PENDING",
  "createdAt": "2024-10-21T10:30:00.123456",
  "completedAt": null
}
```

### 3.3 작업 완료

```bash
curl -X POST http://localhost:8080/api/v1/tasks/550e8400-e29b-41d4-a716-446655440000/complete
```

**응답 예시**:
```json
{
  "taskId": "550e8400-e29b-41d4-a716-446655440000",
  "message": "Task completed successfully"
}
```

### 3.4 완료된 작업 다시 조회

```bash
curl http://localhost:8080/api/v1/tasks/550e8400-e29b-41d4-a716-446655440000
```

**응답 예시**:
```json
{
  "id": "550e8400-e29b-41d4-a716-446655440000",
  "title": "헥사고날 아키텍처 학습하기",
  "description": "DDD와 함께 헥사고날 아키텍처를 완전히 이해한다",
  "status": "COMPLETED",
  "createdAt": "2024-10-21T10:30:00.123456",
  "completedAt": "2024-10-21T10:35:15.789012"
}
```

## 4. 캐싱 동작 확인

### Redis CLI로 캐시 확인

```bash
# Redis 컨테이너 접속
docker exec -it redis-learning redis-cli

# 캐시된 Task 목록 확인
KEYS task:*

# 특정 Task 조회
GET task:550e8400-e29b-41d4-a716-446655440000
```

### 캐시 동작 플로우

1. **첫 번째 조회**: DB → 캐시 저장 → 응답
   ```bash
   curl http://localhost:8080/api/v1/tasks/{id}
   # 로그: "Cache miss for task: {id}"
   # 로그: "Cached task: {id}"
   ```

2. **두 번째 조회**: 캐시 → 응답 (DB 조회 없음)
   ```bash
   curl http://localhost:8080/api/v1/tasks/{id}
   # 로그: "Cache hit for task: {id}"
   ```

## 5. H2 Database Console 접속

브라우저에서 접속:
```
http://localhost:8080/h2-console
```

**접속 정보**:
- JDBC URL: `jdbc:h2:mem:taskdb`
- Username: `sa`
- Password: (비어있음)

**테이블 조회**:
```sql
SELECT * FROM TASKS;
```

## 6. 테스트 실행

```bash
# 전체 테스트 실행
./gradlew test

# 특정 테스트만 실행
./gradlew test --tests TaskTest
./gradlew test --tests TaskApplicationServiceTest
./gradlew test --tests TaskControllerTest

# 테스트 커버리지 리포트 생성
./gradlew test jacocoTestReport

# 리포트 확인
open build/reports/jacoco/test/html/index.html
```

## 7. 로그 확인

### 애플리케이션 로그

```bash
# application.yml에서 로그 레벨 설정됨
logging:
  level:
    com.example.learning: DEBUG
```

### 주요 로그 메시지

```
# 작업 생성
2024-10-21 10:30:00 INFO  TaskApplicationService - Creating task: 헥사고날 아키텍처 학습하기
2024-10-21 10:30:00 INFO  TaskEventListener - Task created: 550e8400-...

# 작업 조회 (캐시 미스)
2024-10-21 10:30:05 DEBUG TaskCacheAdapter - Cache miss for task: 550e8400-...
2024-10-21 10:30:05 DEBUG TaskCacheAdapter - Cached task: 550e8400-...

# 작업 조회 (캐시 히트)
2024-10-21 10:30:10 DEBUG TaskCacheAdapter - Cache hit for task: 550e8400-...

# 작업 완료
2024-10-21 10:35:15 INFO  TaskEventListener - Task completed: 550e8400-...
```

## 8. 주요 파일 위치

```
hexagonal-ddd-learning/
├── src/
│   ├── main/
│   │   ├── java/com/example/learning/
│   │   │   ├── domain/          # 도메인 레이어
│   │   │   ├── application/     # 애플리케이션 레이어
│   │   │   ├── infrastructure/  # 인프라 레이어
│   │   │   └── interfaces/      # 인터페이스 레이어
│   │   └── resources/
│   │       └── application.yml  # 설정 파일
│   └── test/                    # 테스트 코드
└── docs/                        # 학습 자료
    ├── 01-hexagonal-architecture.md
    ├── 02-domain-driven-design.md
    ├── 03-implementation-guide.md
    ├── 04-testing-strategy.md
    ├── 05-cqrs-pattern.md
    └── 06-best-practices.md
```

## 9. 학습 순서

### 단계별 학습 가이드

1. **개념 이해** (1-2일)
   - [01-hexagonal-architecture.md](./01-hexagonal-architecture.md)
   - [02-domain-driven-design.md](./02-domain-driven-design.md)

2. **코드 읽기** (2-3일)
   - `domain/task/` 패키지 먼저 읽기
   - `application/` 패키지 읽기
   - `infrastructure/`, `interfaces/` 읽기

3. **실습** (3-5일)
   - API 테스트해보기
   - 테스트 코드 작성해보기
   - 새로운 기능 추가해보기 (예: Task 수정)

4. **심화** (5-7일)
   - [03-implementation-guide.md](./03-implementation-guide.md)
   - [04-testing-strategy.md](./04-testing-strategy.md)
   - [05-cqrs-pattern.md](./05-cqrs-pattern.md)

## 10. 연습 과제

### 기본 과제

1. **Task 수정 기능 추가**
   ```java
   // UpdateTaskCommand.java
   public record UpdateTaskCommand(
       String taskId,
       String newTitle,
       String newDescription
   ) {}

   // UpdateTaskUseCase.java
   public interface UpdateTaskUseCase {
       void updateTask(UpdateTaskCommand command);
   }
   ```

2. **Task 목록 조회 추가**
   ```java
   public interface ListTasksQuery {
       List<TaskResponse> listTasks();
   }
   ```

3. **Task 삭제 기능 추가**
   ```java
   public interface DeleteTaskUseCase {
       void deleteTask(DeleteTaskCommand command);
   }
   ```

### 심화 과제

1. **Task 상태 전환 추가**
   - PENDING → IN_PROGRESS
   - IN_PROGRESS → COMPLETED

2. **Task 우선순위 추가**
   - Priority Value Object 생성
   - HIGH, MEDIUM, LOW

3. **Task 검색 기능**
   - 제목으로 검색
   - 상태로 필터링
   - 페이징 지원

## 11. 문제 해결

### Redis 연결 실패

```
Error: Unable to connect to Redis at localhost:6379
```

**해결**:
```bash
# Redis 실행 상태 확인
docker ps

# Redis 재시작
docker restart redis-learning
```

### 포트 충돌

```
Error: Port 8080 is already in use
```

**해결**:
```yaml
# application.yml
server:
  port: 8081  # 다른 포트로 변경
```

### 빌드 실패

```bash
# 클린 빌드
./gradlew clean build

# 의존성 다시 다운로드
./gradlew build --refresh-dependencies
```

## 12. 다음 단계

학습을 완료했다면:

1. ✅ 실제 프로젝트에 적용해보기
2. ✅ 다른 도메인으로 확장해보기 (User, Order 등)
3. ✅ 메시징 시스템 추가 (Kafka, RabbitMQ)
4. ✅ Event Sourcing 적용해보기

## 참고 자료

- [Architecture Decision Records](./architecture.md)
- [Best Practices](./06-best-practices.md)
- Spring Boot Documentation: https://spring.io/projects/spring-boot
- Redis Documentation: https://redis.io/documentation
