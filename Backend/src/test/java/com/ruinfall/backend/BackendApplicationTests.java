package com.ruinfall.backend;

import com.ruinfall.backend.model.Player;
import com.ruinfall.backend.repository.LevelTimeRepository;
import com.ruinfall.backend.repository.PlayerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@ActiveProfiles("test")
@TestPropertySource(locations = "classpath:application-test.properties")
class BackendApplicationTests {

    private static final Pattern PLAYER_ID_PATTERN = Pattern.compile("\"playerId\"\\s*:\\s*\"([^\"]+)\"");

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private PlayerRepository playerRepository;

    @Autowired
    private LevelTimeRepository levelTimeRepository;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
        levelTimeRepository.deleteAll();
        playerRepository.deleteAll();
    }

    @Test
    void healthEndpointReturnsUp() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void registerAndDuplicateUsernameRejection() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"CavernRunner\",\"password\":\"secret123\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.playerId").isNotEmpty())
                .andExpect(jsonPath("$.username").value("CavernRunner"));

        Player saved = playerRepository.findByUsernameIgnoreCase("CavernRunner").orElseThrow();
        assertNotEquals("secret123", saved.getPasswordHash());
        assertTrue(saved.getPasswordHash().startsWith("$2"));

        // Duplicate username (case-insensitive)
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"cavernrunner\",\"password\":\"anotherpass\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").isNotEmpty());

        // Blank username and short password validation
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"   \",\"password\":\"secret123\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").isNotEmpty());

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"ValidUser\",\"password\":\"123\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").isNotEmpty());
    }

    @Test
    void loginSuccessAndInvalidCredentials() throws Exception {
        String regBody = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"MantisSlayer\",\"password\":\"swordfish\"}"))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        String expectedPlayerId = extractField(regBody, PLAYER_ID_PATTERN);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"MantisSlayer\",\"password\":\"swordfish\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.playerId").value(expectedPlayerId))
                .andExpect(jsonPath("$.username").value("MantisSlayer"));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"MantisSlayer\",\"password\":\"wrongpass\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Invalid username or password"));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"NonExistent\",\"password\":\"wrongpass\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Invalid username or password"));
    }

    @Test
    void submitTimeTracksPersonalBestAndRank() throws Exception {
        String playerId = registerPlayer("DragonHunter", "dragon99");

        // First submission -> new personal best, rank 1
        mockMvc.perform(post("/api/leaderboard/submit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"playerId\":\"" + playerId + "\",\"levelId\":\"STAGE_2_FAKE_DRAGON\",\"completionTimeMs\":45200}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.entryId").isNotEmpty())
                .andExpect(jsonPath("$.levelId").value("STAGE_2_FAKE_DRAGON"))
                .andExpect(jsonPath("$.completionTimeMs").value(45200))
                .andExpect(jsonPath("$.personalBestMs").value(45200))
                .andExpect(jsonPath("$.isNewPersonalBest").value(true))
                .andExpect(jsonPath("$.rank").value(1));

        // Slower submission -> NOT new personal best
        mockMvc.perform(post("/api/leaderboard/submit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"playerId\":\"" + playerId + "\",\"levelId\":\"STAGE_2_FAKE_DRAGON\",\"completionTimeMs\":51000}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.completionTimeMs").value(51000))
                .andExpect(jsonPath("$.personalBestMs").value(45200))
                .andExpect(jsonPath("$.isNewPersonalBest").value(false))
                .andExpect(jsonPath("$.rank").value(1));

        // Faster submission -> IS new personal best
        mockMvc.perform(post("/api/leaderboard/submit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"playerId\":\"" + playerId + "\",\"levelId\":\"STAGE_2_FAKE_DRAGON\",\"completionTimeMs\":39100}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.completionTimeMs").value(39100))
                .andExpect(jsonPath("$.personalBestMs").value(39100))
                .andExpect(jsonPath("$.isNewPersonalBest").value(true))
                .andExpect(jsonPath("$.rank").value(1));
    }

    @Test
    void leaderboardReturnsDistinctBestPerPlayerSortedAscendingWithOptionalPlayerBest() throws Exception {
        String p1 = registerPlayer("Alpha", "pass1234");
        String p2 = registerPlayer("Beta", "pass1234");
        String p3 = registerPlayer("Gamma", "pass1234");

        // Alpha: 30s and 22s (best 22s)
        submitTime(p1, "STAGE_1_TUTORIAL", 30000);
        submitTime(p1, "STAGE_1_TUTORIAL", 22000);

        // Beta: 18.5s (best 18.5s)
        submitTime(p2, "STAGE_1_TUTORIAL", 18500);

        // Gamma: 40s and 35s (best 35s), plus a Stage 2 run that must NOT bleed into Stage 1
        submitTime(p3, "STAGE_1_TUTORIAL", 40000);
        submitTime(p3, "STAGE_1_TUTORIAL", 35000);
        submitTime(p3, "STAGE_2_FAKE_DRAGON", 12000);

        // Top 2 with playerId = Gamma (rank 3)
        mockMvc.perform(get("/api/leaderboard/STAGE_1_TUTORIAL")
                        .param("limit", "2")
                        .param("playerId", p3))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.levelId").value("STAGE_1_TUTORIAL"))
                .andExpect(jsonPath("$.entries.length()").value(2))
                .andExpect(jsonPath("$.entries[0].rank").value(1))
                .andExpect(jsonPath("$.entries[0].username").value("Beta"))
                .andExpect(jsonPath("$.entries[0].completionTimeMs").value(18500))
                .andExpect(jsonPath("$.entries[1].rank").value(2))
                .andExpect(jsonPath("$.entries[1].username").value("Alpha"))
                .andExpect(jsonPath("$.entries[1].completionTimeMs").value(22000))
                .andExpect(jsonPath("$.playerBest.playerId").value(p3))
                .andExpect(jsonPath("$.playerBest.username").value("Gamma"))
                .andExpect(jsonPath("$.playerBest.completionTimeMs").value(35000))
                .andExpect(jsonPath("$.playerBest.rank").value(3));
    }

    private String registerPlayer(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        return extractField(result.getResponse().getContentAsString(), PLAYER_ID_PATTERN);
    }

    private void submitTime(String playerId, String levelId, long ms) throws Exception {
        mockMvc.perform(post("/api/leaderboard/submit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"playerId\":\"" + playerId + "\",\"levelId\":\"" + levelId + "\",\"completionTimeMs\":" + ms + "}"))
                .andExpect(status().isCreated());
    }

    private static String extractField(String json, Pattern pattern) {
        Matcher m = pattern.matcher(json);
        assertTrue(m.find(), "Expected pattern " + pattern + " in JSON: " + json);
        return m.group(1);
    }
}
