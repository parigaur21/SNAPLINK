package com.snaplink.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.snaplink.entity.Url;
import com.snaplink.repository.UrlRepository;
import com.snaplink.repository.UserRepository;
import com.snaplink.service.UrlService;
import com.snaplink.util.ClickSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.IntStream;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Full stack: HTTP, security filters, services, Flyway migrations and a real SQL database. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SnapLinkApiTest {

    private static final String CHROME = "Mozilla/5.0 (Windows NT 10.0) Chrome/131.0 Safari/537.36";
    private static final String DESTINATION = "https://example.com/page";

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired UrlRepository urls;
    @Autowired UserRepository users;
    @Autowired UrlService urlService;

    private String token;

    @BeforeEach
    void startWithOneUser() throws Exception {
        urls.deleteAll();
        users.deleteAll();
        token = register("owner@example.com");
    }

    // ---- authentication -------------------------------------------------------

    @ParameterizedTest
    @ValueSource(strings = {"/urls", "/urls/1", "/urls/stats", "/users/profile"})
    void privateEndpointsNeedAToken(String path) throws Exception {
        mvc.perform(get(path)).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.status").value("error"));
        mvc.perform(get(path).header("Authorization", "Bearer forged.token.here")).andExpect(status().isUnauthorized());
    }

    @Test
    void creatingALinkNeedsAToken() throws Exception {
        mvc.perform(post("/urls").contentType(MediaType.APPLICATION_JSON).content(body(Map.of("originalUrl", DESTINATION))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void wrongPasswordAndUnknownEmailGiveTheSameAnswer() throws Exception {
        for (String email : List.of("owner@example.com", "nobody@example.com")) {
            mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                            .content(body(Map.of("email", email, "password", "wrong-password"))))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.message").value("Invalid email or password"));
        }
    }

    @Test
    void emailIsCaseInsensitive() throws Exception {
        mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("email", "OWNER@Example.com", "password", "secret12"))))
                .andExpect(status().isOk());
        mvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("name", "Copy", "email", "Owner@example.com", "password", "secret12"))))
                .andExpect(status().isConflict());
    }

    @Test
    void sessionSurvivesAnEmailChange() throws Exception {
        send(put("/users/profile"), Map.of("name", "Owner", "email", "renamed@example.com")).andExpect(status().isOk());

        mvc.perform(authed(get("/users/profile"))).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.email").value("renamed@example.com"));
    }

    // ---- links ----------------------------------------------------------------

    @Test
    void createsAndFollowsALink() throws Exception {
        JsonNode link = createLink(Map.of("originalUrl", DESTINATION));

        mvc.perform(get("/" + link.get("shortCode").asText()))
                .andExpect(status().isFound())
                .andExpect(header().string("Location", DESTINATION))
                .andExpect(header().string("Cache-Control", "no-store"));
    }

    @Test
    void shortCodesAndAliasesAreCaseSensitive() throws Exception {
        createLink(Map.of("originalUrl", "https://example.com/lower", "customAlias", "promo"));
        createLink(Map.of("originalUrl", "https://example.com/upper", "customAlias", "PROMO"));

        mvc.perform(get("/promo")).andExpect(header().string("Location", "https://example.com/lower"));
        mvc.perform(get("/PROMO")).andExpect(header().string("Location", "https://example.com/upper"));
    }

    @Test
    void rejectsTakenAndReservedAliases() throws Exception {
        createLink(Map.of("originalUrl", DESTINATION, "customAlias", "mine"));

        send(post("/urls"), Map.of("originalUrl", DESTINATION, "customAlias", "mine")).andExpect(status().isConflict());
        send(post("/urls"), Map.of("originalUrl", DESTINATION, "customAlias", "Urls")).andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @ValueSource(strings = {"javascript:alert(1)", "not-a-url", "http://localhost:8080/abc"})
    void rejectsUnsafeDestinations(String destination) throws Exception {
        send(post("/urls"), Map.of("originalUrl", destination)).andExpect(status().isBadRequest());
    }

    @Test
    void anotherUserCannotReadChangeOrDeleteALink() throws Exception {
        long id = createLink(Map.of("originalUrl", DESTINATION)).get("id").asLong();
        token = register("stranger@example.com");

        mvc.perform(authed(get("/urls/" + id))).andExpect(status().isForbidden());
        mvc.perform(authed(get("/urls/" + id + "/analytics"))).andExpect(status().isForbidden());
        mvc.perform(authed(delete("/urls/" + id))).andExpect(status().isForbidden());
        send(put("/urls/" + id), Map.of("originalUrl", DESTINATION, "active", true)).andExpect(status().isForbidden());
        mvc.perform(authed(get("/urls"))).andExpect(jsonPath("$.data.content", hasSize(0)));
    }

    @Test
    void expiredAndDisabledLinksAreGoneAndNotCounted() throws Exception {
        long expired = createLink(Map.of("originalUrl", DESTINATION, "customAlias", "old")).get("id").asLong();
        Url url = urls.findById(expired).orElseThrow();
        url.setExpiresAt(Instant.now().minusSeconds(60).truncatedTo(ChronoUnit.SECONDS));
        urls.save(url);
        long disabled = createLink(Map.of("originalUrl", DESTINATION, "customAlias", "off")).get("id").asLong();
        send(put("/urls/" + disabled), Map.of("originalUrl", DESTINATION, "customAlias", "off", "active", false))
                .andExpect(status().isOk());

        mvc.perform(get("/old")).andExpect(status().isGone());
        mvc.perform(get("/off")).andExpect(status().isGone());
        mvc.perform(get("/missing")).andExpect(status().isNotFound());

        mvc.perform(authed(get("/urls/stats")))
                .andExpect(jsonPath("$.data.totalLinks").value(2))
                .andExpect(jsonPath("$.data.activeLinks").value(0))
                .andExpect(jsonPath("$.data.totalClicks").value(0));

        // An expired link can still be edited without being forced to pick a new date
        send(put("/urls/" + expired), Map.of("originalUrl", DESTINATION, "customAlias", "old",
                "expiresAt", url.getExpiresAt().toString(), "active", true)).andExpect(status().isOk());
    }

    @Test
    void searchesSortsAndPages() throws Exception {
        for (String name : List.of("alpha", "beta", "gamma")) {
            createLink(Map.of("originalUrl", "https://example.com/" + name));
        }
        mvc.perform(authed(get("/urls?search=BETA"))).andExpect(jsonPath("$.data.content", hasSize(1)));
        mvc.perform(authed(get("/urls?size=2&sortBy=originalUrl&sortDirection=asc")))
                .andExpect(jsonPath("$.data.content", hasSize(2)))
                .andExpect(jsonPath("$.data.content[0].originalUrl").value("https://example.com/alpha"))
                .andExpect(jsonPath("$.data.totalPages").value(2));
        mvc.perform(authed(get("/urls?sortBy=user.password"))).andExpect(status().isBadRequest());
    }

    @Test
    void badInputIsAClientErrorNotAServerError() throws Exception {
        mvc.perform(authed(post("/urls")).contentType(MediaType.APPLICATION_JSON).content("{broken")).andExpect(status().isBadRequest());
        mvc.perform(authed(get("/urls/not-a-number"))).andExpect(status().isBadRequest());
        mvc.perform(authed(patch("/urls/1"))).andExpect(status().isMethodNotAllowed());
    }

    // ---- clicks and analytics -------------------------------------------------

    @Test
    void countsEveryClickWhenVisitorsArriveTogether() throws Exception {
        long id = createLink(Map.of("originalUrl", DESTINATION, "customAlias", "busy")).get("id").asLong();
        ClickSource source = ClickSource.from(null, CHROME);

        try (ExecutorService pool = Executors.newFixedThreadPool(8)) {
            Callable<String> visit = () -> urlService.resolveAndRecordClick("busy", source);
            for (Future<String> result : pool.invokeAll(IntStream.range(0, 100).mapToObj(i -> visit).toList())) {
                result.get();
            }
        }

        assertEquals(100, urls.findById(id).orElseThrow().getClickCount());
    }

    @Test
    void analyticsBreaksDownClicks() throws Exception {
        long id = createLink(Map.of("originalUrl", DESTINATION, "customAlias", "tracked")).get("id").asLong();
        mvc.perform(get("/tracked").header("User-Agent", CHROME).header("Referer", "https://www.google.com/search?q=x"));
        mvc.perform(get("/tracked").header("User-Agent", CHROME).header("Referer", "https://google.com/"));
        mvc.perform(get("/tracked").header("User-Agent", "Mozilla/5.0 (iPhone) Mobile Safari/604.1"));

        mvc.perform(authed(get("/urls/" + id + "/analytics?days=7")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.link.clickCount").value(3))
                .andExpect(jsonPath("$.data.clicksInPeriod").value(3))
                .andExpect(jsonPath("$.data.clicksPerDay", hasSize(7)))
                .andExpect(jsonPath("$.data.clicksPerDay[0].clicks").value(0))
                .andExpect(jsonPath("$.data.clicksPerDay[6].clicks").value(3))
                .andExpect(jsonPath("$.data.referrers[0].label").value("google.com"))
                .andExpect(jsonPath("$.data.referrers[0].clicks").value(2))
                .andExpect(jsonPath("$.data.referrers[1].label").value("Direct"))
                .andExpect(jsonPath("$.data.devices[0].label").value("DESKTOP"))
                .andExpect(jsonPath("$.data.browsers[1].label").value("Safari"));
        mvc.perform(authed(get("/urls/" + id + "/analytics?days=1000"))).andExpect(status().isBadRequest());

        // Deleting the link removes its click history too
        mvc.perform(authed(delete("/urls/" + id))).andExpect(status().isOk());
        mvc.perform(get("/tracked")).andExpect(status().isNotFound());
    }

    // ---- helpers --------------------------------------------------------------

    private String register(String email) throws Exception {
        String response = mvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("name", "Test User", "email", email, "password", "secret12"))))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return json.readTree(response).at("/data/token").asText();
    }

    private JsonNode createLink(Map<String, Object> fields) throws Exception {
        String response = send(post("/urls"), fields)
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return json.readTree(response).get("data");
    }

    private ResultActions send(MockHttpServletRequestBuilder request, Map<String, Object> fields) throws Exception {
        return mvc.perform(authed(request).contentType(MediaType.APPLICATION_JSON).content(body(fields)));
    }

    private MockHttpServletRequestBuilder authed(MockHttpServletRequestBuilder request) {
        return request.header("Authorization", "Bearer " + token);
    }

    private String body(Map<String, Object> fields) throws Exception {
        return json.writeValueAsString(fields);
    }
}
