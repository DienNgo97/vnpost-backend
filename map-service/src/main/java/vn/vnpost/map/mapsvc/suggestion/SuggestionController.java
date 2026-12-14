package vn.vnpost.map.mapsvc.suggestion;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import vn.vnpost.map.common.web.NotFoundException;
import vn.vnpost.map.mapsvc.media.MediaService;
import vn.vnpost.map.mapsvc.outbox.OutboxWriter;
import vn.vnpost.map.mapsvc.place.Categories;
import vn.vnpost.map.mapsvc.place.OpeningHours;
import vn.vnpost.map.mapsvc.place.Place;
import vn.vnpost.map.mapsvc.place.PlaceRepository;
import vn.vnpost.map.mapsvc.place.PlaceStatus;
import vn.vnpost.map.mapsvc.place.Visibility;
import vn.vnpost.map.mapsvc.province.ProvinceRepository;
import vn.vnpost.map.mapsvc.user.CurrentUser;

/**
 * A signed-in user proposes changes to a place in five groups: basic info (name, category,
 * phone, website), address (position, house number, street, ward, province), photos,
 * opening hours and operating status. Nothing changes on the map until system 2 accepts it.
 */
@RestController
@RequestMapping("/api/places/{placeId}/suggestions")
public class SuggestionController {

    private final PlaceRepository places;
    private final ProvinceRepository provinces;
    private final EditSuggestionRepository suggestions;
    private final MediaService media;
    private final OutboxWriter outbox;
    private final CurrentUser currentUser;
    private final ObjectMapper json;

    public SuggestionController(PlaceRepository places, ProvinceRepository provinces, EditSuggestionRepository suggestions,
                                MediaService media, OutboxWriter outbox, CurrentUser currentUser, ObjectMapper json) {
        this.places = places;
        this.provinces = provinces;
        this.suggestions = suggestions;
        this.media = media;
        this.outbox = outbox;
        this.currentUser = currentUser;
        this.json = json;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    @Transactional
    public Submitted create(@PathVariable String placeId, @Valid @RequestBody NewSuggestion body) {
        long userId = currentUser.requireId();
        Place place = places.findByPublicIdAndVisibility(placeId, Visibility.PUBLISHED)
                .orElseThrow(() -> new NotFoundException("Place " + placeId + " not found"));

        Map<String, Map<String, Object>> diff = diff(place, body.changes());
        boolean hasMedia = body.mediaIds() != null && !body.mediaIds().isEmpty();
        if (diff.isEmpty() && !hasMedia) {
            throw new IllegalArgumentException("Nothing to change");
        }
        EditSuggestion suggestion = suggestions.save(new EditSuggestion(place.getId(), userId, toJson(diff)));
        long pid = place.getId();
        long sid = suggestion.getId();
        media.attach(userId, body.mediaIds(), m -> m.attachToSuggestion(pid, sid));

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("suggestionId", sid);
        payload.put("placeId", place.getPublicId());
        payload.put("userId", userId);
        payload.put("changes", diff);
        payload.put("mediaIds", hasMedia ? body.mediaIds() : List.of());
        outbox.write(OutboxWriter.SUGGESTION_CREATED, "SUGGESTION", sid, payload);
        return new Submitted(sid, "PENDING", diff.keySet().stream().toList());
    }

    /** Keeps only fields that actually change, with their current and proposed values. */
    private Map<String, Map<String, Object>> diff(Place p, Changes c) {
        Map<String, Map<String, Object>> d = new LinkedHashMap<>();
        if (c == null) {
            return d;
        }
        if (c.category() != null) {
            Categories.requireValid(c.category());
        }
        if (c.provinceCode() != null && !provinces.existsById(c.provinceCode())) {
            throw new IllegalArgumentException("Unknown province: " + c.provinceCode());
        }
        if (c.lat() != null && (c.lat() < 8.0 || c.lat() > 23.5) || c.lng() != null && (c.lng() < 102.0 || c.lng() > 110.0)) {
            throw new IllegalArgumentException("Position is outside Vietnam");
        }
        OpeningHours.validate(c.openingHours());
        put(d, "name", p.getName(), c.name());
        put(d, "category", p.getCategory(), c.category());
        put(d, "phone", p.getPhone(), c.phone());
        put(d, "website", p.getWebsite(), c.website());
        put(d, "lat", p.getLat(), c.lat());
        put(d, "lng", p.getLng(), c.lng());
        put(d, "houseNumber", p.getHouseNumber(), c.houseNumber());
        put(d, "street", p.getStreet(), c.street());
        put(d, "wardName", p.getWardName(), c.wardName());
        put(d, "provinceCode", p.getProvinceCode(), c.provinceCode());
        if (c.openingHours() != null) {
            put(d, "openingHours", OpeningHours.fromJson(json, p.getOpeningHours()), c.openingHours());
        }
        put(d, "status", p.getStatus(), c.status());
        return d;
    }

    private static void put(Map<String, Map<String, Object>> d, String field, Object from, Object to) {
        if (to != null && !Objects.equals(from, to)) {
            Map<String, Object> change = new LinkedHashMap<>();
            change.put("from", from);
            change.put("to", to);
            d.put(field, change);
        }
    }

    private String toJson(Object o) {
        try {
            return json.writeValueAsString(o);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException(ex);
        }
    }

    public record Changes(String name, String category, String phone, String website, Double lat, Double lng,
                          String houseNumber, String street, String wardName, String provinceCode,
                          List<OpeningHours.Slot> openingHours, PlaceStatus status) {
    }

    public record NewSuggestion(@NotNull @Valid Changes changes, List<Long> mediaIds) {
    }

    public record Submitted(long id, String state, List<String> fields) {
    }
}
