import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;

final class ReferenceSolver implements SolverEngine {

    static final int MAX_SCHEDULES = 5000;
    static final int MAX_LOG_LINES = 1500;
    private static final String TIMES = " \u00D7 ";

    @Override
    public SolveResult solve(List<List<ClassSection>> subjects) {
        return new Run(subjects).execute();
    }

    private static final class Run {
        private final List<List<ClassSection>> subjects;
        private final List<List<ClassSection>> results = new ArrayList<List<ClassSection>>();
        private final List<String> log = new ArrayList<String>();
        private boolean logTruncated = false;
        private int traceLines = 0;
        private boolean stop = false;
        private boolean truncated = false;

        Run(List<List<ClassSection>> subjects) {
            this.subjects = subjects;
        }

        // Runs the two algorithms in order: Algorithm 1 (count), then Algorithm 2 (generate).
        SolveResult execute() {
            // Algorithm 1: COUNT-COMBINATIONS (Fundamental Counting Principle)
            // T = a1 x a2 x ... x an, using BigInteger so large totals do not overflow.
            BigInteger total = BigInteger.ONE;
            StringBuilder formula = new StringBuilder();
            int nameWidth = 1;
            for (List<ClassSection> l : subjects) {
                if (!l.isEmpty()) {
                    nameWidth = Math.max(nameWidth, l.get(0).getSubject().length());
                }
            }
            log("STEP 1  COUNT THE COMBINATIONS");
            log("------------------------------");
            log("Fundamental Counting Principle:");
            log("  T = a1" + TIMES + "a2" + TIMES + "..." + TIMES + "an");
            log("");
            for (int i = 0; i < subjects.size(); i++) {
                int a = subjects.get(i).size();
                total = total.multiply(BigInteger.valueOf(a));
                formula.append(i == 0 ? "" : TIMES).append(a);
                String name = subjects.get(i).isEmpty() ? "?" : subjects.get(i).get(0).getSubject();
                log("  " + pad(name, nameWidth) + "  " + a + (a == 1 ? " section" : " sections"));
            }
            log("");
            log("  T = " + formula + " = " + total);
            log("");
            log("There are " + total + " possible combinations before checking for conflicts.");
            log("");

            // Algorithm 2: GENERATE-SCHEDULES (recursion with backtracking and early pruning)
            log("STEP 2  GENERATE THE VALID SCHEDULES");
            log("------------------------------------");
            log("Recursive definition:");
            log("  S0 = { empty schedule }");
            log("  Sk = every schedule in S(k-1), extended by");
            log("       one non-overlapping section of subject k");
            log("");
            log("Overlap rule (same day AND both checks true):");
            log("  Start1 < End2   and   Start2 < End1");
            log("  (1 = section being tried, 2 = section already chosen)");
            log("");
            log("How to read the trace:");
            log("  [+]  section added to the schedule");
            log("  [x]  section rejected (overlap)");
            log("  ==>  complete valid schedule");
            log("  Each indent = the next subject.");
            log("");
            boolean empty = false;
            for (List<ClassSection> s : subjects) {
                if (s.isEmpty()) {
                    empty = true;
                }
            }
            if (empty) {
                log("A subject has no sections, so no complete schedule exists.");
            } else {
                backtrack(0, new ArrayList<ClassSection>());
            }
            log("");

            log("STEP 3  RESULT");
            log("--------------");
            if (truncated) {
                log("Stopped after " + MAX_SCHEDULES + " valid schedules to keep the program "
                        + "responsive. More valid schedules exist.");
            } else {
                log(results.size() + " valid schedule(s) out of " + total + " combination(s).");
            }
            if (results.isEmpty()) {
                log("Every combination contains at least one overlapping pair of classes.");
            }
            return new SolveResult(total, results, log, truncated);
        }

        // BACKTRACK(k, current): current holds one section for each of the first k subjects,
        // which is a schedule in Sk (the recursive definition of Section 8.3).
        // Base case: k equals the number of subjects, so every subject has a section; save a copy.
        // Recursive step: try each section of subject k. If it overlaps a chosen section, reject it
        // (early pruning); otherwise add it, recurse on subject k + 1, then remove it (backtrack).
        private void backtrack(int k, List<ClassSection> current) {
            if (stop) {
                return;
            }
            // Base case
            if (k == subjects.size()) {
                results.add(new ArrayList<ClassSection>(current));
                trace(indent(k) + "==> VALID schedule #" + results.size() + ":  " + ids(current));
                if (results.size() >= MAX_SCHEDULES) {
                    truncated = true;
                    stop = true;
                }
                return;
            }
            for (ClassSection s : subjects.get(k)) {
                ClassSection conflict = findConflict(s, current);
                if (conflict != null) {
                    String[] r = s.overlapReport(conflict);
                    String pad = indent(k) + "    ";
                    trace(indent(k) + "[x] " + s.getId() + "  " + r[0] + "  -> rejected",
                          pad + "clashes with " + conflict.getId() + "  " + r[1],
                          pad + "Start1 < End2:  " + r[2],
                          pad + "Start2 < End1:  " + r[3]);
                } else {
                    current.add(s);
                    trace(indent(k) + "[+] " + s.getId() + "  " + s.scheduleText() + "  -> added");
                    // Recursive step
                    backtrack(k + 1, current);
                    // Backtrack: undo the choice before trying the next section
                    current.remove(current.size() - 1);
                    if (stop) {
                        return;
                    }
                }
            }
        }

        // FIND-CONFLICT: returns the first chosen section that overlaps s, or null if there is none.
        private ClassSection findConflict(ClassSection s, List<ClassSection> current) {
            for (ClassSection t : current) {
                if (s.overlaps(t)) {
                    return t;
                }
            }
            return null;
        }

        private String ids(List<ClassSection> schedule) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < schedule.size(); i++) {
                sb.append(i == 0 ? "" : ", ").append(schedule.get(i).getId());
            }
            return sb.toString();
        }

        private String indent(int depth) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < depth; i++) {
                sb.append("   ");
            }
            return sb.toString();
        }

        private void log(String line) {
            log.add(line);
        }

        private void trace(String... lines) {
            if (traceLines + lines.length <= MAX_LOG_LINES) {
                traceLines += lines.length;
                for (String line : lines) {
                    log.add(line);
                }
            } else if (!logTruncated) {
                logTruncated = true;
                log.add("... (the step-by-step trace is cut here to keep it readable; "
                        + "the results are still complete)");
            }
        }

        private String pad(String text, int width) {
            StringBuilder sb = new StringBuilder(text);
            while (sb.length() < width) {
                sb.append(' ');
            }
            return sb.toString();
        }
    }
}
