package vn.vnpost.map.mapsvc.review;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import vn.vnpost.map.common.web.NotFoundException;
import vn.vnpost.map.mapsvc.media.Media;
import vn.vnpost.map.mapsvc.media.MediaRepository;
import vn.vnpost.map.mapsvc.media.MediaService;
import vn.vnpost.map.mapsvc.outbox.OutboxWriter;
import vn.vnpost.map.mapsvc.place.Place;
import vn.vnpost.map.mapsvc.place.PlaceRepository;
import vn.vnpost.map.mapsvc.place.Visibility;
import vn.vnpost.map.mapsvc.user.AppUser;
import vn.vnpost.map.mapsvc.user.AppUserRepository;
import vn.vnpost.map.mapsvc.user.CurrentUser;

/** Reviews with text and photos. New reviews are hidden until moderated in system 2. */
@RestController
@RequestMapping("/api/places/{placeId}/reviews")
public class ReviewController {

    private final ReviewRepository reviews;
    private final PlaceRepository places;
    private final AppUserRepository users;
    private final MediaRepository mediaRepository;
    private final MediaService media;
    private final OutboxWriter outbox;
    private final CurrentUser currentUser;

    public ReviewController(ReviewRepository reviews, PlaceRepository places, AppUserRepository users,
                            MediaRepository mediaRepository, MediaService media, OutboxWriter outbox,
                            CurrentUser currentUser) {
        this.reviews = reviews;
        this.places = places;
        this.users = users;
        this.mediaRepository = mediaRepository;
        this.media = media;
        this.outbox = outbox;
        this.currentUser = currentUser;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public List<ReviewDto> list(@PathVariable String placeId, @RequestParam(defaultValue = "20") int limit) {
        Place place = publishedPlace(placeId);
        List<Review> list = reviews.findByPlaceIdAndVisibilityOrderByCreatedAtDesc(place.getId(), Visibility.PUBLISHED,
                PageRequest.of(0, Math.min(Math.max(limit, 1), 100)));
        Map<Long, String> names = users.findAllById(list.stream().map(Review::getUserId).distinct().toList()).stream()
                .collect(Collectors.toMap(AppUser::getId, AppUser::getDisplayName));
        Map<Long, List<Long>> mediaByReview = mediaRepository.findByReviewIdIn(list.stream().map(Review::getId).toList())
                .stream().collect(Collectors.groupingBy(m -> m.getReviewId(), Collectors.mapping(Media::getId, Collectors.toList())));
        return list.stream()
                .map(r -> new ReviewDto(r.getId(), names.getOrDefault(r.getUserId(), "Người dùng"), r.getRating(), r.getText(),
                        mediaByReview.getOrDefault(r.getId(), List.of()), r.getCreatedAt()))
                .toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    @Transactional
    public Submitted create(@PathVariable String placeId, @Valid @RequestBody NewReview body) {
        long userId = currentUser.requireId();
        Place place = publishedPlace(placeId);
        Review review = reviews.save(new Review(place.getId(), userId, body.rating(),
                body.text() == null ? null : body.text().trim()));
        long pid = place.getId();
        long rid = review.getId();
        media.attach(userId, body.mediaIds(), m -> m.attachToReview(pid, rid));

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("reviewId", rid);
        payload.put("placeId", place.getPublicId());
        payload.put("userId", userId);
        payload.put("rating", review.getRating());
        payload.put("text", review.getText());
        payload.put("mediaIds", body.mediaIds() == null ? List.of() : body.mediaIds());
        outbox.write(OutboxWriter.REVIEW_CREATED, "REVIEW", rid, payload);
        return new Submitted(rid, "PENDING");
    }

    private Place publishedPlace(String publicId) {
        return places.findByPublicIdAndVisibility(publicId, Visibility.PUBLISHED)
                .orElseThrow(() -> new NotFoundException("Place " + publicId + " not found"));
    }

    public record NewReview(@Min(1) @Max(5) int rating, @Size(max = 2000) String text, List<Long> mediaIds) {
    }

    public record ReviewDto(long id, String author, int rating, String text, List<Long> mediaIds, Instant createdAt) {
    }

    public record Submitted(long id, String state) {
    }
}
