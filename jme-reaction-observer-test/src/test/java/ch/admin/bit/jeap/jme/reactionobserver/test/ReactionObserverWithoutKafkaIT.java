package ch.admin.bit.jeap.jme.reactionobserver.test;

import ch.admin.bit.jeap.jme.test.BootServiceSpringIntegrationTestBase;
import ch.admin.bit.jeap.messaging.avro.AvroMessage;
import ch.admin.bit.jeap.messaging.avro.AvroMessageKey;
import ch.admin.bit.jeap.reaction.observer.service.test.ReactionIdentifiedV2EventBuilder;
import ch.admin.bit.jeap.reaction.observer.service.test.model.TestObservation;
import ch.admin.bit.jeap.reaction.observer.service.test.model.TestReaction;
import io.restassured.path.json.JsonPath;
import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.common.errors.GroupIdNotFoundException;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.core.KafkaTemplate;

import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static io.restassured.RestAssured.given;
import static java.util.Map.entry;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

/**
 * Starts the real, packaged jme-reaction-observer-service with its Kafka input switched off
 * ({@code jeap.reaction.observer.service.kafka.enabled=false}), as an instance runs that takes reports over HTTP only.
 * The Kafka settings of its profile stay in place, as on an instance that keeps the settings of its Kafka days: the
 * service ignores them and does not connect to the broker, although one runs for the other tests.
 * <p>
 * Verifies that the instance is healthy without a Kafka component, consumes nothing from Kafka, and serves the
 * reactions the price service of the demo system reports to its HTTP input.
 */
class ReactionObserverWithoutKafkaIT extends BootServiceSpringIntegrationTestBase {

    private static final List<Integer> SERVICE_PORTS = reserveFreePorts(4);
    private static final int AUTH_PORT = SERVICE_PORTS.getFirst();
    private static final int SERVICE_PORT = SERVICE_PORTS.get(1);
    private static final int PRODUCT_CATALOG_PORT = SERVICE_PORTS.get(2);
    private static final int PRICE_SERVICE_PORT = SERVICE_PORTS.get(3);
    private static final String SERVICE = "jme-reaction-observer-service";
    private static final String PRODUCT_CATALOG = "jme-ros-header-only";
    private static final String PRICE_SERVICE_MODULE = "jme-ros-no-messaging";
    // The price service runs under a component name of its own: the instances of the Reaction Observer Service of all
    // tests share one database, and the reactions DemoSystemIT reports for jme-ros-no-messaging must not count here
    private static final String PRICE_SERVICE = PRICE_SERVICE_MODULE + "-without-kafka-" + UUID.randomUUID();
    private static final String AUTH_BASE_URL = "http://localhost:" + AUTH_PORT + "/jme-reaction-observer-auth-scs";
    private static final String BASE_URL = "http://localhost:" + SERVICE_PORT + "/" + SERVICE;
    private static final String PRODUCT_CATALOG_BASE_URL = "http://localhost:" + PRODUCT_CATALOG_PORT + "/" + PRODUCT_CATALOG;
    private static final String PRICE_SERVICE_BASE_URL = "http://localhost:" + PRICE_SERVICE_PORT + "/" + PRICE_SERVICE;

    // The user that may read the details of the health of the service (jEAP monitoring starter)
    private static final String ACTUATOR_USER = "actuator";
    private static final String ACTUATOR_PASSWORD = "secret";
    // How often the test asks the price service for a price
    private static final int PRICE_REQUESTS = 3;
    // How long an event that must not be consumed is waited for
    private static final Duration NOT_CONSUMED_HOLD_TIME = Duration.ofSeconds(15);

    @Autowired
    private KafkaTemplate<AvroMessageKey, AvroMessage> kafkaTemplate;

    private String readToken;
    private String writeToken;

    @BeforeAll
    static void startServices() throws Exception {
        startService("jme-reaction-observer-auth-scs", AUTH_BASE_URL, Map.of(
                "server.port", String.valueOf(AUTH_PORT),
                "mockserver.base-url", AUTH_BASE_URL));
        startService(SERVICE, BASE_URL, Map.of(
                "server.port", String.valueOf(SERVICE_PORT),
                "jeap.reaction.observer.service.kafka.enabled", "false",
                "jeap.monitor.actuator.password", "{noop}" + ACTUATOR_PASSWORD,
                "jeap.security.oauth2.resourceserver.authorization-server.issuer", AUTH_BASE_URL,
                "jeap.security.oauth2.resourceserver.authorization-server.jwk-set-uri",
                AUTH_BASE_URL + "/.well-known/jwks.json"));
        startService(PRODUCT_CATALOG, PRODUCT_CATALOG_BASE_URL, Map.of(
                "server.port", String.valueOf(PRODUCT_CATALOG_PORT)));
        startService(PRICE_SERVICE_MODULE, PRICE_SERVICE_BASE_URL, Map.of(
                "server.port", String.valueOf(PRICE_SERVICE_PORT),
                "spring.application.name", PRICE_SERVICE,
                // the client of the price service at the OAuth mock server, which the component name no longer names
                "spring.security.oauth2.client.registration.reaction-observer.client-id", PRICE_SERVICE_MODULE,
                "spring.security.oauth2.client.provider.jme-auth.token-uri", AUTH_BASE_URL + "/oauth2/token",
                // the price service reports over HTTP to the instance without Kafka, every few seconds
                "jeap.reaction.observer.reporting.http.url", BASE_URL,
                "jeap.reaction.observer.events.observed-event-rate-seconds", "3",
                "jme.ros.no-messaging.product-catalog-url", PRODUCT_CATALOG_BASE_URL));
    }

