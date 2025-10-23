package com.example.learning.application.port.out;

import com.example.learning.domain.common.DomainEvent;

/**
 * EventPublisherPort - Outbound Port
 *
 * 도메인 이벤트 발행을 위한 포트
 * - 이벤트 기반 아키텍처 지원
 * - 느슨한 결합(Loose Coupling)
 */
public interface EventPublisherPort {

    /**
     * 도메인 이벤트 발행
     *
     * @param event 발행할 이벤트
     */
    void publish(DomainEvent event);
}
