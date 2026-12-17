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
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

/**
 * Starts the real, packaged jme-reaction-observer-service with its Kafka input switched off
 * ({@code jeap.reaction.observer.service.kafka.enabled=false}), as an instance runs that takes reports over HTTP only.
 * The Kafka settings of its profile stay in place, as on an instance that keeps the settings of its Kafka days: the
 * service ignores them and does not connect to the broker, although one runs for the other tests.
 * <p>
 * Verifies that the instance is healthy without a Kafka component, consumes nothing from Kafka, and serves the
 * reactions reported to its HTTP input.
 */
class ReactionObserverWithoutKafkaIT extends BootServiceSpringIntegrationTestBase {

    private static final List<Integer> SERVICE_PORTS = reserveFreePorts(2);
    private static final int AUTH_PORT = SERVICE_PORTS.getFirst();
    private static final int SERVICE_PORT = SERVICE_PORTS.get(1);
    private static final String SERVICE = "jme-reaction-observer-service";
    private static final String AUTH_BASE_URL = "http://localhost:" + AUTH_PORT + "/jme-reaction-observer-auth-scs";
    private static final String BASE_URL = "http://localhost:" + SERVICE_PORT + "/" + SERVICE;

    // The user that may read the details of the health of the service (jEAP monitoring starter)
    private static final String ACTUATOR_USER = "actuator";
    private static final String ACTUATOR_PASSWORD = "secret";
    private static final int REACTION_MODEL_VERSION_WITH_HTTP = 2;
    // How long an event that must not be consumed is waited for
    private static final Duration NOT_CONSUMED_HOLD_TIME = Duration.ofSeconds(15);

    @Autowired
    private KafkaTemplate<AvroMessageKey, AvroMessage> kafkaTemplate;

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
                "jeap.reaction.observer.service.kafka.enabled", "false",
                "jeap.monitor.actuator.password", "{noop}" + ACTUATOR_PASSWORD,
                "jeap.security.oauth2.resourceserver.authorization-server.issuer", AUTH_BASE_URL,
                "jeap.security.oauth2.resourceserver.authorization-server.jwk-set-uri",
                AUTH_BASE_URL + "/.well-known/jwks.json"));
    }

    @BeforeEach
    void fetchTokens() {
        reportToken = fetchAccessToken(AUTH_BASE_URL, "jme-ros-no-messaging", "secret");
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
    void reportedReactionIsServed() {
        // given: a reaction of a service without jEAP Messaging, triggered by a REST request and calling another
        String system = "jme-http-example-" + UUID.randomUUID();
        String component = "jme-http-reporting-service-" + UUID.randomUUID();
        String provider = "jme-http-provider-service-" + UUID.randomUUID();
        TestReaction reaction = new TestReaction(
                TestObservation.ofHttpRequest(component, "GET", "/api/prices/{}"),
                List.of(TestObservation.ofHttpRequest(provider, "GET", "/api/products/{}")),
                "reaction-" + UUID.randomUUID());
        Instant end = Instant.now();
        Instant start = end.minusSeconds(300);

        // when: it is reported over HTTP
        ReactionReports.post(BASE_URL, ReactionReports.report(system, component, start, end,
                        List.of(ReactionReports.entry(reaction, 4, REACTION_MODEL_VERSION_WITH_HTTP))), reportToken)
                .then().statusCode(204);

        // then: once aggregated and built into the graph, the API v2 shows it
        String day = LocalDate.ofInstant(start, ZoneId.systemDefault()).toString();
        await().atMost(Duration.ofMinutes(1)).pollInterval(Duration.ofSeconds(3)).untilAsserted(() -> {
            given().baseUri(BASE_URL).basePath("/api").auth().oauth2(writeToken)
                    .when().get("/management/aggregate-data/{date}", day)
                    .then().statusCode(200);
            JsonPath apiV2 = given().baseUri(BASE_URL).auth().oauth2(readToken)
                    .when().get("/api/v2/graphs/components/{component}", component)
                    .then().statusCode(200)
                    .extract().jsonPath();
            assertThat(ReactionGraphs.ofApiV2(apiV2)).containsExactly(
                    component + " GET /api/prices/{} -> {" + provider + " GET /api/products/{}}");
            assertThat(apiV2.getInt("graph.nodes.find { it.nodeType == 'REACTION' }.median")).isEqualTo(4);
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
