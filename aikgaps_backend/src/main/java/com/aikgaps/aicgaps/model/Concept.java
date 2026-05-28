package com.aikgaps.aicgaps.model;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.util.UUID;

@Entity
@Table(name = "concepts")
public class Concept {
    public enum ConceptPriority {
        HIGH, MEDIUM, LOW
    }

    public enum ConceptStatus {
        ACTIVE, UNDERSTOOD
    }

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "job_id", nullable = false)
    private ProcessingJob job;

    @Column(nullable = false)
    private String topic;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ConceptPriority priority;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ConceptStatus status;

    @Column(name = "context_notes", columnDefinition = "TEXT")
    private String contextNotes;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "card_data", columnDefinition = "jsonb")
    private CardDataDto cardData;

    public Concept() {}

    public Concept(ProcessingJob job, String topic, ConceptPriority priority, String contextNotes) {
        this.job = job;
        this.topic = topic;
        this.priority = priority;
        this.status = ConceptStatus.ACTIVE;
        this.contextNotes = contextNotes;
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public ProcessingJob getJob() { return job; }
    public void setJob(ProcessingJob job) { this.job = job; }

    public String getTopic() { return topic; }
    public void setTopic(String topic) { this.topic = topic; }

    public ConceptPriority getPriority() { return priority; }
    public void setPriority(ConceptPriority priority) { this.priority = priority; }

    public ConceptStatus getStatus() { return status; }
    public void setStatus(ConceptStatus status) { this.status = status; }

    public String getContextNotes() { return contextNotes; }
    public void setContextNotes(String contextNotes) { this.contextNotes = contextNotes; }

    public CardDataDto getCardData() { return cardData; }
    public void setCardData(CardDataDto cardData) { this.cardData = cardData; }
}
