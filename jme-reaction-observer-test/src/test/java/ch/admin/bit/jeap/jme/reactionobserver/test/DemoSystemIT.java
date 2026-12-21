package ch.admin.bit.jeap.jme.reactionobserver.test;

import ch.admin.bit.jeap.jme.reactionobserver.event.order.checked.JmeRosOrderCheckResult;
import ch.admin.bit.jeap.jme.reactionobserver.test.ReactionIdentifications.Report;
import ch.admin.bit.jeap.jme.test.BootServiceSpringIntegrationTestBase;
import io.restassured.http.ContentType;
import io.restassured.path.json.JsonPath;
import io.restassured.response.Response;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;

import java.time.Duration;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static ch.admin.bit.jeap.jme.reactionobserver.event.order.checked.JmeRosOrderCheckResult.ACCEPTED;
import static ch.admin.bit.jeap.jme.reactionobserver.event.order.checked.JmeRosOrderCheckResult.REJECTED;
import static ch.admin.bit.jeap.jme.reactionobserver.event.order.checked.JmeRosOrderCheckResult.REVIEW_REQUIRED;
import static io.restassured.RestAssured.given;
import static java.util.Map.entry;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

/**
 * End-to-end test of the demo system: starts the OAuth mock server, the Reaction Observer Service and the five services
 * of the demo system on free ports, submits orders that run through all demo cases and verifies what the Reaction
 * Observer Service sees of the resulting reaction chains.
 * <p>
 * Call chain of an order (see README):
 * <pre>
 * POST /api/orders -> jme-ros-order-service -- JmeRosOrderSubmittedEvent --> jme-ros-order-service (listener)
 *   1. GET  /api/products/{productId}                     -> jme-ros-header-only
 *   2. GET  /api/prices/{productId}                       -> jme-ros-no-messaging -> GET /api/products/{productId} -> jme-ros-header-only
 *   3. GET  /api/ratings/{partnerId} (from CHF 1000 only) -> jme-ros-external
 *   4. POST /api/partners/{partnerId}/credit-reservations -> jme-ros-partner-service -- JmeRosCreditReservedEvent -->
 *   5. -- JmeRosOrderCheckedEvent -->
 * </pre>
 * The test verifies two things separately:
 * <ol>
 *     <li>What the demo system does, independently of what is observed: the result of every order (order checked
 *     event), the requests every called endpoint has answered (per status), and which orders have reserved credit
 *     (credit reserved event).</li>
 *     <li>What the Reaction Observer Service sees of the resulting chains. The order service, the partner service and
 *     the price service observe by reaction model version 2: next to the messages, the Reaction Observer Service sees
 *     the incoming REST requests of these services as triggers and their REST calls as actions. The price service has
 *     no jEAP Messaging and reports its reactions over HTTP, the other two over Kafka. A call is named by
 *     the called service if it names its operations in the response header (partner service, product catalog, price
 *     service), and by the order service itself, by host, context and method, if it does not (external credit
 *     rating). The partner service names the trigger of a credit reservation as it names the operation to the order
 *     service, so the chain continues across the REST call; so does the price service with its price operation.</li>
 * </ol>
 * What the Reaction Observer Service sees is read through both versions of its graph API: the API v2 shows every kind
 * of interface, the API v1 messages only.
 * <p>
 * A second test shows that the order service identifies its reactions again once its identification period is over,
 * which the test shortens to a few seconds. It runs after the first one: its orders would raise the counts the first
 * test verifies.
 */
