package vn.vnpost.map.mapsvc.place;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import vn.vnpost.map.mapsvc.media.MediaService;
import vn.vnpost.map.mapsvc.outbox.OutboxWriter;
import vn.vnpost.map.mapsvc.province.ProvinceRepository;
import vn.vnpost.map.mapsvc.user.CurrentUser;

/** A signed-in user adds a new place. It stays hidden (PENDING) until a reviewer approves it in system 2. */
@RestController
@RequestMapping("/api")
public class NewPlaceController {

    private final PlaceRepository places;
    private final ProvinceRepository provinces;
    private final PlaceRevisionWriter revisions;
    private final OutboxWriter outbox;
    private final MediaService media;
    private final CurrentUser currentUser;
    private final ObjectMapper json;

    public NewPlaceController(PlaceRepository places, ProvinceRepository provinces, PlaceRevisionWriter revisions,
                              OutboxWriter outbox, MediaService media, CurrentUser currentUser, ObjectMapper json) {
        this.places = places;
        this.provinces = provinces;
        this.revisions = revisions;
        this.outbox = outbox;
        this.media = media;
        this.currentUser = currentUser;
        this.json = json;
    }

    @GetMapping("/categories")
    public Map<String, String> categories() {
        return Categories.ALL;
    }

    @PostMapping("/places")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @Transactional
    public Submitted create(@Valid @RequestBody NewPlaceRequest body) {
        long userId = currentUser.requireId();
        Categories.requireValid(body.category());
        if (!provinces.existsById(body.provinceCode())) {
            throw new IllegalArgumentException("Unknown province: " + body.provinceCode());
        }
        OpeningHours.validate(body.openingHours());

        Place place = new Place("TMP-" + java.util.UUID.randomUUID().toString().substring(0, 8), body.name().trim(),
                body.category(), body.lat(), body.lng(), body.provinceCode());
        place.setAddress(body.houseNumber(), body.street(), body.wardName());
        place.setPhone(body.phone());
        place.setWebsite(body.website());
        place.setOpeningHours(OpeningHours.toJson(json, body.openingHours()));
        place.setStatus(body.status() == null ? PlaceStatus.OPEN : body.status());
        place.setVisibility(Visibility.PENDING);
        place.setCreatedByUserId(userId);
        place = places.saveAndFlush(place);
        place.setPublicId(String.format("VNP-%06d", place.getId()));
        places.flush();

        long placeId = place.getId();
        media.attach(userId, body.mediaIds(), m -> m.attachToPlace(placeId));
        revisions.record(place, "USER_CREATED", "user:" + userId);

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("placeId", place.getPublicId());
        payload.put("userId", userId);
        payload.put("name", place.getName());
        payload.put("category", place.getCategory());
        payload.put("lat", place.getLat());
        payload.put("lng", place.getLng());
        payload.put("mediaIds", body.mediaIds() == null ? List.of() : body.mediaIds());
        outbox.write(OutboxWriter.PLACE_CREATED, "PLACE", placeId, payload);
        return new Submitted(place.getPublicId(), "PENDING");
    }

    public record NewPlaceRequest(
            @NotBlank @Size(max = 200) String name,
            @NotBlank String category,
            @Pattern(regexp = "^[0-9+ ]{8,20}$", message = "phone must be 8-20 digits") String phone,
            @Size(max = 255) @Pattern(regexp = "^https?://.*", message = "website must start with http:// or https://") String website,
            @NotNull @DecimalMin("8.0") @DecimalMax("23.5") Double lat,
            @NotNull @DecimalMin("102.0") @DecimalMax("110.0") Double lng,
            @Size(max = 30) String houseNumber,
            @Size(max = 150) String street,
            @Size(max = 100) String wardName,
            @NotBlank String provinceCode,
            List<OpeningHours.Slot> openingHours,
            PlaceStatus status,
            List<Long> mediaIds) {
    }

    public record Submitted(String id, String state) {
    }
}
