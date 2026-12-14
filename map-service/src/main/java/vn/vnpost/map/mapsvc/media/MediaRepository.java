package vn.vnpost.map.mapsvc.media;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface MediaRepository extends JpaRepository<Media, Long> {

    List<Media> findByIdInAndOwnerUserIdAndStatus(Collection<Long> ids, long ownerUserId, Media.Status status);

    List<Media> findByPlaceIdAndReviewIdIsNullAndSuggestionIdIsNullAndStatus(long placeId, Media.Status status);

    List<Media> findByReviewIdIn(Collection<Long> reviewIds);

    List<Media> findByStatusAndCreatedAtBefore(Media.Status status, Instant before);
}
