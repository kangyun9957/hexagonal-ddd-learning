package com.example.learning.domain.common;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * AggregateRoot - 추상 기본 클래스
 *
 * DDD의 Aggregate Root 개념을 구현합니다.
 * - 식별자(ID) 관리
 * - 도메인 이벤트 관리
 * - 동등성 비교 (엔티티는 ID로 비교)
 */
public abstract class AggregateRoot<ID> {
    protected ID id;
    private final List<DomainEvent> domainEvents = new ArrayList<>();

    public ID getId() {
        return id;
    }

    /**
     * 도메인 이벤트 등록
     */
    protected void registerEvent(DomainEvent event) {
        this.domainEvents.add(event);
    }

    /**
     * 등록된 도메인 이벤트 조회
     */
    public List<DomainEvent> getDomainEvents() {
        return Collections.unmodifiableList(domainEvents);
    }

    /**
     * 도메인 이벤트 초기화 (이벤트 발행 후 호출)
     */
    public void clearDomainEvents() {
        this.domainEvents.clear();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        AggregateRoot<?> that = (AggregateRoot<?>) o;
        return id != null && id.equals(that.id);
    }

    @Override
    public int hashCode() {
        return id != null ? id.hashCode() : 0;
    }
}
