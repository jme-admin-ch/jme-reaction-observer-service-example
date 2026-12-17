package ch.admin.bit.jeap.jme.reactionobserver.test;

import ch.admin.bit.jeap.reaction.observer.service.test.model.TestObservation;
import ch.admin.bit.jeap.reaction.observer.service.test.model.TestReaction;
import io.restassured.http.ContentType;
import io.restassured.response.Response;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static io.restassured.RestAssured.given;

/**
 * Reaction reports as a service without jEAP Messaging sends them to the HTTP input of the Reaction Observer Service
 * ({@code POST /api/ingestion/v1/reaction-reports}): the counts of one interval, each with the definition of its
 * reaction where the reaction is reported for the first time.
 * <p>
 * The tests post these reports themselves, as {@link ReactionObserverExampleIT} publishes the events itself: the
 * Reaction Observer Library cannot report over HTTP yet. {@code DemoSystemIT} also uses them to simulate the price
 * service {@code jme-ros-no-messaging} reporting over HTTP; that simulation will be removed again once the library
 * reports over HTTP (JEAP-7835) and the price service reports itself.
 */
final class ReactionReports {

    static final String PATH = "/api/ingestion/v1/reaction-reports";
    static final int SCHEMA_VERSION = 1;

    private ReactionReports() {
    }

    /**
     * A report of one interval.
     *
     * @param entries the entries of the report, see {@link #entry(TestReaction, int, int)} and
     *                {@link #countOnly(String, int, int)}
     */
    static Map<String, Object> report(String system, String component, Instant start, Instant end,
                                      List<Map<String, Object>> entries) {
        Map<String, Object> report = new LinkedHashMap<>();
        report.put("schemaVersion", SCHEMA_VERSION);
        report.put("system", system);
        report.put("component", component);
        // a new id per interval; a reporter repeats a report with the same id
        report.put("reportId", UUID.randomUUID().toString());
        report.put("timeframe", Map.of("start", offsetDateTime(start), "end", offsetDateTime(end)));
        report.put("entries", entries);
        return report;
    }

    /** An entry that counts a reaction and defines it, as when the reaction is reported for the first time. */
    static Map<String, Object> entry(TestReaction reaction, int count, int reactionModelVersion) {
        Map<String, Object> entry = countOnly(reaction.id(), count, reactionModelVersion);
        Map<String, Object> definition = new LinkedHashMap<>();
        definition.put("identifiedAt", offsetDateTime(Instant.now()));
        if (reaction.trigger() != null) {
            definition.put("trigger", observation(reaction.trigger()));
        }
        definition.put("actions", reaction.actions().stream().map(ReactionReports::observation).toList());
        entry.put("definition", definition);
        return entry;
    }

    /** An entry that only counts a reaction, which an earlier report has defined. */
    static Map<String, Object> countOnly(String reactionId, int count, int reactionModelVersion) {
        Map<String, Object> entry = new LinkedHashMap<>();
        entry.put("reactionId", reactionId);
        entry.put("count", count);
        entry.put("reactionModelVersion", reactionModelVersion);
        return entry;
    }

    /** Posts a report with a bearer token, or without any if the token is null. */
    static Response post(String baseUrl, Map<String, Object> report, String token) {
        var request = given().baseUri(baseUrl).contentType(ContentType.JSON).body(report);
        if (token != null) {
            request.auth().oauth2(token);
        }
        return request.when().post(PATH);
    }

    private static Map<String, Object> observation(TestObservation observation) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", observation.id());
        result.put("type", observation.type());
        result.put("fqn", observation.fqn());
        result.put("props", new LinkedHashMap<>(observation.props()));
        return result;
    }

    /** A timestamp with the offset of this machine, as a reporter in this time zone sends it. */
    private static String offsetDateTime(Instant instant) {
        return OffsetDateTime.ofInstant(instant, ZoneId.systemDefault()).toString();
    }
}
