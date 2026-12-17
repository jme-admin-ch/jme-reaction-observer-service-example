package ch.admin.bit.jeap.jme.reactionobserver.test;

import ch.admin.bit.jeap.jme.test.BootServiceSpringIntegrationTestBase;
import ch.admin.bit.jeap.reaction.observer.service.test.model.TestObservation;
import ch.admin.bit.jeap.reaction.observer.service.test.model.TestReaction;
import io.restassured.path.json.JsonPath;
import io.restassured.response.Response;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

/**
 * Starts the real, packaged jme-reaction-observer-service and reports reactions to its HTTP input
 * ({@code PUT /api/reaction-reports/{reportId}}), as a service without jEAP Messaging does, with a token of the
 * reporting client of the OAuth mock server (role {@code jme_@reactions_#report}). Verifies that the reported
 * reactions are served by the REST API and the MCP server like reactions reported as events, and what a reporter
 * gets back when the service refuses a report.
 * <p>
 * The test posts the reports itself, as {@link ReactionObserverExampleIT} publishes the events itself.
 */
class ReactionReportIT extends BootServiceSpringIntegrationTestBase {

    private static final List<Integer> SERVICE_PORTS = reserveFreePorts(2);
    private static final int AUTH_PORT = SERVICE_PORTS.getFirst();
    private static final int SERVICE_PORT = SERVICE_PORTS.get(1);
    private static final String SERVICE = "jme-reaction-observer-service";
    private static final String AUTH_BASE_URL = "http://localhost:" + AUTH_PORT + "/jme-reaction-observer-auth-scs";
    private static final String HOST_URL = "http://localhost:" + SERVICE_PORT;
    private static final String BASE_URL = HOST_URL + "/" + SERVICE;

    // The client of the OAuth mock server that reports, named after the service that will report with it
    private static final String REPORTING_CLIENT = "jme-ros-no-messaging";
    // The reaction model version from which on the Reaction Observer Library observes REST calls
    private static final int REACTION_MODEL_VERSION_WITH_HTTP = 2;

    private String reportToken;
    private String readToken;
    private String writeToken;

    @BeforeAll
    static void startServices() throws Exception {
        startService("jme-reaction-observer-auth-scs", AUTH_BASE_URL, Map.of(
                "server.port", String.valueOf(AUTH_PORT),
                "mockserver.base-url", AUTH_BASE_URL));
        startService(SERVICE, BASE_URL, Map.of(
                "server.port", String.valueOf(SERVICE_PORT),
                "jeap.security.oauth2.resourceserver.authorization-server.issuer", AUTH_BASE_URL,
                "jeap.security.oauth2.resourceserver.authorization-server.jwk-set-uri",
                AUTH_BASE_URL + "/.well-known/jwks.json",
                // the URL MCP clients connect to, which contains the port
                "jeap.mcp.security.resource-uri", BASE_URL + "/mcp"));
    }

    @BeforeEach
    void fetchTokens() {
        reportToken = fetchAccessToken(AUTH_BASE_URL, REPORTING_CLIENT, "secret");
        readToken = fetchAccessToken(AUTH_BASE_URL, "jme-reaction-observer-reader", "secret");
        writeToken = fetchAccessToken(AUTH_BASE_URL, "jme-reaction-observer-operator", "secret");
    }

