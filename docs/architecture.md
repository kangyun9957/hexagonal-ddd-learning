# 헥사고날 아키텍처 & DDD 가이드

## 전체 개요
본 프로젝트는 포트-어댑터(헥사고날) 아키텍처를 기반으로 도메인 주도 설계를 실습할 수 있도록 구성되었습니다. 핵심은 **도메인 모델을 인프라로부터 완전히 분리**하고, 애플리케이션 계층이 포트를 통해 의존성을 제어하도록 만드는 것입니다.

```
          +-----------------------------+
          |         Interfaces          |  ← REST Controller, DTO
          +--------------+--------------+
                         |
                         v (Inbound Port)
          +-----------------------------+
          |        Application          |  ← UseCase(Service), Command/Query
          +--------------+--------------+
             ^ (Outbound Port) |
             |                 v
+------------+----+      +----+---------------------+
|   Domain        |      |   Infrastructure        |
|  Aggregate, VO  |      |  RDB Adapter, Redis     |
+-----------------+      +-------------------------+
```

## 계층별 책임
- **Domain** : 비즈니스 규칙과 불변식(invariant)을 캡슐화한 순수 자바 객체. 인프라 의존 없음.
- **Application** : 유스케이스 구현. 트랜잭션, 흐름 제어, 도메인 객체 간 협력 조율. 포트를 통해 외부와 통신.
- **Infrastructure** : RDB(JPA), Redis, 이벤트 발행 등 외부 시스템에 대한 어댑터. 도메인 → 엔티티 변환 책임 포함.
- **Interfaces** : REST API, 메시징 등 사용자/외부 시스템과의 접점. Application 계층의 포트를 호출.
- **Config** : 포트와 어댑터를 연결해 주는 의존성 주입 구성.

## 주요 흐름
### 작업(Task) 생성
1. `TaskController#createTask`가 HTTP 요청을 받아 DTO → Command 변환.
2. `TaskApplicationService`가 `CreateTaskUseCase`를 수행.
3. 새로운 `Task` 애그리거트를 생성하고 불변식을 검증.
4. `TaskPersistencePort`(RDB 어댑터)을 통해 저장.
5. 저장 성공 시 Redis 캐시에 반영하고, 도메인 이벤트 발행.

### 작업 조회
1. Controller는 `TaskQueryUseCase`를 호출해 TaskId 값을 전달.
2. Application Service가 먼저 `TaskCachePort`(Redis 어댑터)에서 조회.
3. 캐시 미스 시 `TaskPersistencePort`를 통해 RDB에서 조회 후 캐시에 저장.
4. Domain 객체를 `TaskResponse` DTO로 변환해 반환.

### 작업 완료 처리
1. Command UseCase를 통해 완료 의도를 전달.
2. 도메인 객체의 `complete()` 메서드에서 상태 전이 로직과 검증 수행.
3. RDB 저장 및 Redis 캐시 삭제/갱신.
4. 완료 이벤트(`TaskCompletedEvent`) 발행 → 향후 다른 바운디드 컨텍스트 연동 가능.

## 확장 포인트
- **다른 인터페이스** : Messaging, CLI 등 어댑터만 추가하면 동일 도메인 로직 재사용 가능.
- **다른 저장소** : `TaskPersistencePort` 구현체를 교체/추가하여 MongoDB, DynamoDB 등으로 확장.
- **Cross-cutting** : 이벤트 발행, 감사 로깅 등은 인프라 계층에서 AOP 혹은 데코레이터 패턴으로 확장.

## 테스트 전략
- **도메인 테스트** : 순수 Java로 불변식/상태 전이 검증 (`TaskTest`).
- **애플리케이션 테스트** : 포트 모킹(Mokito)으로 유스케이스 흐름 테스트 (`TaskApplicationServiceTest`).
- **인프라 통합 테스트** : 필요 시 `@DataJpaTest`, `@SpringBootTest` + Testcontainers Redis/H2 추가 가능.

## 추가 학습
- `domain` 패키지를 먼저 읽고 핵심 용어와 규칙을 이해합니다.
- 이어 `application` 계층의 포트/서비스를 통해 도메인 모델이 어떻게 사용되는지 확인합니다.
- 마지막으로 `infrastructure` 어댑터에서 엔티티 맵핑과 캐시 전략을 살펴봅니다.
- Redis/H2 설정은 `application.yml`에 정리되어 있으며, 실습 환경에 맞춰 조정할 수 있습니다.
