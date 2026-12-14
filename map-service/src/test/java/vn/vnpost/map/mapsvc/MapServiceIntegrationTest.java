package vn.vnpost.map.mapsvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import vn.vnpost.map.common.security.JwtService;
import vn.vnpost.map.common.security.Role;
import vn.vnpost.map.mapsvc.auth.OtpSender;
import vn.vnpost.map.mapsvc.auth.PhoneTokenVerifier;
import vn.vnpost.map.mapsvc.outbox.OutboxEvent;
import vn.vnpost.map.mapsvc.outbox.OutboxRepository;
import vn.vnpost.map.mapsvc.place.Place;
import vn.vnpost.map.mapsvc.place.PlaceRepository;
import vn.vnpost.map.mapsvc.place.Visibility;
import vn.vnpost.map.mapsvc.province.ProvinceRepository;

@SpringBootTest(properties = {
        "app.seed.enabled=true",
        "app.search.enabled=false",
        "spring.autoconfigure.exclude=org.springframework.boot.autoconfigure.session.SessionAutoConfiguration",
        // 32 zero bytes, base64: test-only key
        "app.security.jwt.secret=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
        "app.security.rate-limit.enabled=false",
        "app.minio.endpoint=http://127.0.0.1:1",
        "app.minio.access-key=test",
        "app.minio.secret-key=testtesttest"
})
@AutoConfigureMockMvc
@Testcontainers
class MapServiceIntegrationTest {

    @Container
    @ServiceConnection
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.0");

    @Container
    @ServiceConnection(name = "redis")
    static GenericContainer<?> redis = new GenericContainer<>("redis:7-alpine").withExposedPorts(6379);

    @MockitoBean
    OtpSender otpSender;

    @MockitoBean
    PhoneTokenVerifier phoneVerifier;

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper json;

    @Autowired
    PlaceRepository places;

    @Autowired
    ProvinceRepository provinces;

    @Autowired
    OutboxRepository outbox;

    @Autowired
    JwtService jwt;

    // ---------- guest reads ----------

    @Test
    void seedsThirtyFourProvincesAndOneThousandPlaces() {
        assertThat(provinces.count()).isEqualTo(34);
        assertThat(places.findAll().stream().filter(p -> p.getVisibility() == Visibility.PUBLISHED).count())
                .isGreaterThanOrEqualTo(1000);
    }

    @Test
    void guestCanListMarkersInsideABox() throws Exception {
        mvc.perform(get("/api/places").param("minLat", "20.9").param("maxLat", "21.2")
                        .param("minLng", "105.7").param("maxLng", "106.0").param("limit", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(5)))
                .andExpect(jsonPath("$[0].id").exists());
    }

