package vn.vnpost.map.mapsvc;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import vn.vnpost.map.common.security.JwtService;
import vn.vnpost.map.common.security.Role;
import vn.vnpost.map.mapsvc.place.PlaceRepository;
import vn.vnpost.map.mapsvc.province.ProvinceRepository;

@SpringBootTest(properties = {
        "app.seed.enabled=true",
        "app.search.enabled=false",
        "spring.cache.type=simple",
        "spring.autoconfigure.exclude=org.springframework.boot.autoconfigure.session.SessionAutoConfiguration",
        // 32 zero bytes, base64: test-only key
        "app.security.jwt.secret=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA="
})
@AutoConfigureMockMvc
@Testcontainers
class MapServiceIntegrationTest {

    @Container
    @ServiceConnection
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.0");

    @Autowired
    MockMvc mvc;

    @Autowired
    PlaceRepository places;

    @Autowired
    ProvinceRepository provinces;

    @Autowired
    JwtService jwt;

    @Test
    void seedsThirtyFourProvincesAndOneThousandPlaces() {
        org.assertj.core.api.Assertions.assertThat(provinces.count()).isEqualTo(34);
        org.assertj.core.api.Assertions.assertThat(places.count()).isEqualTo(1000);
    }

    @Test
    void guestCanListMarkersInsideABox() throws Exception {
        // Box around Hanoi
        mvc.perform(get("/api/places").param("minLat", "20.9").param("maxLat", "21.2")
                        .param("minLng", "105.7").param("maxLng", "106.0").param("limit", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(5)))
                .andExpect(jsonPath("$[0].id").exists());
    }

    @Test
    void guestCanReadPlaceDetail() throws Exception {
        mvc.perform(get("/api/places/VNP-000001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("VNP-000001"))
                .andExpect(jsonPath("$.country").value("Việt Nam"));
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

    @Test
    void writingWithoutTokenIsUnauthorized() throws Exception {
        mvc.perform(post("/api/places").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void validTokenIsAccepted() throws Exception {
        String token = jwt.issueAccessToken("user-1", List.of(Role.USER));
        mvc.perform(get("/api/ping").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void provincesArePublic() throws Exception {
        mvc.perform(get("/api/provinces")).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(34)));
    }
}
