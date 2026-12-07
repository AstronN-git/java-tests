package ru.hse.testservice.tests;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

interface TestDefinitionRepository extends JpaRepository<TestDefinition, UUID> {
}
