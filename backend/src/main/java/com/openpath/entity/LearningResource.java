package com.openpath.entity;

import com.openpath.entity.enums.ResourceFormat;
import com.openpath.entity.enums.ResourceLevel;
import com.openpath.entity.enums.ResourceStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "learning_resources",
    indexes = {
        @Index(
            name = "idx_resource_discovery",
            columnList = "status, language, level, format, low_bandwidth"
        )
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LearningResource {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "contributor_id", nullable = false)
    private Long contributorId;

    @Column(nullable = false, length = 255)
    private String title;

    @Column(nullable = false, length = 120)
    private String topic;

    @Column(nullable = false, length = 16)
    private String language;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private ResourceLevel level;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private ResourceFormat format;

    @Column(name = "duration_minutes", nullable = false)
    private Integer durationMinutes;

    @Column(nullable = false, length = 1024)
    private String url;

    @Column(name = "storage_key", length = 255)
    private String storageKey;

    @Column(name = "original_filename", length = 255)
    private String originalFilename;

    @Column(name = "content_type", length = 160)
    private String contentType;

    @Builder.Default
    @Column(name = "uploaded_file", nullable = false)
    private Boolean uploadedFile = false;

    @Column(name = "file_size_mb", precision = 8, scale = 2)
    private BigDecimal fileSizeMb;

    @Builder.Default
    @Column(name = "low_bandwidth", nullable = false)
    private Boolean lowBandwidth = false;

    @Column(name = "accessibility_attrs", nullable = false, columnDefinition = "json")
    private String accessibilityAttrs;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private ResourceStatus status = ResourceStatus.DRAFT;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
        if (this.lowBandwidth == null) {
            this.lowBandwidth = false;
        }
        if (this.status == null) {
            this.status = ResourceStatus.DRAFT;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
