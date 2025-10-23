package com.example.learning.infrastructure.persistence.jpa;

import org.springframework.data.jpa.repository.JpaRepository;

/**
 * TaskJpaRepository - Spring Data JPA Repository
 *
 * JPA를 사용한 데이터 접근 계층
 * - Spring Data JPA가 구현체를 자동 생성
 * - 기본 CRUD 메서드 제공
 */
public interface TaskJpaRepository extends JpaRepository<TaskJpaEntity, String> {
}