    @Test
    void reportedReactionIsServedByTheApiLikeAReactionReportedAsEvents() {
        // given: a reaction to a REST request that publishes an event and calls an HTTP operation of another
        // service, observed by reaction model version 2
        String system = "jme-http-example-" + UUID.randomUUID();
        String component = "jme-http-reporting-service-" + UUID.randomUUID();
        String provider = "jme-http-provider-service-" + UUID.randomUUID();
        TestReaction reaction = new TestReaction(
                TestObservation.ofHttpRequest(component, "POST", "/api/orders"),
                List.of(TestObservation.ofEvent("MyDomainEvent"),
                        TestObservation.ofHttpRequest(provider, "GET", "/api/products/{}")),
                "reaction-" + UUID.randomUUID());
        Instant end = Instant.now();
        Instant start = end.minusSeconds(300);

        // when: the reaction is reported over HTTP, counted three times and with its definition
        ReactionReports.put(BASE_URL, ReactionReports.report(system, component, start, end,
                        List.of(ReactionReports.entry(reaction, 3, REACTION_MODEL_VERSION_WITH_HTTP))), reportToken)
                .then().statusCode(204);

        // then: the component is known at once, as after a reaction-identified event
        assertThat(getComponentNames()).contains(component);

        // and: once aggregated and built into the graph, the API v2 shows the reaction whole, with its count and
        // reaction model version, and the statistics the day it was observed
        String reactionInApiV2 = component + " POST /api/orders -> {MyDomainEvent, " + provider + " GET /api/products/{}}";
        String observationDay = observationDayOf(start);
        await().atMost(Duration.ofMinutes(1)).pollInterval(Duration.ofSeconds(3)).untilAsserted(() -> {
            triggerAggregation(observationDay);
            JsonPath apiV2 = getGraph("/api/v2/graphs/components/{component}", component);
            assertThat(ReactionGraphs.ofApiV2(apiV2)).containsExactly(reactionInApiV2);
            assertThat(apiV2.getInt("graph.nodes.find { it.nodeType == 'REACTION' }.median")).isEqualTo(3);
            assertThat(apiV2.getInt("graph.nodes.find { it.nodeType == 'REACTION' }.reactionModelVersion"))
                    .isEqualTo(REACTION_MODEL_VERSION_WITH_HTTP);
            assertThat(getLastObservationDatePerComponent()).containsEntry(component, observationDay);
        });
    }

    @Test
    void countsOfAKnownReactionAreStored_andARepeatedReportIsCountedOnce() {
        // given: a reaction reported with its definition and two counts
        String system = "jme-http-example-" + UUID.randomUUID();
        String component = "jme-http-reporting-service-" + UUID.randomUUID();
        TestReaction reaction = new TestReaction(
                TestObservation.ofEvent("MyDomainEvent"),
                List.of(TestObservation.ofCommand("MyCommand")),
                "reaction-" + UUID.randomUUID());
        Instant now = Instant.now();
        ReactionReports.put(BASE_URL, ReactionReports.report(system, component, now.minusSeconds(600), now.minusSeconds(300),
                        List.of(ReactionReports.entry(reaction, 2, REACTION_MODEL_VERSION_WITH_HTTP))), reportToken)
                .then().statusCode(204);

        // when: the next interval counts the known reaction five times, without its definition, and the reporter
        // repeats that report, e.g. because it did not get the answer to the first attempt
        ReactionReports.Report nextInterval = ReactionReports.report(system, component, now.minusSeconds(300), now,
                List.of(ReactionReports.countOnly(reaction.id(), 5, REACTION_MODEL_VERSION_WITH_HTTP)));
        ReactionReports.put(BASE_URL, nextInterval, reportToken).then().statusCode(204);
        ReactionReports.put(BASE_URL, nextInterval, reportToken).then().statusCode(204);

        // then: the counts of today are those of both intervals, the repeated report counted once
        try (ReactionObserverMcp mcp = ReactionObserverMcp.connect(HOST_URL, "/" + SERVICE + "/mcp")) {
            String anHourAgo = OffsetDateTime.now().minusHours(1).truncatedTo(ChronoUnit.SECONDS).toString();
            JsonPath recent = mcp.call("get_recent_counts", Map.of("from", anHourAgo,
                    "bucket", "1h", "groupBy", "COMPONENT", "component", component));
            assertThat(recent.getList("entries.key", String.class)).containsExactly(component);
            assertThat(recent.getLong("entries[0].total")).isEqualTo(7);
        }
    }

