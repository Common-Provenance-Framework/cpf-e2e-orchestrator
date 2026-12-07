package org.commonprovenanceframework.e2e.run.repository;

import org.commonprovenanceframework.e2e.run.model.SuiteRunState;
import org.commonprovenanceframework.e2e.run.repository.entity.SuiteRunEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SuiteRunRepository extends JpaRepository<SuiteRunEntity, UUID> {

    Optional<SuiteRunEntity> findFirstByStateOrderByTriggeredAtAsc(SuiteRunState state);

    List<SuiteRunEntity> findByState(SuiteRunState state);

    Optional<SuiteRunEntity> findFirstByRevisionOrderByTriggeredAtDesc(String revision);
}
