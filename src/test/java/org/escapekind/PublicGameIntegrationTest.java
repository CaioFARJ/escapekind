package org.escapekind;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.escapekind.dto.EventRequestDTO;
import org.escapekind.dto.SessionResponseDTO;
import org.escapekind.repository.AdminRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.http.MediaType.TEXT_HTML;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:public_game;DB_CLOSE_DELAY=-1")
@ActiveProfiles("test")
@AutoConfigureMockMvc
class PublicGameIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired AdminRepository admins;

    @Test
    void homeForwardsToTheEnglishServerGame() throws Exception {
        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("/en.html"));
        mvc.perform(get("/en.html"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(TEXT_HTML))
                .andExpect(content().string(containsString("lang=\"en\"")))
                .andExpect(content().string(containsString("data-backend=\"spring\"")));
    }

    @Test
    void theLocalDemoAndItsAssetsArePublic() throws Exception {
        mvc.perform(get("/demo.html"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(TEXT_HTML))
                .andExpect(content().string(containsString("lang=\"en\"")))
                .andExpect(content().string(not(containsString("data-backend=\"spring\""))));
        for (String path : new String[]{"/js/english.js", "/js/engine.js", "/js/demo.js", "/css/demo.css"}) {
            mvc.perform(get(path)).andExpect(status().isOk());
        }
        mvc.perform(get("/narrative.json"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.chapters").isNotEmpty());
    }

    @Test
    void aFreshDatabaseHasNoAdministratorByDefault() {
        assertThat(admins.count()).isZero();
    }

    @Test
    void adminHistoryAndStatisticsRequireAuthentication() throws Exception {
        mvc.perform(get("/api/admin/sessions")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/stats")).andExpect(status().isUnauthorized());
    }

    @Test
    void aFinishedGameAppearsInTheRankingWithoutItsSessionIdentifier() throws Exception {
        byte[] created = mvc.perform(post("/api/sessions")
                        .contentType(APPLICATION_JSON).content("{\"nickname\":\"Player7\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsByteArray();
        UUID id = json.readValue(created, SessionResponseDTO.class).sessionId();

        choose(id, "c1_s1", "DEFEND", 3);
        choose(id, "chapter2_start", "SUPPORT", 5);
        choose(id, "chapter3_start", "REPORT", 6);
        mvc.perform(get("/api/sessions/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.safeSupportScore").value(6))
                .andExpect(jsonPath("$.finalReached").value("IN_PROGRESS"));
        mvc.perform(get("/api/ranking"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());

        mvc.perform(post("/api/sessions/{id}/finish", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.finalScore").value(6))
                .andExpect(jsonPath("$.finalReached").value("NEUTRAL"));
        mvc.perform(get("/api/ranking"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nickname").value("Player7"))
                .andExpect(jsonPath("$[0].safeSupportScore").value(6))
                .andExpect(jsonPath("$[0].sessionId").doesNotExist())
                .andExpect(content().string(not(containsString(id.toString()))));
    }

    private void choose(UUID id, String node, String action, int score) throws Exception {
        var event = new EventRequestDTO(id, node, action, "NARRATIVE_CHOICE");
        mvc.perform(post("/api/events").contentType(APPLICATION_JSON).content(json.writeValueAsBytes(event)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalScore").value(score));
    }
}
