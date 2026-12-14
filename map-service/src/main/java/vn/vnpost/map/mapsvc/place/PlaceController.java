package vn.vnpost.map.mapsvc.place;

import java.util.List;

import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.fasterxml.jackson.databind.ObjectMapper;

import vn.vnpost.map.common.web.NotFoundException;
import vn.vnpost.map.mapsvc.media.Media;
import vn.vnpost.map.mapsvc.media.MediaRepository;
import vn.vnpost.map.mapsvc.review.ReviewRepository;
import vn.vnpost.map.mapsvc.place.PlaceDtos.PlaceDetail;
import vn.vnpost.map.mapsvc.place.PlaceDtos.PlaceMarker;

/** Guest read API for system 1. Only published places are visible. */
@RestController
@RequestMapping("/api/places")
public class PlaceController {

    private static final int MAX_MARKERS = 2000;

    private final PlaceQuery query;

    public PlaceController(PlaceQuery query) {
        this.query = query;
    }

    /** Markers inside the visible map box. Defaults to the whole of Vietnam. */
    @GetMapping
    public List<PlaceMarker> inBox(@RequestParam(defaultValue = "8.0") double minLat,
                                   @RequestParam(defaultValue = "102.0") double minLng,
                                   @RequestParam(defaultValue = "23.5") double maxLat,
                                   @RequestParam(defaultValue = "110.0") double maxLng,
                                   @RequestParam(defaultValue = "1000") int limit) {
        if (minLat > maxLat || minLng > maxLng) {
            throw new IllegalArgumentException("min must not exceed max");
        }
        return query.inBox(minLat, minLng, maxLat, maxLng, Math.min(Math.max(limit, 1), MAX_MARKERS));
    }

    @GetMapping("/{id}")
    public PlaceDetail detail(@PathVariable String id) {
        return query.detail(id);
    }

    @Service
    @Transactional(readOnly = true)
    public static class PlaceQuery {

        private final PlaceRepository repository;
        private final ReviewRepository reviews;
        private final MediaRepository media;
        private final ObjectMapper json;

        public PlaceQuery(PlaceRepository repository, ReviewRepository reviews, MediaRepository media, ObjectMapper json) {
            this.repository = repository;
            this.reviews = reviews;
            this.media = media;
            this.json = json;
        }

        public List<PlaceMarker> inBox(double minLat, double minLng, double maxLat, double maxLng, int limit) {
            return repository.findPublishedInBox(minLat, minLng, maxLat, maxLng, PageRequest.of(0, limit))
                    .stream().map(PlaceMarker::of).toList();
        }

        @Cacheable(cacheNames = "place", key = "#publicId")
        public PlaceDetail detail(String publicId) {
            Place p = repository.findByPublicIdAndVisibility(publicId, Visibility.PUBLISHED)
                    .orElseThrow(() -> new NotFoundException("Place " + publicId + " not found"));
            ReviewRepository.RatingSummary rating = reviews.summary(p.getId());
            List<Long> photos = media.findByPlaceIdAndReviewIdIsNullAndSuggestionIdIsNullAndStatus(p.getId(), Media.Status.ATTACHED)
                    .stream().map(Media::getId).toList();
            return new PlaceDetail(p.getPublicId(), p.getName(), p.getCategory(), p.getPhone(), p.getWebsite(),
                    p.getLat(), p.getLng(), p.getHouseNumber(), p.getStreet(), p.getWardName(),
                    p.getProvinceCode(), p.getCountry(), p.getStatus(), OpeningHours.fromJson(json, p.getOpeningHours()),
                    photos, Math.round(rating.getAverage() * 10) / 10.0, rating.getCount(), p.getUpdatedAt());
        }
    }
}