@Import({DemoSystemEvents.class, ReactionIdentifications.class})
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class DemoSystemIT extends BootServiceSpringIntegrationTestBase {

    private static final List<Integer> SERVICE_PORTS = reserveFreePorts(7);

    private static final String AUTH_SCS = "jme-reaction-observer-auth-scs";
    private static final String ROS = "jme-reaction-observer-service";
    private static final String ORDER_SERVICE = "jme-ros-order-service";
    private static final String PARTNER_SERVICE = "jme-ros-partner-service";
    private static final String HEADER_ONLY = "jme-ros-header-only";
    private static final String NO_MESSAGING = "jme-ros-no-messaging";
    private static final String EXTERNAL = "jme-ros-external";

    private static final String AUTH_BASE_URL = baseUrl(0, AUTH_SCS);
    private static final String ROS_BASE_URL = baseUrl(1, ROS);
    private static final String ROS_HOST_URL = "http://localhost:" + SERVICE_PORTS.get(1);
    private static final String ORDER_SERVICE_BASE_URL = baseUrl(2, ORDER_SERVICE);
    private static final String PARTNER_SERVICE_BASE_URL = baseUrl(3, PARTNER_SERVICE);
    private static final String HEADER_ONLY_BASE_URL = baseUrl(4, HEADER_ONLY);
    private static final String NO_MESSAGING_BASE_URL = baseUrl(5, NO_MESSAGING);
    private static final String EXTERNAL_BASE_URL = baseUrl(6, EXTERNAL);

    private static final String SERVER_PORT = "server.port";
    // Report the observed reactions every few seconds, so that the test does not wait for the default 5 minutes
    private static final String OBSERVED_EVENT_RATE = "jeap.reaction.observer.events.observed-event-rate-seconds";
    private static final String OBSERVED_EVENT_RATE_SECONDS = "3";
    // Identify the reactions again every few seconds instead of every 24 hours (default), so that the test can show it
    private static final String REIDENTIFICATION_PERIOD_PROPERTY = "jeap.reaction.observer.reidentification-period";
    private static final Duration REIDENTIFICATION_PERIOD = Duration.ofSeconds(15);

    // The reaction model version the order service, the partner service and the price service observe by
    // (jeap.reaction.observer.model-version in their application.yml)
    private static final int DEMO_REACTION_MODEL_VERSION = 2;
    // The system the services report their reactions for (jeap.messaging.kafka.system-name of the order and the
    // partner service, jeap.reaction.observer.reporting.http.system-name of the price service)
    private static final String DEMO_SYSTEM = "jme";

    private static final String ORDER_SUBMITTED = "JmeRosOrderSubmittedEvent";
    private static final String ORDER_CHECKED = "JmeRosOrderCheckedEvent";
    private static final String CREDIT_RESERVED = "JmeRosCreditReservedEvent";

    // The REST calls of the order service as the Reaction Observer Service shows them. The first three are named by
    // the called service in its response header, the last one by the order service: the external credit rating does
    // not name its operations. The services of the test run on localhost and differ in the context only.
    private static final String PRODUCT_OPERATION = HEADER_ONLY + " GET /api/products/{}";
    private static final String PRICE_OPERATION = NO_MESSAGING + " GET /api/prices/{}";
    // The reaction of the price service, reported over HTTP: a request to its price operation calls the product
    // catalog
    private static final String PRICE_CHECK = reaction(PRICE_OPERATION, PRODUCT_OPERATION);
    private static final String CREDIT_RESERVATION_OPERATION = PARTNER_SERVICE + " POST /api/partners/{}/credit-reservations";
    private static final String RATING_TARGET = "//localhost/" + EXTERNAL;
    private static final String RATING_OPERATION = RATING_TARGET + " GET /{*}";
    // The start endpoint of the order service, observed as a trigger: named like the order service would name it to a
    // caller
    private static final String ORDER_ENDPOINT = ORDER_SERVICE + " POST /api/orders";

    // The reactions of the order service: its start endpoint publishes the order submitted event, and it checks a
    // submitted order without and with the external credit rating
    private static final String ORDER_SUBMISSION = reaction(ORDER_ENDPOINT, ORDER_SUBMITTED);
    private static final String ORDER_CHECK = reaction(ORDER_SUBMITTED,
            ORDER_CHECKED, PRODUCT_OPERATION, PRICE_OPERATION, CREDIT_RESERVATION_OPERATION);
    private static final String ORDER_CHECK_WITH_RATING = reaction(ORDER_SUBMITTED,
            ORDER_CHECKED, PRODUCT_OPERATION, PRICE_OPERATION, CREDIT_RESERVATION_OPERATION, RATING_OPERATION);
    // The reaction of the partner service: the operation the order service calls publishes the credit reserved event
    private static final String CREDIT_RESERVATION = reaction(CREDIT_RESERVATION_OPERATION, CREDIT_RESERVED);
    // The API v1 shows messages only: the reactions triggered by a REST request have no trigger there, and the two
    // ways to check an order look alike
    private static final String ORDER_SUBMISSION_MESSAGES_ONLY = reaction(null, ORDER_SUBMITTED);
    private static final String ORDER_CHECK_MESSAGES_ONLY = reaction(ORDER_SUBMITTED, ORDER_CHECKED);
    private static final String CREDIT_RESERVATION_MESSAGES_ONLY = reaction(null, CREDIT_RESERVED);

    // The stage of the Reaction Observer Service (jeap.reaction.observer.mcp.stage in its application.yml), which the
    // count tools of its MCP server require
    private static final String MCP_STAGE = "local";
    // The credit reservations of all tests that succeed: four of the first test, two of the second
    private static final long CREDIT_RESERVATIONS = 6;

    // How long an event that must not arrive is waited for
    private static final Duration NO_EVENT_HOLD_TIME = Duration.ofSeconds(10);

    /**
     * Orders running through all demo cases (unit price CHF 100, credit rating from CHF 1000, credit limit CHF 5000).
     */
    private static final List<DemoCase> DEMO_CASES = List.of(
            new DemoCase("below the rating threshold", 2, false, false, ACCEPTED, true),
            new DemoCase("with credit rating", 12, false, false, ACCEPTED, true),
            new DemoCase("credit rating without response (timeout)", 12, true, false, REVIEW_REQUIRED, true),
            new DemoCase("credit limit exceeded (409)", 60, false, false, REJECTED, false),
            new DemoCase("credit reservation fails with a rollback (500)", 12, false, true, REVIEW_REQUIRED, false));

    @Autowired
    private DemoSystemEvents demoSystemEvents;

    @Autowired
    private ReactionIdentifications reactionIdentifications;

    private String readToken;
    private String writeToken;

    @BeforeAll
    static void startServices() throws Exception {
        startService(AUTH_SCS, AUTH_BASE_URL, Map.of(
                SERVER_PORT, port(0),
                "mockserver.base-url", AUTH_BASE_URL));
        startService(ROS, ROS_BASE_URL, Map.of(
                SERVER_PORT, port(1),
                "jeap.security.oauth2.resourceserver.authorization-server.issuer", AUTH_BASE_URL,
                "jeap.security.oauth2.resourceserver.authorization-server.jwk-set-uri", AUTH_BASE_URL + "/.well-known/jwks.json",
                // the URL MCP clients connect to, which contains the port
                "jeap.mcp.security.resource-uri", ROS_BASE_URL + "/mcp"));
        startService(HEADER_ONLY, HEADER_ONLY_BASE_URL, Map.of(
                SERVER_PORT, port(4)));
        startService(NO_MESSAGING, NO_MESSAGING_BASE_URL, Map.of(
                SERVER_PORT, port(5),
                OBSERVED_EVENT_RATE, OBSERVED_EVENT_RATE_SECONDS,
                // the price service reports over HTTP, to the Reaction Observer Service and with a token of the OAuth
                // mock server of the test
                "jeap.reaction.observer.reporting.http.url", ROS_BASE_URL,
                "spring.security.oauth2.client.provider.jme-auth.token-uri", AUTH_BASE_URL + "/oauth2/token",
                "jme.ros.no-messaging.product-catalog-url", HEADER_ONLY_BASE_URL));
        startService(EXTERNAL, EXTERNAL_BASE_URL, Map.of(
                SERVER_PORT, port(6),
                // longer than the read timeout of the order service
                "jme.ros.external.delay", "8s"));
        startService(PARTNER_SERVICE, PARTNER_SERVICE_BASE_URL, Map.of(
                SERVER_PORT, port(3),
                OBSERVED_EVENT_RATE, OBSERVED_EVENT_RATE_SECONDS));
        startService(ORDER_SERVICE, ORDER_SERVICE_BASE_URL, Map.of(
                SERVER_PORT, port(2),
                OBSERVED_EVENT_RATE, OBSERVED_EVENT_RATE_SECONDS,
                REIDENTIFICATION_PERIOD_PROPERTY, REIDENTIFICATION_PERIOD.toSeconds() + "s",
                "jme.ros.order-service.product-catalog-url", HEADER_ONLY_BASE_URL,
                "jme.ros.order-service.price-service-url", NO_MESSAGING_BASE_URL,
                "jme.ros.order-service.rating-service-url", EXTERNAL_BASE_URL,
                "jme.ros.order-service.partner-service-url", PARTNER_SERVICE_BASE_URL,
                // generous, because the first calls to the freshly started services are slow on a busy build agent
                "jme.ros.order-service.read-timeout", "5s"));

        // Messages published before a consumer group has its partitions would be skipped (auto.offset.reset=latest).
        // The listeners of the test itself (DemoSystemEvents) need no wait: they read their topics from the beginning
        // (auto.offset.reset=earliest), and every test run starts with a new broker.
        KafkaConsumerGroupAwaiter.waitForAssignment(ROS, "jme-reaction-identified");
        KafkaConsumerGroupAwaiter.waitForAssignment(ROS, "jme-reactions-observed");
        KafkaConsumerGroupAwaiter.waitForAssignment(ORDER_SERVICE, "jme-ros-order-submitted");
    }

    @BeforeEach
    void fetchTokens() {
        readToken = fetchAccessToken(AUTH_BASE_URL, "jme-reaction-observer-reader", "secret");
        writeToken = fetchAccessToken(AUTH_BASE_URL, "jme-reaction-observer-operator", "secret");
    }

    @Test
    @Order(1)
    void demoSystemRunsThroughAllCasesAndReactionObserverServiceSeesTheMessagesAndRestCallsOfTheChains() {
        // given/when: the first order runs through alone and identifies the reactions, then the others follow
        Map<String, DemoCase> demoCasesByOrderId = new LinkedHashMap<>();
        DemoCase firstCase = DEMO_CASES.getFirst();
        demoCasesByOrderId.put(submitOrder(firstCase), firstCase);
        awaitReactionObserverServiceKnowsThePublishingServices();
        DEMO_CASES.subList(1, DEMO_CASES.size())
                .forEach(demoCase -> demoCasesByOrderId.put(submitOrder(demoCase), demoCase));
        // and: the first demo case once more at the end. This shows nothing new, it safeguards the test: the first
        // demo case is the only one checked without the credit rating, and a reaction counted only once could get
        // lost, see awaitReactionObserverServiceKnowsThePublishingServices
        demoCasesByOrderId.put(submitOrder(firstCase), firstCase);

        // then: every order has been checked with the expected result
        await().atMost(Duration.ofMinutes(1)).untilAsserted(() -> demoCasesByOrderId.forEach((orderId, demoCase) ->
                assertThat(demoSystemEvents.orderCheckResult(orderId))
                        .as("result of the order %s", demoCase.name())
                        .contains(demoCase.expectedResult())));

        // and: the credit has been reserved (and the reservation committed) for the orders with a reservation...
        await().atMost(Duration.ofSeconds(30)).untilAsserted(() -> demoCasesByOrderId.forEach((orderId, demoCase) -> {
            if (demoCase.creditReserved()) {
                assertThat(demoSystemEvents.creditReserved(orderId)).as("credit reserved for %s", demoCase.name()).isTrue();
            }
        }));
        // ...and only for them: no credit reserved event arrives for the other orders (credit limit exceeded, rollback)
        // during a hold time. Kafka does not guarantee an order across partitions, so the absence of an event can
        // only be shown for a limited time: an event committed by mistake is published right after its commit, long
        // before the hold time ends.
        await().during(NO_EVENT_HOLD_TIME).atMost(NO_EVENT_HOLD_TIME.plusSeconds(5)).untilAsserted(() ->
                demoCasesByOrderId.forEach((orderId, demoCase) -> assertThat(demoSystemEvents.creditReserved(orderId))
                        .as("credit reserved for %s", demoCase.name())
                        .isEqualTo(demoCase.creditReserved())));

        // and: every endpoint has been called as expected: the product catalog directly and by the price service, the
        // credit rating only from CHF 1000 (including the delayed rating, which the service still answers after the
        // timeout of the order service), and the credit reservation with all its outcomes
        await().atMost(Duration.ofSeconds(30)).untilAsserted(() -> {
            assertThat(HttpServerRequests.countByStatus(HEADER_ONLY_BASE_URL, "/api/products/{productId}"))
                    .containsExactly(entry(200, 12));
            assertThat(HttpServerRequests.countByStatus(NO_MESSAGING_BASE_URL, "/api/prices/{productId}"))
                    .containsExactly(entry(200, 6));
            assertThat(HttpServerRequests.countByStatus(EXTERNAL_BASE_URL, "/api/ratings/{partnerId}"))
                    .containsExactly(entry(200, 4));
            assertThat(HttpServerRequests.countByStatus(PARTNER_SERVICE_BASE_URL, "/api/partners/{partnerId}/credit-reservations"))
                    .containsExactly(entry(201, 4), entry(409, 1), entry(500, 1));
        });

        // and: the order service has observed its REST calls as expected. The external credit rating never names its
        // operation: three ratings answered without the header, the delayed one did not answer at all. Only this
        // call without a response has failed: the check of that order is not reported as a reaction. A status of
        // 409 or 500 of the partner service is no failed call, because the partner service names its operation.
        await().atMost(Duration.ofSeconds(30)).untilAsserted(() -> {
            assertThat(ObservationMetrics.unidentifiedHttpCalls(ORDER_SERVICE_BASE_URL))
                    .containsExactly(entry("no_header", 3), entry("no_response", 1));
            assertThat(ObservationMetrics.droppedHttpCalls(ORDER_SERVICE_BASE_URL))
                    .containsExactly(entry("call_failed", 1));
        });

        // and: once observed, aggregated and built into the graph, the Reaction Observer Service sees the messages
        // and the REST calls of the chains
        await().atMost(Duration.ofMinutes(2)).pollInterval(Duration.ofSeconds(3))
                .untilAsserted(this::assertReactionObserverServiceSeesTheMessagesAndRestCallsOfTheChains);

        // and: the price service has sent its reactions over HTTP, confirmed by the Reaction Observer Service. A failed
        // attempt is not checked for: the reporter repeats it, and the counts above show that nothing was lost. The
        // reporter counts a success only once it has the answer, which may come after the graph shows the report.
        await().atMost(Duration.ofSeconds(10)).untilAsserted(() ->
                assertThat(ObservationMetrics.reports(NO_MESSAGING_BASE_URL))
                        .hasEntrySatisfying("success", reports -> assertThat(reports).isPositive()));
        // and: the API of the price service is open - the order service calls it without a token - but its Actuator
        // is not: the open security chain of the price service matches its API only
        given().baseUri(NO_MESSAGING_BASE_URL)
                .when().get("/actuator/prometheus")
                .then().statusCode(401);

        // and: neither the check of the order with the credit rating without response nor the failed (500) and the
        // rejected (409) credit reservation has been counted as a reaction
        assertFailedAndRejectedExecutionsAreNotCounted();

        // and: the index of the interfaces of the API v2 leads along the whole chain, from the start endpoint of the
        // order service to the credit reserved event of the partner service
        assertIndexOfInterfacesLeadsAlongTheWholeChain();

        // and: the services without the library report no reactions of their own: they are no components
        assertThat(getComponentNames()).doesNotContain(HEADER_ONLY, EXTERNAL);
    }

    /**
     * The order service remembers the reactions it has identified for one identification period only. Then it
     * identifies each reaction again the next time it occurs, and reports it once more, with a new idempotence id.
     * This is shown on the reaction of its start endpoint: an order identifies it, and the next order after one
     * period identifies the same reaction again, in a later period. The rules of the identification periods are
     * verified by the tests of the Reaction Observer Library.
     * <p>
     * The test starts with a wait of one period, so that the first order identifies the reaction again even when
     * the first test has identified it shortly before. Only a report that arrives more than one period late could
     * still be mistaken for the report of the first order. The report of the second order is recognized by its
     * later period: a late report of an earlier period cannot be mistaken for it.
     */
    @Test
    @Order(2)
    void orderServiceIdentifiesItsReactionsAgainAfterTheIdentificationPeriod() {
        // given: the period of every earlier identification is over, and an order identifies the reaction of the start
        // endpoint
        DemoCase demoCase = DEMO_CASES.getFirst();
        waitOneIdentificationPeriod();
        Set<Report> beforeFirstOrder = reactionIdentifications.reportsTriggeredBy(ORDER_ENDPOINT);
        submitOrder(demoCase);
        Set<Report> reportsOfFirstOrder = await().atMost(Duration.ofSeconds(30))
                .until(() -> reportsOfOrderEndpointSince(beforeFirstOrder), reports -> !reports.isEmpty());
        assertThat(reportsOfFirstOrder).hasSize(1);
        Report first = reportsOfFirstOrder.iterator().next();

        // when: the next order arrives after the period of that identification
        waitOneIdentificationPeriod();
        submitOrder(demoCase);

        // then: the same reaction is reported again, in a later identification period than by the first order. Between
        // the end of that period and the second order, the order service has not observed its start endpoint.
        await().atMost(Duration.ofSeconds(30)).untilAsserted(() ->
                assertThat(reactionIdentifications.reportsTriggeredBy(ORDER_ENDPOINT)).anySatisfy(report -> {
                    assertThat(report.reactionId()).isEqualTo(first.reactionId());
                    assertThat(report.periodStart()).isGreaterThan(first.periodStart());
                }));
    }

    /**
     * Asks the MCP server of the Reaction Observer Service about the demo system, with each of its tools, the way an
     * agent connected without a token does. It runs after the other tests, when the demo system has been observed
     * and aggregated: the graph tools see the same reactions as the REST API, the count tools see the orders of
     * today in the raw counts, and no daily counts yet, because no day is over. The counts are upper bounds for the
     * reasons given in
     * {@link #assertFailedAndRejectedExecutionsAreNotCounted()}.
     */
    @Test
    @Order(3)
    void mcpServerAnswersAboutTheDemoSystem() {
        try (ReactionObserverMcp mcp = ReactionObserverMcp.connect(ROS_HOST_URL, "/" + ROS + "/mcp")) {
            assertThat(mcp.toolNames()).containsExactlyInAnyOrder("get_observer_status", "get_reaction_graph",
                    "find_interfaces", "find_causes", "find_reactions", "get_reaction_frequencies",
                    "get_recent_counts", "find_changes");

            // the observer knows the three services of the demo system that report their reactions, over Kafka and
            // over HTTP, and serves its stage
            JsonPath status = mcp.call("get_observer_status", Map.of());
            assertThat(status.getString("source.stage")).isEqualToIgnoringCase(MCP_STAGE);
            assertThat(status.getList("components.findAll { it.inGraph }.name", String.class))
                    .contains(ORDER_SERVICE, PARTNER_SERVICE, NO_MESSAGING);

            // the graph of the order service has the reactions the REST API shows
            JsonPath graph = mcp.call("get_reaction_graph", Map.of("component", ORDER_SERVICE));
            assertThat(ReactionObserverMcp.reactions(graph, "reactions")).containsExactlyInAnyOrder(
                    ORDER_SUBMISSION, ORDER_CHECK, ORDER_CHECK_WITH_RATING);

            // the credit reservation is called by the order service and provided by the partner service. The search
            // also finds the credit reservations of other tests, which share the database of the observer
            JsonPath reservations = mcp.call("find_interfaces",
                    Map.of("query", "credit-reservations", "interfaceType", "http_request"));
            assertThat(reservations.getList("interfaces.anInterface.fqn", String.class))
                    .contains(CREDIT_RESERVATION_OPERATION);
            String reservation = "interfaces.find { it.anInterface.fqn == '" + CREDIT_RESERVATION_OPERATION + "' }";
            assertThat(reservations.getList(reservation + ".emittingComponents", String.class))
                    .containsExactly(ORDER_SERVICE);
            assertThat(reservations.getList(reservation + ".consumingComponents", String.class))
                    .containsExactly(PARTNER_SERVICE);

            // the cause of a credit reserved event leads back along the chain to the start endpoint of the order
            // service, which no observed component calls
            JsonPath causes = mcp.call("find_causes", Map.of("interfaceRef", CREDIT_RESERVED, "depth", 5));
            Map<String, String> causeNames = ReactionObserverMcp.interfaceNames(causes);
            List<Map<String, Object>> causeSteps = causes.getList("steps");
            assertThat(causeSteps).extracting(step -> causeNames.get((String) step.get("anInterface")))
                    .containsExactly(CREDIT_RESERVED, CREDIT_RESERVATION_OPERATION, ORDER_SUBMITTED, ORDER_ENDPOINT);
            assertThat(causeSteps.getLast().get("deadEnd")).isEqualTo("NO_PRODUCER_OBSERVED");

            // an order sets off the reactions of all three services, and ends in events no observed component consumes
            JsonPath effects = mcp.call("find_reactions", Map.of("interfaceRef", ORDER_ENDPOINT, "depth", 5));
            Map<String, String> effectNames = ReactionObserverMcp.interfaceNames(effects);
            assertThat(effects.getList("steps.reaction.component", String.class))
                    .contains(ORDER_SERVICE, PARTNER_SERVICE, NO_MESSAGING);
            assertThat(effects.getList("deadEnds.anInterface", String.class)).extracting(effectNames::get)
                    .contains(ORDER_CHECKED, CREDIT_RESERVED);

            // the credit reservations of the partner service as reported within the last hour, summed up for the
            // component
            String anHourAgo = OffsetDateTime.now().minusHours(1).truncatedTo(ChronoUnit.SECONDS).toString();
            JsonPath recent = mcp.call("get_recent_counts", Map.of("from", anHourAgo,
                    "bucket", "1h", "groupBy", "COMPONENT", "component", PARTNER_SERVICE));
            assertThat(recent.getList("entries.key", String.class)).containsExactly(PARTNER_SERVICE);
            assertThat(recent.getLong("entries[0].total")).isPositive().isLessThanOrEqualTo(CREDIT_RESERVATIONS);
            // the count tools take no stage: they answer for the stage of the observer
            assertThat(recent.getString("source.stage")).isEqualToIgnoringCase(MCP_STAGE);

            // the daily counts are those of days that are over: a fresh observer has none, although the tests have
            // aggregated today
            String today = LocalDate.now().toString();
            assertThat(mcp.errorCode("get_reaction_frequencies", Map.of(
                    "from", today, "to", today, "aggregation", "SUM", "component", PARTNER_SERVICE)))
                    .isEqualTo("WINDOW_NOT_AVAILABLE");
            assertThat(mcp.errorCode("find_changes", Map.of("since", today)))
                    .isEqualTo("WINDOW_NOT_AVAILABLE");
        }
    }

    /**
     * Waits for one identification period: the period of an identification made before is over then, because it
     * has started before that identification.
     */
    private static void waitOneIdentificationPeriod() {
        // Awaitility instead of Thread.sleep; atMost only because it must exceed the poll delay
        await().pollDelay(REIDENTIFICATION_PERIOD).atMost(REIDENTIFICATION_PERIOD.plusSeconds(1)).until(() -> true);
    }

    /** The reports of the reactions triggered by the start endpoint of the order service received since a snapshot. */
    private Set<Report> reportsOfOrderEndpointSince(Set<Report> snapshot) {
        Set<Report> reports = new HashSet<>(reactionIdentifications.reportsTriggeredBy(ORDER_ENDPOINT));
        reports.removeAll(snapshot);
        return reports;
    }

    /**
     * Aggregates the observations of today and verifies what the Reaction Observer Service sees:
     * <ul>
     * <li>the order service: its start endpoint publishing the order submitted event, and checking a submitted
     * order - the order checked event and the REST calls to the product catalog, the price service and the partner
     * service, and for orders from CHF 1000 the call of the external credit rating in a reaction of its own</li>
     * <li>the partner service: the credit reservation, the operation the order service calls, publishing the credit
     * reserved event. The rejected reservation (409) caused nothing, so it is no reaction of its own; the failed
     * reservation (500) is not counted, see {@link #assertFailedAndRejectedExecutionsAreNotCounted()}.</li>
     * <li>the price service: the price operation, which the order service calls, calling the product catalog. The
     * price service reports over HTTP, and its reports carry the definition of the reaction with its counts: unlike
     * over Kafka, no count can arrive before the reaction is known, so every price request is counted.</li>
     * </ul>
     * The API v2 shows the REST requests and calls as HTTP operations. The API v1 shows the same reactions with their
     * messages only: the reactions triggered by a REST request have no trigger there.
     * <p>
     * The API v2 also shows the lineage of the reactions: the services observe by reaction model version 2 only, so
     * every reaction shows that model version and today as the last day it was observed. No reaction has been counted
     * by a lower model version, so there is no earlier view of a reaction: no reaction has a predecessor, and none is
     * superseded.
     */
    private void assertReactionObserverServiceSeesTheMessagesAndRestCallsOfTheChains() {
        String today = LocalDate.now().toString();
        triggerAggregation(today);

        JsonPath graphOfOrderService = graphOfApiV2(ORDER_SERVICE);
        JsonPath graphOfPartnerService = graphOfApiV2(PARTNER_SERVICE);
        JsonPath graphOfPriceService = graphOfApiV2(NO_MESSAGING);
        assertThat(ReactionGraphs.ofApiV2(graphOfOrderService)).containsExactlyInAnyOrder(
                ORDER_SUBMISSION, ORDER_CHECK, ORDER_CHECK_WITH_RATING);
        assertThat(ReactionGraphs.ofApiV2(graphOfPartnerService)).containsExactly(CREDIT_RESERVATION);
        assertThat(ReactionGraphs.ofApiV2(graphOfPriceService)).containsExactly(PRICE_CHECK);
        // every order has asked the price service for the price once
        assertThat(ReactionGraphs.mediansOfApiV2(graphOfPriceService)).containsEntry(PRICE_CHECK, DEMO_CASES.size() + 1);
        // all services report for the system of the demo system: the order and the partner service over Kafka, the
        // price service over HTTP
        assertThat(ReactionGraphs.systemsOfApiV2(graphOfOrderService)).containsExactlyInAnyOrderEntriesOf(Map.of(
                ORDER_SUBMISSION, DEMO_SYSTEM, ORDER_CHECK, DEMO_SYSTEM, ORDER_CHECK_WITH_RATING, DEMO_SYSTEM));
        assertThat(ReactionGraphs.systemsOfApiV2(graphOfPartnerService)).containsExactly(entry(CREDIT_RESERVATION, DEMO_SYSTEM));
        assertThat(ReactionGraphs.systemsOfApiV2(graphOfPriceService)).containsExactly(entry(PRICE_CHECK, DEMO_SYSTEM));

        assertThat(ReactionGraphs.lineagesOfApiV2(graphOfOrderService)).containsExactlyInAnyOrder(
                activeToday(ORDER_SUBMISSION, today), activeToday(ORDER_CHECK, today),
                activeToday(ORDER_CHECK_WITH_RATING, today));
        assertThat(ReactionGraphs.lineagesOfApiV2(graphOfPartnerService)).containsExactly(
                activeToday(CREDIT_RESERVATION, today));
        assertThat(ReactionGraphs.lineagesOfApiV2(graphOfPriceService)).containsExactly(
                activeToday(PRICE_CHECK, today));
        assertThat(ReactionGraphs.predecessorsOfApiV2(graphOfOrderService)).isEmpty();
        assertThat(ReactionGraphs.predecessorsOfApiV2(graphOfPartnerService)).isEmpty();
        assertThat(ReactionGraphs.predecessorsOfApiV2(graphOfPriceService)).isEmpty();

        // The called service is the provider of an HTTP operation it has named itself; the operation the order
        // service has named is provided by "the target", i.e. the host and the context of the call. The start
        // endpoint of the order service and the credit reservation of the partner service are triggers, the latter
        // the same HTTP operation as the one the order service calls.
        assertThat(ReactionGraphs.httpOperationsOfApiV2(graphOfOrderService)).containsExactlyInAnyOrder(
                "provider=" + ORDER_SERVICE + ", method=POST, path=/api/orders",
                "provider=" + HEADER_ONLY + ", method=GET, path=/api/products/{}",
                "provider=" + NO_MESSAGING + ", method=GET, path=/api/prices/{}",
                "provider=" + PARTNER_SERVICE + ", method=POST, path=/api/partners/{}/credit-reservations",
                "provider=" + RATING_TARGET + ", method=GET, path=/{*}");
        assertThat(ReactionGraphs.httpOperationsOfApiV2(graphOfPartnerService)).containsExactly(
                "provider=" + PARTNER_SERVICE + ", method=POST, path=/api/partners/{}/credit-reservations");
        assertThat(ReactionGraphs.httpOperationsOfApiV2(graphOfPriceService)).containsExactlyInAnyOrder(
                "provider=" + NO_MESSAGING + ", method=GET, path=/api/prices/{}",
                "provider=" + HEADER_ONLY + ", method=GET, path=/api/products/{}");

        assertThat(reactionsOf(ORDER_SERVICE)).containsExactlyInAnyOrder(
                ORDER_SUBMISSION_MESSAGES_ONLY, ORDER_CHECK_MESSAGES_ONLY, ORDER_CHECK_MESSAGES_ONLY);
        assertThat(reactionsOf(PARTNER_SERVICE)).containsExactly(CREDIT_RESERVATION_MESSAGES_ONLY);
    }

    /**
     * Verifies that executions that failed or were rejected without an action are not counted as reactions:
     * <ul>
     * <li>The check of the order with the credit rating without response. The order service still calls the other
     * services and publishes the order checked event for that order: were its check reported without the failed
     * call, it would be the reaction checking an order without the credit rating. That reaction is in the graph
     * anyway, so only its count tells: two orders are checked without the credit rating (the first demo case,
     * submitted twice) and three with it.</li>
     * <li>The failed credit reservation (500). The partner service has written the credit reserved event to the
     * outbox before it failed: were the request counted, it would be the reaction of the successful reservations.
     * That reaction is in the graph anyway, so only its count tells: four reservations have succeeded. The rejected
     * reservation (409) caused nothing: had it been counted, the partner service would have a reaction with the
     * trigger only, which {@link #assertReactionObserverServiceSeesTheMessagesAndRestCallsOfTheChains()} excludes.
     * </li>
     * </ul>
     * The counts are upper bounds: the Reaction Observer Service discards the counts of a reaction it does not know
     * yet, see {@link #awaitReactionObserverServiceKnowsThePublishingServices()}, so a count can be too low, but
     * never too high. All counts have been reported by now: every order has been checked more than
     * {@link #NO_EVENT_HOLD_TIME} ago, several reporting periods of the order service and the partner service.
     * A lost count can hide an execution counted by mistake: this test shows that the demo system is observed as
     * expected, the rule itself is verified by the integration tests of the Reaction Observer Library.
     */
    private void assertFailedAndRejectedExecutionsAreNotCounted() {
        triggerAggregation(LocalDate.now().toString());

        assertThat(ReactionGraphs.mediansOfApiV2(graphOfApiV2(ORDER_SERVICE)))
                .hasEntrySatisfying(ORDER_CHECK, count -> assertThat(count).isLessThanOrEqualTo(2))
                .hasEntrySatisfying(ORDER_CHECK_WITH_RATING, count -> assertThat(count).isLessThanOrEqualTo(3));
        assertThat(ReactionGraphs.mediansOfApiV2(graphOfApiV2(PARTNER_SERVICE)))
                .hasEntrySatisfying(CREDIT_RESERVATION, count -> assertThat(count).isLessThanOrEqualTo(4));
    }

    /**
     * Verifies that the index of the interfaces of the API v2 lists the events and HTTP operations of the demo
     * system, and that their paths lead along the whole chain of an order, each to the graph of the interface:
     * <ol>
     * <li>the start endpoint of the order service: the reaction publishing the order submitted event</li>
     * <li>the order submitted event: the reaction publishing it and the reactions to it, all of the order
     * service</li>
     * <li>the credit reservation: the two reactions of the order service calling it, and the reaction of the partner
     * service it triggers - the chain continues across the REST call</li>
     * <li>the credit reserved event: the reaction of the partner service publishing it</li>
     * </ol>
     * The price operation leads off the chain into the price service: the two reactions of the order service calling
     * it, and the reaction of the price service it triggers, which the price service reports over HTTP.
     * The index covers the whole Reaction Observer Service and may list the interfaces of other tests, too: that the
     * services of the demo system call no other operations is verified on their graphs.
     */
    private void assertIndexOfInterfacesLeadsAlongTheWholeChain() {
        Map<String, String> pathsOfEvents = pathsOfInterfaces("event");
        Map<String, String> pathsOfHttpOperations = pathsOfInterfaces("http_request");
        assertThat(pathsOfEvents).containsKeys(ORDER_SUBMITTED, ORDER_CHECKED, CREDIT_RESERVED);
        assertThat(pathsOfHttpOperations).containsKeys(
                ORDER_ENDPOINT, PRODUCT_OPERATION, PRICE_OPERATION, CREDIT_RESERVATION_OPERATION, RATING_OPERATION);

        assertThat(reactionsAt(pathsOfHttpOperations.get(ORDER_ENDPOINT))).containsExactly(ORDER_SUBMISSION);
        assertThat(reactionsAt(pathsOfEvents.get(ORDER_SUBMITTED))).containsExactlyInAnyOrder(
                ORDER_SUBMISSION, ORDER_CHECK, ORDER_CHECK_WITH_RATING);
        assertThat(reactionsAt(pathsOfHttpOperations.get(CREDIT_RESERVATION_OPERATION))).containsExactlyInAnyOrder(
                ORDER_CHECK, ORDER_CHECK_WITH_RATING, CREDIT_RESERVATION);
        assertThat(reactionsAt(pathsOfEvents.get(CREDIT_RESERVED))).containsExactly(CREDIT_RESERVATION);
        assertThat(reactionsAt(pathsOfHttpOperations.get(PRICE_OPERATION))).containsExactlyInAnyOrder(
                ORDER_CHECK, ORDER_CHECK_WITH_RATING, PRICE_CHECK);
    }

    /**
     * Waits until the Reaction Observer Service has stored a reaction of each service publishing events.
     * <p>
     * The service discards the counts of reactions it doesn't know yet, and a reaction's identification and its counts
     * reach it on different topics. If all orders were submitted at once, a single report could carry all counts of
     * the reaction publishing the order submitted event, overtake its identification and be lost, and the reaction
     * would never appear in the graph.
     * <p>
     * The service can only be asked for the components it knows, not for single reactions, but that is enough for the
     * four reactions of this test:
     * <ul>
     * <li>The start endpoint publishing the order submitted event is the first reaction the order service identifies,
     * so it is stored as soon as the order service is known.</li>
     * <li>The credit reservation publishing the credit reserved event is the only reaction of the partner service:
     * the rejected and the failed reservation are not counted and therefore not identified either.</li>
     * <li>Checking an order without the credit rating cannot have all its counts in one report: only the first demo
     * case is checked this way, which is why the test submits it once more at the end. The orders are checked one
     * after the other, with the order with the slow rating in between. That order takes the whole read timeout, which
     * is longer than the reporting period. The last order is counted in a later report, when the reaction has long
     * been stored.</li>
     * <li>Checking an order with the credit rating cannot have all its counts in one report for the same reason: the
     * order with the slow rating is checked between the first order with a rating and the others.</li>
     * </ul>
     */
    private void awaitReactionObserverServiceKnowsThePublishingServices() {
        await().atMost(Duration.ofMinutes(1)).untilAsserted(() ->
                assertThat(getComponentNames()).contains(ORDER_SERVICE, PARTNER_SERVICE));
    }

    private String submitOrder(DemoCase demoCase) {
        return given().baseUri(ORDER_SERVICE_BASE_URL)
                .contentType(ContentType.JSON)
                .body(Map.of(
                        "partnerId", "P1",
                        "productId", "X1",
                        "quantity", demoCase.quantity(),
                        "simulateSlowRating", demoCase.simulateSlowRating(),
                        "simulateFailedReservation", demoCase.simulateFailedReservation()))
                .when().post("/api/orders")
                .then().statusCode(202)
                .extract().path("orderId");
    }

    /**
     * The reactions of a component in the graph of the API v1 of the Reaction Observer Service, in the notation
     * "trigger -> {actions}", with an empty trigger for reactions without trigger.
     */
    private List<String> reactionsOf(String component) {
        Response response = given().baseUri(ROS_BASE_URL).basePath("/api").auth().oauth2(readToken)
                .when().get("/graphs/components/{component}", component);
        if (response.statusCode() == 404) {
            return List.of();
        }
        return ReactionGraphs.ofApiV1(response.then().statusCode(200).extract().jsonPath());
    }

    /** The graph of a component of the API v2. */
    private JsonPath graphOfApiV2(String component) {
        return given().baseUri(ROS_BASE_URL).basePath("/api").auth().oauth2(readToken)
                .when().get("/v2/graphs/components/{component}", component)
                .then().statusCode(200)
                .extract().jsonPath();
    }

    /** The paths of the graphs of the interfaces of a type by their FQN, from the index of the API v2. */
    private Map<String, String> pathsOfInterfaces(String interfaceType) {
        List<Map<String, String>> entries = given().baseUri(ROS_BASE_URL).basePath("/api").auth().oauth2(readToken)
                .queryParam("interfaceType", interfaceType)
                .when().get("/v2/graphs/interfaces")
                .then().statusCode(200)
                .extract().jsonPath().getList("entries");
        return entries.stream().collect(Collectors.toMap(entry -> entry.get("fqn"), entry -> entry.get("path")));
    }

    /** The reactions of the graph of the API v2 at a path taken from an index; the path has the context path. */
    private List<String> reactionsAt(String path) {
        return ReactionGraphs.ofApiV2(given().baseUri(ROS_HOST_URL).auth().oauth2(readToken)
                .when().get(path)
                .then().statusCode(200)
                .extract().jsonPath());
    }

    private List<String> getComponentNames() {
        return given().baseUri(ROS_BASE_URL).basePath("/api").auth().oauth2(readToken)
                .when().get("/components/names")
                .then().statusCode(200)
                .extract().jsonPath().getList("$", String.class);
    }

    private void triggerAggregation(String date) {
        given().baseUri(ROS_BASE_URL).basePath("/api").auth().oauth2(writeToken)
                .when().get("/management/aggregate-data/{date}", date)
                .then().statusCode(200);
    }

    /**
     * A reaction in the notation of {@link ReactionGraphs}.
     *
     * @param trigger the trigger, null for a reaction without trigger
     */
    private static String reaction(String trigger, String... actions) {
        return ReactionGraphs.notation(trigger, List.of(actions));
    }

    /**
     * A reaction of the demo system with the lineage the API v2 shows for it: active, observed by the reaction model
     * version of the demo system, last on the day given.
     */
    private static String activeToday(String reaction, String today) {
        return ReactionGraphs.lineage(reaction, "ACTIVE", DEMO_REACTION_MODEL_VERSION, today);
    }

    private static String port(int index) {
        return String.valueOf(SERVICE_PORTS.get(index));
    }

    private static String baseUrl(int index, String service) {
        return "http://localhost:" + SERVICE_PORTS.get(index) + "/" + service;
    }

    /**
     * A demo case: an order submitted to the order service and what the demo system is expected to do with it.
     *
     * @param name                      description of the case, used in the assertion messages
     * @param quantity                  quantity of the order; at the unit price of CHF 100 it determines the amount,
     *                                  and thus whether the credit is rated and whether the credit limit is exceeded
     * @param simulateSlowRating        demo switch of the order: the external credit rating answers only after the
     *                                  read timeout of the order service
     * @param simulateFailedReservation demo switch of the order: the partner service fails after it has written the
     *                                  reservation and its event, which rolls both back (500)
     * @param expectedResult            result of the order check expected in the order checked event
     * @param creditReserved            whether the partner service reserves (and commits) credit for the order
     */
    private record DemoCase(String name, int quantity, boolean simulateSlowRating, boolean simulateFailedReservation,
                            JmeRosOrderCheckResult expectedResult, boolean creditReserved) {
    }
}