    @Test
    void reporterLearnsWhyAReportIsRefused() {
        Instant now = Instant.now();
        ReactionReports.Report report = ReactionReports.report("jme-http-example", "jme-http-reporting-service",
                now.minusSeconds(300), now, List.of());

        // without a token: unauthenticated
        Response withoutToken = ReactionReports.put(BASE_URL, report, null);
        withoutToken.then().statusCode(401);
        assertThat(withoutToken.header("WWW-Authenticate")).contains("Bearer");

        // the roles to read the graph and to aggregate do not allow reporting
        ReactionReports.put(BASE_URL, report, readToken).then().statusCode(403);
        ReactionReports.put(BASE_URL, report, writeToken).then().statusCode(403);

        // a report id that is not a UUID version 7 is rejected, with a problem detail and the trace id of the request
        Response randomUuid = ReactionReports.put(BASE_URL,
                new ReactionReports.Report(UUID.randomUUID().toString(), report.body()), reportToken);
        randomUuid.then().statusCode(400).contentType("application/problem+json");
        assertThat(randomUuid.jsonPath().getString("detail")).contains("reportId");
        assertThat(randomUuid.jsonPath().getString("traceId")).matches("[0-9a-f]{32}");

        // a report of a version of the format the service does not know is rejected as a whole; repeating it would
        // not help
        ReactionReports.Report unknownVersion = new ReactionReports.Report(report.id(), new HashMap<>(report.body()));
        unknownVersion.body().put("schemaVersion", ReactionReports.SCHEMA_VERSION + 1);
        Response unknownVersionAnswer = ReactionReports.put(BASE_URL, unknownVersion, reportToken);
        unknownVersionAnswer.then().statusCode(400).contentType("application/problem+json");
        assertThat(unknownVersionAnswer.jsonPath().getString("detail")).contains("schemaVersion");

        // another report under the id of a stored one is a conflict: the reporter generated an id twice
        ReactionReports.put(BASE_URL, report, reportToken).then().statusCode(204);
        ReactionReports.Report otherContent = new ReactionReports.Report(report.id(), new HashMap<>(report.body()));
        otherContent.body().put("component", "jme-http-other-service");
        ReactionReports.put(BASE_URL, otherContent, reportToken).then().statusCode(409)
                .contentType("application/problem+json");
    }

    @Test
    void httpInputIsDocumentedInAnOpenApiGroupOfItsOwn() {
        // when: the OpenAPI document of the group of the HTTP input is fetched, as the Swagger UI of the service does
        JsonPath openApi = given().baseUri(BASE_URL)
                .when().get("/api-docs/reaction-observer-service-reaction-reports")
                .then().statusCode(200)
                .extract().jsonPath();

        // then: it documents the input of reports with its schema, and nothing else
        assertThat(openApi.getString("info.version")).isEqualTo("1.0.0");
        assertThat(openApi.<String, Object>getMap("paths")).containsOnlyKeys(ReactionReports.PATH);
        assertThat(openApi.getString("paths.'" + ReactionReports.PATH + "'.put.operationId")).isNotBlank();
        assertThat(openApi.<String, Object>getMap("components.schemas")).containsKey("ReactionReportV1");
    }

    private List<String> getComponentNames() {
        return given().baseUri(BASE_URL).basePath("/api").auth().oauth2(readToken)
                .when().get("/components/names")
                .then().statusCode(200)
                .extract().jsonPath().getList("$", String.class);
    }

    private JsonPath getGraph(String path, String name) {
        return given().baseUri(BASE_URL).auth().oauth2(readToken)
                .when().get(path, name)
                .then().statusCode(200)
                .extract().jsonPath();
    }

    private void triggerAggregation(String date) {
        given().baseUri(BASE_URL).basePath("/api").auth().oauth2(writeToken)
                .when().get("/management/aggregate-data/{date}", date)
                .then().statusCode(200);
    }

    private Map<String, String> getLastObservationDatePerComponent() {
        return given().baseUri(BASE_URL).basePath("/api").auth().oauth2(readToken)
                .when().get("/statistics/last-observation-date")
                .then().statusCode(200)
                .extract().jsonPath().getMap("$", String.class, String.class);
    }

    /**
     * The day under which the Reaction Observer Service files an observation count: the day its timeframe starts, in
     * the time zone of the service, which runs on this machine.
     */
    private static String observationDayOf(Instant timeframeStart) {
        return LocalDate.ofInstant(timeframeStart, ZoneId.systemDefault()).toString();
    }
}
