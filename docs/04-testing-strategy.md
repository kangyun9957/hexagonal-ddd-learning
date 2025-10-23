# 테스트 전략

## 테스트 피라미드

헥사고날 아키텍처에서의 테스트는 다음과 같은 피라미드 구조를 따릅니다:

```
        ┌─────────────┐
        │   E2E Tests │  (적음)
        │   (Slow)    │
        ├─────────────┤
        │ Integration │  (보통)
        │   Tests     │
        ├─────────────┤
        │    Unit     │  (많음)
        │   Tests     │  (Fast)
        └─────────────┘
```

## 1. 단위 테스트 (Unit Tests)

### 1.1 도메인 단위 테스트

**특징**:
- ✅ 가장 빠름 (외부 의존성 없음)
- ✅ 비즈니스 로직 검증
- ✅ 순수 Java 테스트

```java
// TaskTest.java
class TaskTest {

    @Test
    @DisplayName("새로운 Task를 생성하면 PENDING 상태로 시작한다")
    void createTask() {
        // Given
        TaskTitle title = TaskTitle.of("테스트 작업");
        TaskDescription description = TaskDescription.of("테스트 설명");

        // When
        Task task = Task.create(title, description);

        // Then
        assertThat(task.getId()).isNotNull();
        assertThat(task.getStatus()).isEqualTo(TaskStatus.PENDING);
        assertThat(task.getCreatedAt()).isNotNull();
        assertThat(task.getCompletedAt()).isNull();
    }

    @Test
    @DisplayName("작업 완료 시 TaskCompletedEvent가 발행된다")
    void completeTaskPublishesEvent() {
        // Given
        Task task = Task.create(TaskTitle.of("테스트"), TaskDescription.empty());

        // When
        task.complete();

        // Then
        assertThat(task.getStatus()).isEqualTo(TaskStatus.COMPLETED);
        assertThat(task.getCompletedAt()).isNotNull();
        assertThat(task.getDomainEvents())
            .hasSize(2)  // Created + Completed
            .last()
            .isInstanceOf(TaskCompletedEvent.class);
    }

    @Test
    @DisplayName("이미 완료된 작업을 다시 완료하려고 하면 예외가 발생한다")
    void cannotCompleteAlreadyCompletedTask() {
        // Given
        Task task = Task.create(TaskTitle.of("테스트"), TaskDescription.empty());
        task.complete();

        // When & Then
        assertThatThrownBy(task::complete)
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("already completed");
    }

    @Test
    @DisplayName("완료된 작업은 수정할 수 없다")
    void cannotModifyCompletedTask() {
        // Given
        Task task = Task.create(TaskTitle.of("원래 제목"), TaskDescription.empty());
        task.complete();

        // When & Then
        assertThatThrownBy(() -> task.changeTitle(TaskTitle.of("새 제목")))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("Cannot modify completed task");
    }
}
```

**테스트해야 할 것**:
1. ✅ 생성 로직 (팩토리 메서드)
2. ✅ 비즈니스 규칙 (불변식)
3. ✅ 상태 전환
4. ✅ 도메인 이벤트 발행
5. ✅ 예외 상황

### 1.2 Value Object 테스트

```java
class TaskTitleTest {

    @Test
    @DisplayName("유효한 제목으로 TaskTitle을 생성할 수 있다")
    void createValidTitle() {
        // When
        TaskTitle title = TaskTitle.of("유효한 제목");

        // Then
        assertThat(title.getValue()).isEqualTo("유효한 제목");
    }

    @Test
    @DisplayName("빈 문자열로 TaskTitle을 생성하면 예외가 발생한다")
    void cannotCreateEmptyTitle() {
        assertThatThrownBy(() -> TaskTitle.of(""))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("cannot be null or empty");
    }

    @Test
    @DisplayName("200자를 초과하는 제목은 생성할 수 없다")
    void cannotCreateTooLongTitle() {
        String longTitle = "a".repeat(201);

        assertThatThrownBy(() -> TaskTitle.of(longTitle))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("between 1 and 200");
    }

    @Test
    @DisplayName("같은 값의 TaskTitle은 동등하다")
    void titleEquality() {
        // Given
        TaskTitle title1 = TaskTitle.of("같은 제목");
        TaskTitle title2 = TaskTitle.of("같은 제목");
        TaskTitle title3 = TaskTitle.of("다른 제목");

        // Then
        assertThat(title1).isEqualTo(title2);
        assertThat(title1).isNotEqualTo(title3);
        assertThat(title1.hashCode()).isEqualTo(title2.hashCode());
    }
}
```

### 1.3 Application Service 테스트 (Mock 사용)

