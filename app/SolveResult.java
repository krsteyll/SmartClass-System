import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

final class SolveResult {
    private final BigInteger total;
    private final List<List<ClassSection>> schedules;
    private final List<String> log;
    private final boolean truncated;

    SolveResult(BigInteger total, List<List<ClassSection>> schedules, List<String> log,
                boolean truncated) {
        this.total = total;
        this.schedules = Collections.unmodifiableList(new ArrayList<List<ClassSection>>(schedules));
        this.log = Collections.unmodifiableList(new ArrayList<String>(log));
        this.truncated = truncated;
    }

    BigInteger getTotal() { return total; }
    List<List<ClassSection>> getSchedules() { return schedules; }
    List<String> getLog() { return log; }
    boolean isTruncated() { return truncated; }
    int getValidCount() { return schedules.size(); }
}
