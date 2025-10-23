package com.example.learning.infrastructure.event;

import com.example.learning.application.port.out.EventPublisherPort;
import com.example.learning.domain.common.DomainEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

/**
 * SpringEventPublisherAdapter - 이벤트 발행 어댑터
 *
 * Spring의 ApplicationEventPublisher를 사용한 구현체
 * - 도메인 이벤트를 Spring 이벤트로 발행
 * - 같은 애플리케이션 내에서 이벤트 처리
 * - 확장: Kafka, RabbitMQ 등 외부 메시징 시스템으로 확장 가능
 */
@Component
public class SpringEventPublisherAdapter implements EventPublisherPort {

    private static final Logger log = LoggerFactory.getLogger(SpringEventPublisherAdapter.class);

    private final ApplicationEventPublisher eventPublisher;

    public SpringEventPublisherAdapter(ApplicationEventPublisher eventPublisher) {
        this.eventPublisher = eventPublisher;
    }

    @Override
    public void publish(DomainEvent event) {
        log.info("Publishing domain event: {} at {}", event.eventType(), event.occurredOn());
        eventPublisher.publishEvent(event);
    }
}
