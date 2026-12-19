package com.overunderleague.controller;

import com.overunderleague.core.schedule.NbaScheduleProvider;
import com.overunderleague.core.standing.NbaStandingsProvider;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.skyscreamer.jsonassert.JSONAssert;
import org.skyscreamer.jsonassert.JSONCompareMode;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ClassPathResource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.ResourceAccessException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.fail;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Pins the HTTP behaviour the Angular page and DigitalOcean rely on, so dependency upgrades
 * (e.g. Jackson 3 in Spring Boot 4) can't change it unnoticed.
 *
 * <p>JSON is compared with JSONAssert in STRICT mode: every field, value, null and array order must
 * match, but numbers are compared by value, so textual formatting ({@code 1.0} vs {@code 1}),
 * whitespace and object key order are not pinned.
 *
 * <p>Fixtures live in {@code src/test/resources/api-contract}. To re-record them deliberately,
 * run with {@code -DrecordContract=true}.
 */
@SpringBootTest
@AutoConfigureMockMvc
class ApiContractTest {

	private static final Path FIXTURE_DIR = Path.of("src/test/resources/api-contract");

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private NbaStandingsProvider nbaStandingsProvider;

	@MockitoBean
	private NbaScheduleProvider nbaScheduleProvider;

	@BeforeEach
	void stubStandings() {
		when(nbaStandingsProvider.getStandings()).thenReturn(StubStandings.thirtyTeams());
		when(nbaScheduleProvider.getGames(LocalDate.of(2026, 12, 19))).thenReturn(StubSchedule.dec19());
	}

	@Test
	void userScoresMatchContract() throws Exception {
		String body = getOk("/api/user-scores");
		JSONAssert.assertEquals(fixture("user-scores.json", pretty(body)), body, JSONCompareMode.STRICT);
	}

	@Test
	void overUnderTeamsMatchContract() throws Exception {
		String body = getOk("/api/over-under-teams");
		JSONAssert.assertEquals(fixture("over-under-teams.json", pretty(body)), body, JSONCompareMode.STRICT);
	}

	@Test
	void upcomingGamesMatchContract() throws Exception {
		String body = getOk("/api/upcoming-games?date=2026-12-19");
		JSONAssert.assertEquals(fixture("upcoming-games.json", pretty(body)), body, JSONCompareMode.STRICT);
	}

	@Test
	void badDateIs400() throws Exception {
		mockMvc.perform(get("/api/upcoming-games?date=19-12-2026"))
				.andExpect(status().isBadRequest());
	}

	@Test
	void scheduleFailureIs503() throws Exception {
		when(nbaScheduleProvider.getGames(any())).thenThrow(new ResourceAccessException("Bell Media is down"));

		mockMvc.perform(get("/api/upcoming-games?date=2026-12-19"))
				.andExpect(status().isServiceUnavailable());
	}

	@Test
	void playerSelectionsMatchContract() throws Exception {
		String body = mockMvc.perform(get("/api/reports/player-selections"))
				.andExpect(status().isOk())
				.andExpect(content().contentTypeCompatibleWith("text/plain"))
				.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
		assertThat(body).isEqualTo(fixture("player-selections.txt", body));
	}

	@Test
	void unknownPathFallsBackToIndex() throws Exception {
		mockMvc.perform(get("/standings/some/deep/link"))
				.andExpect(status().isOk())
				.andExpect(content().string(org.hamcrest.Matchers.containsString("<app-root")));
	}

	@Test
	void staticFilesAreServedAsThemselves() throws Exception {
		byte[] favicon = mockMvc.perform(get("/favicon.ico"))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsByteArray();
		assertThat(favicon).isEqualTo(new ClassPathResource("static/favicon.ico").getContentAsByteArray());
	}

	@Test
	void healthIsUp() throws Exception {
		mockMvc.perform(get("/actuator/health"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("UP"));
	}

	@Test
	void infoHasBuildVersion() throws Exception {
		mockMvc.perform(get("/actuator/info"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.build.version").value("2.1.0"));
	}

	private String getOk(String path) throws Exception {
		return mockMvc.perform(get(path))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
	}

	private static String pretty(String json) throws org.json.JSONException {
		String trimmed = json.trim();
		return (trimmed.startsWith("{") ? new JSONObject(trimmed).toString(2) : new JSONArray(trimmed).toString(2)) + "\n";
	}

	/**
	 * Returns the stored fixture. In record mode, stores {@code actual} instead and fails the test.
	 */
	private static String fixture(String name, String actual) throws IOException {
		if (Boolean.getBoolean("recordContract")) {
			Files.createDirectories(FIXTURE_DIR);
			Files.writeString(FIXTURE_DIR.resolve(name), actual, StandardCharsets.UTF_8);
			fail("recorded " + name);
		}
		return new ClassPathResource("api-contract/" + name).getContentAsString(StandardCharsets.UTF_8);
	}
}