```java
@ExtendWith(MockitoExtension.class)
class TaskApplicationServiceTest {

    @Mock
    private TaskPersistencePort taskPersistencePort;

    @Mock
    private TaskCachePort taskCachePort;

    @Mock
    private EventPublisherPort eventPublisherPort;

    @InjectMocks
    private TaskApplicationService service;

    @Test
    @DisplayName("작업 생성 시 DB에 저장하고 캐시에 저장하며 이벤트를 발행한다")
    void createTask() {
        // Given
        CreateTaskCommand command = new CreateTaskCommand("새 작업", "설명");
        when(taskPersistencePort.save(any(Task.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        // When
        TaskId taskId = service.createTask(command);

        // Then
        assertThat(taskId).isNotNull();

        // DB 저장 검증
        verify(taskPersistencePort, times(1)).save(any(Task.class));

        // 캐시 저장 검증
        verify(taskCachePort, times(1)).put(any(Task.class));

        // 이벤트 발행 검증
        verify(eventPublisherPort, atLeastOnce()).publish(any(DomainEvent.class));
    }

    @Test
    @DisplayName("작업 조회 시 캐시가 있으면 DB를 조회하지 않는다")
    void getTaskFromCache() {
        // Given
        Task task = Task.create(TaskTitle.of("테스트"), TaskDescription.empty());
        TaskId taskId = task.getId();

        when(taskCachePort.get(taskId)).thenReturn(Optional.of(task));

        // When
        TaskResponse response = service.getTask(taskId.getValue());

        // Then
        assertThat(response.id()).isEqualTo(taskId.getValue());

        // 캐시 조회 검증
        verify(taskCachePort, times(1)).get(taskId);

        // DB는 조회하지 않음
        verify(taskPersistencePort, never()).findById(any());
    }

    @Test
    @DisplayName("캐시 미스 시 DB에서 조회하고 캐시에 저장한다")
    void getTaskFromDatabaseOnCacheMiss() {
        // Given
        Task task = Task.create(TaskTitle.of("테스트"), TaskDescription.empty());
        TaskId taskId = task.getId();

        when(taskCachePort.get(taskId)).thenReturn(Optional.empty());
        when(taskPersistencePort.findById(taskId)).thenReturn(Optional.of(task));

        // When
        TaskResponse response = service.getTask(taskId.getValue());

        // Then
        assertThat(response.id()).isEqualTo(taskId.getValue());

        // 캐시 조회 시도
        verify(taskCachePort, times(1)).get(taskId);

        // DB 조회
        verify(taskPersistencePort, times(1)).findById(taskId);

        // 캐시에 저장
        verify(taskCachePort, times(1)).put(task);
    }

    @Test
    @DisplayName("존재하지 않는 작업을 완료하려고 하면 예외가 발생한다")
    void completeNonExistentTask() {
        // Given
        String taskId = "non-existent";
        CompleteTaskCommand command = new CompleteTaskCommand(taskId);

        when(taskPersistencePort.findById(any())).thenReturn(Optional.empty());

        // When & Then
        assertThatThrownBy(() -> service.completeTask(command))
            .isInstanceOf(TaskNotFoundException.class);
    }
}
```

**Mock 테스트 패턴**:
1. `@Mock`: 의존성을 Mock 객체로 생성
2. `@InjectMocks`: Mock을 주입하여 테스트 대상 생성
3. `when().thenReturn()`: Mock 동작 정의
4. `verify()`: 메서드 호출 검증

## 2. 통합 테스트 (Integration Tests)

### 2.1 REST API 테스트

```java
@WebMvcTest(TaskController.class)
class TaskControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private CreateTaskUseCase createTaskUseCase;

    @MockBean
    private GetTaskQuery getTaskQuery;

    @Test
    @DisplayName("POST /api/v1/tasks - 작업 생성 성공")
    void createTask() throws Exception {
        // Given
        Map<String, String> request = Map.of(
            "title", "새 작업",
            "description", "작업 설명"
        );

        TaskId taskId = TaskId.generate();
        when(createTaskUseCase.createTask(any())).thenReturn(taskId);

        // When & Then
        mockMvc.perform(post("/api/v1/tasks")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isCreated())
            .andExpect(header().exists("Location"))
            .andExpect(jsonPath("$.taskId").value(taskId.getValue()))
            .andExpect(jsonPath("$.message").exists());

        verify(createTaskUseCase, times(1)).createTask(any());
    }

    @Test
    @DisplayName("제목이 없으면 400 Bad Request")
    void createTaskWithoutTitle() throws Exception {
        // Given
        Map<String, String> request = Map.of("description", "설명만");

        // When & Then
        mockMvc.perform(post("/api/v1/tasks")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.title").value("Validation Error"));

        verify(createTaskUseCase, never()).createTask(any());
    }

    @Test
    @DisplayName("존재하지 않는 작업 조회 시 404 Not Found")
    void getTaskNotFound() throws Exception {
        // Given
        String taskId = "non-existent";
        when(getTaskQuery.getTask(taskId))
            .thenThrow(new TaskNotFoundException(TaskId.of(taskId)));

        // When & Then
        mockMvc.perform(get("/api/v1/tasks/{taskId}", taskId))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.title").value("Task Not Found"));
    }
}
```

### 2.2 Repository 테스트

