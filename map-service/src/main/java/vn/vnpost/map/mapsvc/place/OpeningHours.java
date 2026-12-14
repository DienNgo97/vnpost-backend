package vn.vnpost.map.mapsvc.place;

import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.List;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

/** Opening hours stored as JSON on the place row. day: 1 = Monday ... 7 = Sunday; times "HH:mm". */
public final class OpeningHours {

    public record Slot(int day, String open, String close) implements java.io.Serializable {
    }

    private static final TypeReference<List<Slot>> TYPE = new TypeReference<>() {
    };

    private OpeningHours() {
    }

    public static void validate(List<Slot> slots) {
        if (slots == null) {
            return;
        }
        if (slots.size() > 21) {
            throw new IllegalArgumentException("Too many opening-hour slots");
        }
        for (Slot s : slots) {
            if (s.day() < 1 || s.day() > 7) {
                throw new IllegalArgumentException("Opening-hours day must be 1-7");
            }
            try {
                LocalTime.parse(s.open());
                LocalTime.parse(s.close());
            } catch (DateTimeParseException | NullPointerException ex) {
                throw new IllegalArgumentException("Opening hours must use HH:mm");
            }
        }
    }

    public static String toJson(ObjectMapper json, List<Slot> slots) {
        if (slots == null) {
            return null;
        }
        try {
            return json.writeValueAsString(slots);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException(ex);
        }
    }

    public static List<Slot> fromJson(ObjectMapper json, String value) {
        if (value == null || value.isBlank()) {
            return List.of();
        }
        try {
            return json.readValue(value, TYPE);
        } catch (JsonProcessingException ex) {
            return List.of();
        }
    }
}
