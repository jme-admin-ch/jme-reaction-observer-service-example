package ch.admin.bit.jeap.jme.reactionobserver.test;

import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static io.restassured.RestAssured.given;

/**
 * Reads metrics of the jEAP Reaction Observer Library, exposed on the Prometheus endpoint of the jEAP monitoring
 * starter: the two metrics on the observation of outgoing HTTP requests, and the reports sent over HTTP. Every test run
 * starts the services anew, so the counts contain only the requests of the current run.
 */
final class ObservationMetrics {

    private static final String UNIDENTIFIED_HTTP_CALLS = "jeap_reaction_observer_unidentified_http_calls_total";
    private static final String DROPPED_HTTP_CALLS = "jeap_reaction_observer_dropped_http_calls_total";
    private static final String REPORTS = "jeap_reaction_observer_reports_total";
    private static final Pattern REASON = Pattern.compile("reason=\"(\\w+)\"");
    private static final Pattern RESULT = Pattern.compile("result=\"(\\w+)\"");
    private static final String PROMETHEUS_USER = "prometheus";
    private static final String PROMETHEUS_PASSWORD = "secret";

    private ObservationMetrics() {
    }

    /**
     * @param baseUrl base URL of the service
     * @return number of outgoing HTTP requests whose operation the called service did not name, per reason; a reason
     * that did not occur is left out
     */
    static Map<String, Integer> unidentifiedHttpCalls(String baseUrl) {
        return countByReason(baseUrl, UNIDENTIFIED_HTTP_CALLS);
    }

    /**
     * @param baseUrl base URL of the service
     * @return number of observed HTTP requests that did not become an action, per reason; a reason that did not
     * occur is left out
     */
    static Map<String, Integer> droppedHttpCalls(String baseUrl) {
        return countByReason(baseUrl, DROPPED_HTTP_CALLS);
    }

    /**
     * @param baseUrl base URL of a service reporting over HTTP
     * @return number of attempts to send a reaction report, per result ({@code success}, {@code failed}); a result
     * that did not occur is left out
     */
    static Map<String, Integer> reports(String baseUrl) {
        return countByTag(baseUrl, REPORTS, RESULT);
    }

    private static Map<String, Integer> countByReason(String baseUrl, String metric) {
        return countByTag(baseUrl, metric, REASON);
    }

    private static Map<String, Integer> countByTag(String baseUrl, String metric, Pattern tag) {
        String metrics = given().baseUri(baseUrl).auth().preemptive().basic(PROMETHEUS_USER, PROMETHEUS_PASSWORD)
                .when().get("/actuator/prometheus")
                .then().statusCode(200)
                .extract().asString();
        Map<String, Integer> counts = new TreeMap<>();
        metrics.lines()
                .filter(line -> line.startsWith(metric + "{"))
                .forEach(line -> {
                    Matcher value = tag.matcher(line);
                    int count = (int) Double.parseDouble(line.substring(line.lastIndexOf(' ') + 1));
                    if (value.find() && count > 0) {
                        counts.merge(value.group(1), count, Integer::sum);
                    }
                });
        return counts;
    }
}