    @Test
    void guestCanReadPlaceDetailTwiceThroughTheRedisCache() throws Exception {
        for (int i = 0; i < 2; i++) {
            mvc.perform(get("/api/places/VNP-000001"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value("VNP-000001"))
                    .andExpect(jsonPath("$.country").value("Việt Nam"))
                    .andExpect(jsonPath("$.ratingCount").value(0));
        }
    }

    @Test
    void provincesArePublicAndCacheable() throws Exception {
        mvc.perform(get("/api/provinces")).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(34)));
        mvc.perform(get("/api/provinces")).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(34)));
    }

    @Test
    void unknownPlaceIsNotFound() throws Exception {
        mvc.perform(get("/api/places/VNP-999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    void searchFallsBackToMysqlAndIgnoresDiacritics() throws Exception {
        mvc.perform(get("/api/search").param("q", "buu cuc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].category").value("post_office"));
    }

    // ---------- sign-in ----------

    @Test
    void emailCodeSignInIssuesTokensAndRefreshRotates() throws Exception {
        JsonNode tokens = signInByEmail("an.nguyen@example.com");
        assertThat(tokens.at("/user/email").asText()).isEqualTo("an.nguyen@example.com");

        String refresh = tokens.get("refreshToken").asText();
        mvc.perform(post("/api/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + refresh + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").exists());
        // The same refresh token cannot be used twice.
        mvc.perform(post("/api/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + refresh + "\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void wrongEmailCodeIsRejected() throws Exception {
        mvc.perform(post("/api/auth/email/otp").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"wrong.code@example.com\"}"))
                .andExpect(status().isAccepted());
        mvc.perform(post("/api/auth/email/verify").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"wrong.code@example.com\",\"code\":\"000000\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void phoneSignInUsesTheVerifiedNumber() throws Exception {
        when(phoneVerifier.verifiedPhone("firebase-token")).thenReturn("+84901234567");
        mvc.perform(post("/api/auth/phone/verify").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idToken\":\"firebase-token\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.phone").value("+84901234567"))
                .andExpect(jsonPath("$.accessToken").exists());
    }

    // ---------- writes ----------

    @Test
    void writingWithoutTokenIsUnauthorized() throws Exception {
        mvc.perform(post("/api/places").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void staffTokenWithoutUserRoleCannotWrite() throws Exception {
        String staff = jwt.issueAccessToken("staff-1", List.of(Role.REVIEWER));
        mvc.perform(post("/api/places/VNP-000001/reviews").header("Authorization", "Bearer " + staff)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"rating\":5}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void newPlaceStaysHiddenAndQueuesAnEventForModeration() throws Exception {
        String token = signInByEmail("new.place@example.com").get("accessToken").asText();
        String body = """
                {"name":"Bưu cục Thử Nghiệm","category":"post_office","phone":"0901234567",
                 "lat":21.03,"lng":105.85,"houseNumber":"12","street":"Đường Lê Lợi",
                 "wardName":"Phường Hoàn Kiếm","provinceCode":"HNI",
                 "openingHours":[{"day":1,"open":"07:30","close":"17:00"}]}
                """;
        String response = mvc.perform(post("/api/places").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.state").value("PENDING"))
                .andReturn().getResponse().getContentAsString();
        String id = json.readTree(response).get("id").asText();
        assertThat(id).matches("VNP-\\d{6}");

        mvc.perform(get("/api/places/" + id)).andExpect(status().isNotFound());
        Place saved = places.findAll().stream().filter(p -> p.getPublicId().equals(id)).findFirst().orElseThrow();
        List<OutboxEvent> events = outbox.findByAggregateTypeAndAggregateId("PLACE", saved.getId());
        assertThat(events).extracting(OutboxEvent::getEventType).containsExactly("PLACE_CREATED");
    }

    @Test
    void newPlaceOutsideVietnamIsRejected() throws Exception {
        String token = signInByEmail("outside@example.com").get("accessToken").asText();
        mvc.perform(post("/api/places").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"X\",\"category\":\"cafe\",\"lat\":48.85,\"lng\":2.35,\"provinceCode\":\"HNI\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    @Test
    void reviewIsPendingUntilModerated() throws Exception {
        String token = signInByEmail("reviewer.user@example.com").get("accessToken").asText();
        mvc.perform(post("/api/places/VNP-000002/reviews").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"rating\":4,\"text\":\"Phục vụ nhanh\"}"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.state").value("PENDING"));
        mvc.perform(get("/api/places/VNP-000002/reviews")).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
        assertThat(outbox.findAll()).anyMatch(e -> e.getEventType().equals("REVIEW_CREATED"));
    }

    @Test
    void suggestionKeepsOnlyChangedFields() throws Exception {
        String token = signInByEmail("suggest@example.com").get("accessToken").asText();
        Place p = places.findAll().stream().filter(x -> x.getPublicId().equals("VNP-000003")).findFirst().orElseThrow();
        String body = "{\"changes\":{\"name\":\"" + p.getName() + "\",\"status\":\"TEMPORARILY_CLOSED\",\"phone\":\"0281234567\"}}";
        mvc.perform(post("/api/places/VNP-000003/suggestions").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.fields", hasSize(p.getStatus().name().equals("TEMPORARILY_CLOSED") ? 1 : 2)));
    }

    @Test
    void emptySuggestionIsRejected() throws Exception {
        String token = signInByEmail("empty.suggest@example.com").get("accessToken").asText();
        mvc.perform(post("/api/places/VNP-000004/suggestions").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"changes\":{}}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void uploadTicketIsSignedForAllowedTypesOnly() throws Exception {
        String token = signInByEmail("upload@example.com").get("accessToken").asText();
        mvc.perform(post("/api/media/uploads").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"contentType\":\"image/jpeg\",\"sizeBytes\":120000}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.mediaId").exists())
                .andExpect(jsonPath("$.uploadUrl").value(org.hamcrest.Matchers.containsString("X-Amz-Signature")));
        mvc.perform(post("/api/media/uploads").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"contentType\":\"application/pdf\",\"sizeBytes\":1000}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/media/uploads").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"contentType\":\"image/png\",\"sizeBytes\":6000000}"))
                .andExpect(status().isBadRequest());
    }

    private JsonNode signInByEmail(String email) throws Exception {
        AtomicReference<String> code = new AtomicReference<>();
        doAnswer(inv -> {
            code.set(inv.getArgument(1));
            return null;
        }).when(otpSender).send(eq(email), anyString());
        mvc.perform(post("/api/auth/email/otp").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\"}"))
                .andExpect(status().isAccepted());
        String response = mvc.perform(post("/api/auth/email/verify").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"code\":\"" + code.get() + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(response);
    }
}
