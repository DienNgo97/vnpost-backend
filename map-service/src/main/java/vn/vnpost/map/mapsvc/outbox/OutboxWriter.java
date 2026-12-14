package vn.vnpost.map.mapsvc.outbox;

import java.util.Map;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

/** Records an event for system 2 inside the caller's transaction. */
@Component
public class OutboxWriter {

    public static final String PLACE_CREATED = "PLACE_CREATED";
    public static final String REVIEW_CREATED = "REVIEW_CREATED";
    public static final String SUGGESTION_CREATED = "SUGGESTION_CREATED";

    private final OutboxRepository repository;
    private final ObjectMapper json;

    public OutboxWriter(OutboxRepository repository, ObjectMapper json) {
        this.repository = repository;
        this.json = json;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void write(String eventType, String aggregateType, long aggregateId, Map<String, Object> payload) {
        try {
            repository.save(new OutboxEvent(eventType, aggregateType, aggregateId, json.writeValueAsString(payload)));
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Cannot serialise outbox payload", ex);
        }
    }
}
