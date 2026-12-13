package scheduling;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Holds the schedules, raw combination count, and explanation produced by the scheduler.
 */
public final class ScheduleResult {
    private final List<List<Section>> schedules;
    private final BigInteger totalCombinations;
    private final String explanation;

    /**
     * Creates an immutable snapshot of a scheduling run.
     *
     * @param schedules generated conflict-free schedules
     * @param totalCombinations raw combinations before conflict filtering
     * @param explanation plain-text trace of the scheduling run
     */
    public ScheduleResult(List<List<Section>> schedules, BigInteger totalCombinations,
                          String explanation) {
        if (schedules == null || totalCombinations == null || explanation == null) {
            throw new IllegalArgumentException("Schedule result values must not be null.");
        }
        List<List<Section>> scheduleCopies = new ArrayList<List<Section>>();
        for (List<Section> schedule : schedules) {
            if (schedule == null) {
                throw new IllegalArgumentException("A schedule must not be null.");
            }
            scheduleCopies.add(Collections.unmodifiableList(new ArrayList<Section>(schedule)));
        }
        this.schedules = Collections.unmodifiableList(scheduleCopies);
        this.totalCombinations = totalCombinations;
        this.explanation = explanation;
    }

    /**
     * Returns all generated conflict-free schedules.
     *
     * @return immutable schedules
     */
    public List<List<Section>> getSchedules() {
        return schedules;
    }

    /**
     * Returns the raw number of combinations before conflict filtering.
     *
     * @return combination count
     */
    public BigInteger getTotalCombinations() {
        return totalCombinations;
    }

    /**
     * Returns the human-readable trace of the scheduling run.
     *
     * @return plain-text explanation with newline separators
     */
    public String getExplanation() {
        return explanation;
    }
}
