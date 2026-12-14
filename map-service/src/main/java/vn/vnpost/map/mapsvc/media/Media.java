package vn.vnpost.map.mapsvc.media;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "media")
public class Media {

    public enum Status { UPLOADING, ATTACHED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "object_key", nullable = false)
    private String objectKey;

    @Column(name = "content_type", nullable = false, length = 50)
    private String contentType;

    @Column(name = "size_bytes", nullable = false)
    private long sizeBytes;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 8)
    private MediaKind kind;

    @Column(name = "owner_user_id", nullable = false)
    private long ownerUserId;

    @Column(name = "place_id")
    private Long placeId;

    @Column(name = "review_id")
    private Long reviewId;

    @Column(name = "suggestion_id")
    private Long suggestionId;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 16)
    private Status status = Status.UPLOADING;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected Media() {
    }

    public Media(String objectKey, String contentType, long sizeBytes, MediaKind kind, long ownerUserId) {
        this.objectKey = objectKey;
        this.contentType = contentType;
        this.sizeBytes = sizeBytes;
        this.kind = kind;
        this.ownerUserId = ownerUserId;
    }

    public void attachToPlace(long placeId) {
        this.placeId = placeId;
        this.status = Status.ATTACHED;
    }

    public void attachToReview(long placeId, long reviewId) {
        this.placeId = placeId;
        this.reviewId = reviewId;
        this.status = Status.ATTACHED;
    }

    public void attachToSuggestion(long placeId, long suggestionId) {
        this.placeId = placeId;
        this.suggestionId = suggestionId;
        this.status = Status.ATTACHED;
    }

    public Long getId() {
        return id;
    }

    public String getObjectKey() {
        return objectKey;
    }

    public String getContentType() {
        return contentType;
    }

    public MediaKind getKind() {
        return kind;
    }

    public Long getReviewId() {
        return reviewId;
    }

    public long getOwnerUserId() {
        return ownerUserId;
    }

    public Status getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
