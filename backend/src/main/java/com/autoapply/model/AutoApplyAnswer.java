package com.autoapply.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.annotations.UuidGenerator;

import java.time.LocalDateTime;

@Entity
@Table(name = "auto_apply_answers",
        uniqueConstraints = {
            @UniqueConstraint(columnNames = {"user_id", "platform", "question_key"}),
            @UniqueConstraint(columnNames = {"user_id", "intent_key"})
        })
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AutoApplyAnswer {

    @Id
    @UuidGenerator
    @Column(length = 36)
    private String id;

    @Column(name = "user_id", nullable = false, length = 36)
    private String userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private PlatformAccount.PlatformName platform;

    @Column(name = "question_key", nullable = false, length = 160)
    private String questionKey;

    @Column(name = "intent_key", length = 50)
    private String intentKey;

    @Column(name = "question_label", nullable = false, length = 255)
    private String questionLabel;

    @Column(name = "answer_value", nullable = false, columnDefinition = "TEXT")
    private String answerValue;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
