package com.example.learning.domain.task;

import com.example.learning.domain.task.event.TaskCompletedEvent;
import com.example.learning.domain.task.event.TaskCreatedEvent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

/**
 * TaskTest - 도메인 단위 테스트
 *
 * 도메인 로직과 비즈니스 규칙을 검증합니다.
 * - 외부 의존성 없음 (순수 Java)
 * - 빠른 실행 속도
 * - 비즈니스 규칙 검증
 */
class TaskTest {

    @Test
    @DisplayName("새로운 Task를 생성하면 PENDING 상태로 시작하고 TaskCreatedEvent가 발행된다")
    void createTask() {
        // Given
        TaskTitle title = TaskTitle.of("테스트 작업");
        TaskDescription description = TaskDescription.of("테스트 설명");

        // When
        Task task = Task.create(title, description);

        // Then
        assertThat(task.getId()).isNotNull();
        assertThat(task.getTitle()).isEqualTo(title);
        assertThat(task.getDescription()).isEqualTo(description);
        assertThat(task.getStatus()).isEqualTo(TaskStatus.PENDING);
        assertThat(task.getCreatedAt()).isNotNull();
        assertThat(task.getCompletedAt()).isNull();

        // 도메인 이벤트 검증
        assertThat(task.getDomainEvents()).hasSize(1);
        assertThat(task.getDomainEvents().get(0)).isInstanceOf(TaskCreatedEvent.class);
    }

    @Test
    @DisplayName("PENDING 상태의 Task를 시작하면 IN_PROGRESS 상태로 변경된다")
    void startPendingTask() {
        // Given
        Task task = Task.create(TaskTitle.of("테스트"), TaskDescription.empty());

        // When
        task.start();

        // Then
        assertThat(task.getStatus()).isEqualTo(TaskStatus.IN_PROGRESS);
    }

    @Test
    @DisplayName("IN_PROGRESS 상태의 Task를 완료하면 COMPLETED 상태로 변경되고 완료 시각이 기록된다")
    void completeInProgressTask() {
        // Given
        Task task = Task.create(TaskTitle.of("테스트"), TaskDescription.empty());
        task.start();
        task.clearDomainEvents(); // 이전 이벤트 제거

        // When
        task.complete();

        // Then
        assertThat(task.getStatus()).isEqualTo(TaskStatus.COMPLETED);
        assertThat(task.getCompletedAt()).isNotNull();
        assertThat(task.isCompleted()).isTrue();

        // TaskCompletedEvent 발행 확인
        assertThat(task.getDomainEvents())
            .hasSize(1)
            .first()
            .isInstanceOf(TaskCompletedEvent.class);
    }

    @Test
    @DisplayName("PENDING 상태의 Task를 바로 완료할 수 있다")
    void completePendingTaskDirectly() {
        // Given
        Task task = Task.create(TaskTitle.of("테스트"), TaskDescription.empty());

        // When
        task.complete();

        // Then
        assertThat(task.getStatus()).isEqualTo(TaskStatus.COMPLETED);
    }

    @Test
    @DisplayName("이미 완료된 Task를 다시 완료하려고 하면 예외가 발생한다")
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
    @DisplayName("완료된 Task는 시작할 수 없다")
    void cannotStartCompletedTask() {
        // Given
        Task task = Task.create(TaskTitle.of("테스트"), TaskDescription.empty());
        task.complete();

        // When & Then
        assertThatThrownBy(task::start)
            .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("완료된 Task의 제목은 변경할 수 없다")
    void cannotChangeTitleOfCompletedTask() {
        // Given
        Task task = Task.create(TaskTitle.of("원래 제목"), TaskDescription.empty());
        task.complete();

        // When & Then
        assertThatThrownBy(() -> task.changeTitle(TaskTitle.of("새 제목")))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("Cannot modify completed task");
    }

    @Test
    @DisplayName("완료되지 않은 Task의 제목은 변경할 수 있다")
    void canChangeTitleOfNonCompletedTask() {
        // Given
        Task task = Task.create(TaskTitle.of("원래 제목"), TaskDescription.empty());
        TaskTitle newTitle = TaskTitle.of("새 제목");

        // When
        task.changeTitle(newTitle);

        // Then
        assertThat(task.getTitle()).isEqualTo(newTitle);
    }

    @Test
    @DisplayName("TaskTitle은 1자 이상 200자 이하여야 한다")
    void taskTitleValidation() {
        // 빈 문자열
        assertThatThrownBy(() -> TaskTitle.of(""))
            .isInstanceOf(IllegalArgumentException.class);

        // 200자 초과
        String longTitle = "a".repeat(201);
        assertThatThrownBy(() -> TaskTitle.of(longTitle))
            .isInstanceOf(IllegalArgumentException.class);

        // 정상 케이스
        assertThatCode(() -> TaskTitle.of("정상 제목")).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("TaskDescription은 최대 1000자까지 허용된다")
    void taskDescriptionValidation() {
        // 1000자 초과
        String longDescription = "a".repeat(1001);
        assertThatThrownBy(() -> TaskDescription.of(longDescription))
            .isInstanceOf(IllegalArgumentException.class);

        // 정상 케이스
        assertThatCode(() -> TaskDescription.of("정상 설명")).doesNotThrowAnyException();

        // null 허용
        TaskDescription empty = TaskDescription.of(null);
        assertThat(empty.isEmpty()).isTrue();
    }

    @Test
    @DisplayName("TaskId는 값 객체로 동등성 비교가 가능하다")
    void taskIdEquality() {
        // Given
        String idValue = "test-id-123";
        TaskId id1 = TaskId.of(idValue);
        TaskId id2 = TaskId.of(idValue);
        TaskId id3 = TaskId.of("different-id");

        // Then
        assertThat(id1).isEqualTo(id2);
        assertThat(id1).isNotEqualTo(id3);
        assertThat(id1.hashCode()).isEqualTo(id2.hashCode());
    }
}
