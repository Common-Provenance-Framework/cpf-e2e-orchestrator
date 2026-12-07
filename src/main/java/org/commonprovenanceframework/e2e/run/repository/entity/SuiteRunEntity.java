package org.commonprovenanceframework.e2e.run.repository.entity;

import org.commonprovenanceframework.e2e.run.model.SuiteRun;
import org.commonprovenanceframework.e2e.run.model.SuiteRunState;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "suite_run")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SuiteRunEntity {

    @Id
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "text")
    private SuiteRunState state;

    @Column(name = "triggered_at", nullable = false)
    private Instant triggeredAt;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "finished_at")
    private Instant finishedAt;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private String report;

    @Column(columnDefinition = "text")
    private String revision;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private String deployment;

    public SuiteRunEntity(UUID id, Instant triggeredAt, String revision, String deployment) {
        this.id = id;
        this.state = SuiteRunState.PENDING;
        this.triggeredAt = triggeredAt;
        this.revision = revision;
        this.deployment = deployment;
    }

    public void start(Instant startedAt) {
        this.state = SuiteRunState.RUNNING;
        this.startedAt = startedAt;
    }

    public void finish(SuiteRunState state, Instant finishedAt, String report) {
        if (this.finishedAt != null) {
            return;
        }
        this.state = state;
        this.finishedAt = finishedAt;
        this.report = report;
    }

    public SuiteRun toSuiteRun() {
        return new SuiteRun(id, state, triggeredAt, startedAt, finishedAt, report, deployment);
    }
}
