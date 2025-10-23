package com.example.learning.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.transaction.annotation.EnableTransactionManagement;

/**
 * JpaConfig - JPA 설정
 *
 * JPA Repository와 트랜잭션 관리를 활성화합니다.
 */
@Configuration
@EnableJpaRepositories(basePackages = "com.example.learning.infrastructure.persistence.jpa")
@EnableTransactionManagement
public class JpaConfig {
}
