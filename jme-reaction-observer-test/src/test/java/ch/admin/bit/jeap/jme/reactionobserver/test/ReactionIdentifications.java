package ch.admin.bit.jeap.jme.reactionobserver.test;

import ch.admin.bit.jeap.messaging.kafka.test.TestKafkaListener;
import ch.admin.bit.jeap.reaction.observer.event.identified.v2.Reaction;
import ch.admin.bit.jeap.reaction.observer.event.identified.v2.ReactionIdentifiedEvent;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import static ch.admin.bit.jeap.messaging.kafka.test.KafkaTestConstants.TEST_CONSUMER_DISABLE_CONTRACT_CHECK_PROPERTY;

/**
 * Reads the reports of identified reactions the services of the demo system publish with the jEAP Reaction Observer
 * Library, as the Reaction Observer Service receives them. An instance reports a reaction again in each
 * identification period: each report has an idempotence id of its own, which contains the start of the period.
 * <p>
 * Collects the reports of the reactions with a trigger and actions, by the FQN of their trigger. Every test run
 * starts with a new broker, so the topic contains only the reports of the current run.
 */
@Component
class ReactionIdentifications {

    private static final String READ_FROM_BEGINNING = "auto.offset.reset=earliest";

    private final Map<String, Set<Report>> reportsByTrigger = new ConcurrentHashMap<>();

    @TestKafkaListener(topics = "jme-reaction-identified",
            properties = {TEST_CONSUMER_DISABLE_CONTRACT_CHECK_PROPERTY, READ_FROM_BEGINNING})
    void onReactionIdentified(ReactionIdentifiedEvent event) {
        if (event.getPayload().getReaction() instanceof Reaction reaction) {
            reportsByTrigger.computeIfAbsent(reaction.getTrigger().getFqn(), _ -> ConcurrentHashMap.newKeySet())
                    .add(new Report(reaction.getReactionId(), event.getIdentity().getIdempotenceId()));
        }
    }

    /**
     * @param triggerFqn FQN of the trigger of the reactions
     * @return the reports of the reactions with this trigger received so far
     */
    Set<Report> reportsTriggeredBy(String triggerFqn) {
        return Set.copyOf(reportsByTrigger.getOrDefault(triggerFqn, Set.of()));
    }

    /**
     * A report of an identified reaction.
     *
     * @param reactionId    id of the reaction, the same in each report of the reaction
     * @param idempotenceId id of the report, one per reaction, reporting instance and identification period
     */
    record Report(String reactionId, String idempotenceId) {

        /**
         * @return the start of the identification period of the report, the end of its idempotence id, in UTC to the
         * second, e.g. "20261125T153012Z": later periods of an instance sort after earlier ones
         */
        String periodStart() {
            return idempotenceId.substring(idempotenceId.lastIndexOf('_') + 1);
        }
    }
}
