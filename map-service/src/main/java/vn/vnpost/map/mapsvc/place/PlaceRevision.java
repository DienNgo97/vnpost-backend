package vn.vnpost.map.mapsvc.place;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "place_revision")
public class PlaceRevision {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "place_id", nullable = false)
    private long placeId;

    @Column(name = "place_version", nullable = false)
    private long placeVersion;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String snapshot;

    @Column(nullable = false, length = 50)
    private String reason;

    @Column(name = "changed_by", length = 100)
    private String changedBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected PlaceRevision() {
    }

    public PlaceRevision(long placeId, long placeVersion, String snapshot, String reason, String changedBy) {
        this.placeId = placeId;
        this.placeVersion = placeVersion;
        this.snapshot = snapshot;
        this.reason = reason;
        this.changedBy = changedBy;
    }

    public Long getId() {
        return id;
    }

    public long getPlaceVersion() {
        return placeVersion;
    }

    public String getSnapshot() {
        return snapshot;
    }

    public String getReason() {
        return reason;
    }
}