    @BeforeEach
    void fetchTokens() {
        readToken = fetchAccessToken(AUTH_BASE_URL, "jme-reaction-observer-reader", "secret");
        writeToken = fetchAccessToken(AUTH_BASE_URL, "jme-reaction-observer-operator", "secret");
    }

    @Test
    void serviceIsHealthyWithoutAKafkaComponent() {
        JsonPath health = given().baseUri(BASE_URL).auth().preemptive().basic(ACTUATOR_USER, ACTUATOR_PASSWORD)
                .when().get("/actuator/health")
                .then().statusCode(200)
                .extract().jsonPath();

        assertThat(health.getString("status")).isEqualTo("UP");
        assertThat(health.<String, Object>getMap("components")).isNotEmpty()
                .containsKey("db")
                .doesNotContainKeys("kafka", "kafkaHealthIndicator");
        assertThat(health.<String, Object>getMap("components").keySet())
                .noneMatch(name -> name.toLowerCase().contains("kafka"));
    }

    @Test
    void serviceConsumesNothingFromKafka() {
        // given: no consumer of the service is in its consumer group - the group does not exist, or the instances of
        // the other tests have been stopped and left it or timed out
        try (AdminClient adminClient = AdminClient.create(KafkaConsumerGroupAwaiter.adminClientConfig())) {
            await().atMost(Duration.ofMinutes(1)).pollInterval(Duration.ofSeconds(2)).untilAsserted(() ->
                    assertThat(membersOfTheConsumerGroup(adminClient))
                            .as("members of the consumer group %s", SERVICE)
                            .isZero());
        }

        // when: a reaction-identified event is published on the topic an instance with Kafka consumes
        String component = "jme-kafka-reporting-service-" + UUID.randomUUID();
        TestReaction reaction = new TestReaction(TestObservation.ofEvent("MyDomainEvent"),
                List.of(TestObservation.ofCommand("MyCommand")), "reaction-" + UUID.randomUUID());
        send("jme-reaction-identified",
                ReactionIdentifiedV2EventBuilder.buildEvent("jme-kafka-example", component, reaction));

        // then: the service does not store it
        await().during(NOT_CONSUMED_HOLD_TIME).atMost(NOT_CONSUMED_HOLD_TIME.plusSeconds(10))
                .untilAsserted(() -> assertThat(getComponentNames()).doesNotContain(component));
    }

    @Test
    void reactionReportedByThePriceServiceIsServed() {
        // given: the price service, which has no jEAP Messaging, has asked the product catalog for some prices
        for (int i = 0; i < PRICE_REQUESTS; i++) {
            given().baseUri(PRICE_SERVICE_BASE_URL)
                    .when().get("/api/prices/{productId}", "X1")
                    .then().statusCode(200);
        }

        // when: the price service has reported its reaction over HTTP, by the transport that follows from the
        // service, to the instance without Kafka

        // then: once aggregated and built into the graph, the API v2 shows the reaction, counted once per request,
        // for the system the price service reports for
        String today = LocalDate.now().toString();
        String priceCheck = PRICE_SERVICE + " GET /api/prices/{} -> {" + PRODUCT_CATALOG + " GET /api/products/{}}";
        await().atMost(Duration.ofMinutes(1)).pollInterval(Duration.ofSeconds(3)).untilAsserted(() -> {
            given().baseUri(BASE_URL).basePath("/api").auth().oauth2(writeToken)
                    .when().get("/management/aggregate-data/{date}", today)
                    .then().statusCode(200);
            JsonPath apiV2 = given().baseUri(BASE_URL).auth().oauth2(readToken)
                    .when().get("/api/v2/graphs/components/{component}", PRICE_SERVICE)
                    .then().statusCode(200)
                    .extract().jsonPath();
            assertThat(ReactionGraphs.ofApiV2(apiV2)).containsExactly(priceCheck);
            assertThat(ReactionGraphs.mediansOfApiV2(apiV2)).containsExactly(entry(priceCheck, PRICE_REQUESTS));
            assertThat(ReactionGraphs.systemsOfApiV2(apiV2)).containsExactly(entry(priceCheck, "jme"));
        });
    }

    private static int membersOfTheConsumerGroup(AdminClient adminClient) throws InterruptedException {
        try {
            return adminClient.describeConsumerGroups(List.of(SERVICE)).describedGroups().get(SERVICE).get()
                    .members().size();
        } catch (ExecutionException e) {
            if (e.getCause() instanceof GroupIdNotFoundException) {
                return 0;
            }
            throw new IllegalStateException("Could not describe the consumer group " + SERVICE, e);
        }
    }

    private void send(String topic, AvroMessage message) {
        try {
            kafkaTemplate.send(topic, message).get(10, TimeUnit.SECONDS);
        } catch (Exception e) {
            throw new RuntimeException("Could not send message to topic " + topic, e);
        }
    }

    private List<String> getComponentNames() {
        return given().baseUri(BASE_URL).basePath("/api").auth().oauth2(readToken)
                .when().get("/components/names")
                .then().statusCode(200)
                .extract().jsonPath().getList("$", String.class);
    }
}
