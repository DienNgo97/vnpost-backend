package vn.vnpost.map.mapsvc.place;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

/** Saves a full JSON snapshot of a place after each change (used later by Super Admin restore). */
@Component
public class PlaceRevisionWriter {

    private final PlaceRevisionRepository repository;
    private final ObjectMapper json;

    public PlaceRevisionWriter(PlaceRevisionRepository repository, ObjectMapper json) {
        this.repository = repository;
        this.json = json;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void record(Place p, String reason, String changedBy) {
        Map<String, Object> s = new LinkedHashMap<>();
        s.put("id", p.getPublicId());
        s.put("name", p.getName());
        s.put("category", p.getCategory());
        s.put("phone", p.getPhone());
        s.put("website", p.getWebsite());
        s.put("lat", p.getLat());
        s.put("lng", p.getLng());
        s.put("houseNumber", p.getHouseNumber());
        s.put("street", p.getStreet());
        s.put("wardName", p.getWardName());
        s.put("provinceCode", p.getProvinceCode());
        s.put("openingHours", p.getOpeningHours());
        s.put("status", p.getStatus());
        s.put("visibility", p.getVisibility());
        try {
            repository.save(new PlaceRevision(p.getId(), p.getVersion(), json.writeValueAsString(s), reason, changedBy));
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
