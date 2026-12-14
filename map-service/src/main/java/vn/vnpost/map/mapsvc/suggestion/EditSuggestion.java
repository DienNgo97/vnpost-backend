package vn.vnpost.map.mapsvc.suggestion;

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

/** A user's proposed change to a place: JSON map of field -> {from, to}. */
@Entity
@Table(name = "edit_suggestion")
public class EditSuggestion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "place_id", nullable = false)
    private long placeId;

    @Column(name = "user_id", nullable = false)
    private long userId;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String changes;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 16)
    private SuggestionStatus status = SuggestionStatus.PENDING;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected EditSuggestion() {
    }

    public EditSuggestion(long placeId, long userId, String changes) {
        this.placeId = placeId;
        this.userId = userId;
        this.changes = changes;
    }

    public Long getId() {
        return id;
    }

    public long getPlaceId() {
        return placeId;
    }

    public String getChanges() {
        return changes;
    }

    public SuggestionStatus getStatus() {
        return status;
    }
}