```java
@DataJpaTest
class TaskPersistenceAdapterTest {

    @Autowired
    private TaskJpaRepository jpaRepository;

    private TaskPersistenceAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new TaskPersistenceAdapter(jpaRepository);
    }

    @Test
    @DisplayName("Task를 저장하고 조회할 수 있다")
    void saveAndFindTask() {
        // Given
        Task task = Task.create(
            TaskTitle.of("테스트 작업"),
            TaskDescription.of("설명")
        );

        // When
        Task saved = adapter.save(task);
        Optional<Task> found = adapter.findById(saved.getId());

        // Then
        assertThat(found).isPresent();
        assertThat(found.get().getId()).isEqualTo(saved.getId());
        assertThat(found.get().getTitle().getValue()).isEqualTo("테스트 작업");
    }

    @Test
    @DisplayName("완료된 작업은 완료 시각이 저장된다")
    void saveCompletedTask() {
        // Given
        Task task = Task.create(TaskTitle.of("작업"), TaskDescription.empty());
        task.complete();

        // When
        Task saved = adapter.save(task);
        Optional<Task> found = adapter.findById(saved.getId());

        // Then
        assertThat(found).isPresent();
        assertThat(found.get().isCompleted()).isTrue();
        assertThat(found.get().getCompletedAt()).isNotNull();
    }
}
```

## 3. End-to-End 테스트

```java
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class TaskE2ETest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    @DisplayName("작업 생성부터 완료까지 전체 플로우")
    void taskLifecycle() {
        // 1. 작업 생성
        Map<String, String> createRequest = Map.of(
            "title", "E2E 테스트 작업",
            "description", "전체 플로우 테스트"
        );

        ResponseEntity<TaskApiResponse> createResponse = restTemplate.postForEntity(
            "/api/v1/tasks",
            createRequest,
            TaskApiResponse.class
        );

        assertThat(createResponse.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        String taskId = createResponse.getBody().taskId();

        // 2. 작업 조회
        ResponseEntity<TaskResponse> getResponse = restTemplate.getForEntity(
            "/api/v1/tasks/" + taskId,
            TaskResponse.class
        );

        assertThat(getResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(getResponse.getBody().status()).isEqualTo(TaskStatus.PENDING);

        // 3. 작업 완료
        ResponseEntity<TaskApiResponse> completeResponse = restTemplate.postForEntity(
            "/api/v1/tasks/" + taskId + "/complete",
            null,
            TaskApiResponse.class
        );

        assertThat(completeResponse.getStatusCode()).isEqualTo(HttpStatus.OK);

        // 4. 완료된 작업 조회
        ResponseEntity<TaskResponse> completedTask = restTemplate.getForEntity(
            "/api/v1/tasks/" + taskId,
            TaskResponse.class
        );

        assertThat(completedTask.getBody().status()).isEqualTo(TaskStatus.COMPLETED);
        assertThat(completedTask.getBody().completedAt()).isNotNull();
    }
}
```

## 테스트 커버리지 목표

### 각 레이어별 커버리지

```
Domain Layer:      95%+  (비즈니스 로직이 가장 중요)
Application Layer: 85%+  (Use Case 플로우)
Infrastructure:    70%+  (기술적 구현)
Interfaces:        80%+  (API 계약)
```

## 테스트 작성 원칙

### 1. AAA 패턴

```java
@Test
void testExample() {
    // Arrange (Given): 테스트 준비
    Task task = Task.create(TaskTitle.of("테스트"), TaskDescription.empty());

    // Act (When): 실행
    task.complete();

    // Assert (Then): 검증
    assertThat(task.isCompleted()).isTrue();
}
```

### 2. 테스트는 독립적이어야 함

```java
// ❌ 나쁜 예: 테스트 간 상태 공유
class BadTest {
    private Task sharedTask;  // 공유 상태

    @Test
    void test1() {
        sharedTask = Task.create(...);
        sharedTask.complete();
    }

    @Test
    void test2() {
        // test1의 영향을 받음
        assertThat(sharedTask.isCompleted()).isTrue();
    }
}

// ✅ 좋은 예: 각 테스트마다 새로운 객체
class GoodTest {
    @Test
    void test1() {
        Task task = Task.create(...);
        task.complete();
        assertThat(task.isCompleted()).isTrue();
    }

    @Test
    void test2() {
        Task task = Task.create(...);
        assertThat(task.isCompleted()).isFalse();
    }
}
```

### 3. 명확한 테스트 이름

```java
// ❌ 나쁜 예
@Test
void test1() { ... }

// ✅ 좋은 예
@Test
@DisplayName("이미 완료된 작업을 다시 완료하려고 하면 IllegalStateException이 발생한다")
void cannotCompleteAlreadyCompletedTask() { ... }
```

## 테스트 실행

```bash
# 모든 테스트 실행
./gradlew test

# 특정 테스트만 실행
./gradlew test --tests TaskTest

# 커버리지 리포트 생성
./gradlew test jacocoTestReport
```

## 다음 단계

- [05-cqrs-pattern.md](./05-cqrs-pattern.md) - CQRS 패턴
- [06-best-practices.md](./06-best-practices.md) - 베스트 프랙티스
