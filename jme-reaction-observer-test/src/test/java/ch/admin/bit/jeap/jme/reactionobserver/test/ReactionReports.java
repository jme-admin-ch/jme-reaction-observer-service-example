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
import java.util.concurrent.ThreadLocalRandom;

import static io.restassured.RestAssured.given;

/**
 * Reaction reports as a service without jEAP Messaging sends them to the HTTP input of the Reaction Observer Service
 * ({@code PUT /ingestion-api/reaction-reports/{reportId}}): the counts of one interval, each with the definition of its
 * reaction where the reaction is reported for the first time. The report id is in the path, a UUID version 7 the
 * reporter generates for each interval and keeps for every repetition of its report.
 * <p>
 * The tests post these reports themselves, as {@link ReactionObserverExampleIT} publishes the events itself: the
 * Reaction Observer Library cannot report over HTTP yet. {@code DemoSystemIT} also uses them to simulate the price
 * service {@code jme-ros-no-messaging} reporting over HTTP; that simulation will be removed again once the library
 * reports over HTTP (JEAP-7835) and the price service reports itself.
 */
final class ReactionReports {

    static final String PATH = "/ingestion-api/reaction-reports/{reportId}";
    static final int SCHEMA_VERSION = 1;

    private ReactionReports() {
    }

    /**
     * A report: its id and its body. Sending the same report again is a repetition.
     *
     * @param id   the report id, a UUID version 7
     * @param body the report as JSON
     */
    record Report(String id, Map<String, Object> body) {
    }

    /**
     * A report of one interval, with a new id.
     *
     * @param entries the entries of the report, see {@link #entry(TestReaction, int, int)} and
     *                {@link #countOnly(String, int, int)}
     */
    static Report report(String system, String component, Instant start, Instant end,
                         List<Map<String, Object>> entries) {
        Map<String, Object> report = new LinkedHashMap<>();
        report.put("schemaVersion", SCHEMA_VERSION);
        report.put("system", system);
        report.put("component", component);
        report.put("timeframe", Map.of("start", offsetDateTime(start), "end", offsetDateTime(end)));
        report.put("entries", entries);
        return new Report(newReportId(), report);
    }

    /**
     * A new report id as a reporter generates it: a UUID version 7 (RFC 9562), the milliseconds since the epoch
     * followed by random bits.
     */
    static String newReportId() {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        long mostSignificant = (System.currentTimeMillis() << 16) | 0x7000L | (random.nextLong() & 0x0FFFL);
        long leastSignificant = (random.nextLong() & 0x3FFFFFFFFFFFFFFFL) | 0x8000000000000000L;
        return new UUID(mostSignificant, leastSignificant).toString();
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

    /** Sends a report under its id with a bearer token, or without any if the token is null. */
    static Response put(String baseUrl, Report report, String token) {
        var request = given().baseUri(baseUrl).contentType(ContentType.JSON).body(report.body());
        if (token != null) {
            request.auth().oauth2(token);
        }
        return request.when().put(PATH, report.id());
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
