import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.Callable;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * SmartClassTests - Section 13 test runner (Member 2: Mathematical Concepts Lead and Tester).
 *
 * Plain Java, no JUnit needed. Compile and run:
 *     javac SmartClassTests.java
 *     java SmartClassTests
 *
 * The expected results come from the HAND-MADE answer key (SampleDataSets_AnswerKey.md),
 * not from the program's own output.
 *
 * HOW THE ENGINE WORKS
 *   All the tests talk to the algorithm code only through the Engine interface below.
 *   - By default the tests run against ReferenceEngine, a small independent implementation
 *     written straight from Section 10. This proves the tests and the answer key agree.
 *   - To test the team's real code, write a CheyEngine class (a skeleton is at the bottom of
 *     this file) and change the single line   static Engine E = new ReferenceEngine();
 *     to   static Engine E = new CheyEngine();
 *     Nothing else in the tests needs to change.
 */
public class SmartClassTests {

    // =====================================================================================
    // ENGINE: the only place that touches the algorithm code
    // =====================================================================================
    interface Engine {
        String name();

        /** Builds one section. Must throw IllegalArgumentException if the entry is invalid. */
        Object section(String subject, String name, String days, String start, String end);

        /** Label used in the answer key, e.g. "DS2-A" (subject + "-" + section name). */
        String id(Object section);

        /** "8:00 AM" -> 480. Must throw IllegalArgumentException if the text is not a valid time. */
        int toMinutes(String time);

        /** true if the row is acceptable input (valid days, valid times, start before end). */
        boolean isValidEntry(String days, String start, String end);

        /** The overlap rule of Section 8.2 (same day AND Start1 < End2 AND Start2 < End1). */
        boolean overlaps(Object a, Object b);

        /** Algorithm 1: product of the section counts, as a BigInteger. */
        BigInteger count(int[] sectionCounts);

        /** Algorithm 2: every conflict-free schedule (one section per subject). */
        List<List<Object>> generate(List<List<Object>> sectionsPerSubject);
    }

    // >>> Change this line to test the team's real code (see CheyEngine skeleton at the bottom)
    static Engine E = new ReferenceEngine();

    // =====================================================================================
    // REFERENCE ENGINE: independent implementation of Section 10 (used as the default)
    // =====================================================================================
    static final class RefSection {
        final String subject, name;
        final Set<String> days;
        final int start, end;

        RefSection(String subject, String name, Set<String> days, int start, int end) {
            this.subject = subject;
            this.name = name;
            this.days = days;
            this.start = start;
            this.end = end;
        }
    }

    static class ReferenceEngine implements Engine {
        private final Set<String> validDays =
                new HashSet<String>(Arrays.asList("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"));
        private final Pattern timePattern = Pattern.compile("^(\\d{1,2}):(\\d{2}) (AM|PM)$");

        public String name() {
            return "Reference implementation (Section 10 pseudocode)";
        }

        public Object section(String subject, String name, String days, String start, String end) {
            Set<String> daySet = new HashSet<String>();
            if (days == null || days.trim().isEmpty()) {
                throw new IllegalArgumentException("days is empty");
            }
            for (String d : days.split(",")) {
                d = d.trim();
                if (!validDays.contains(d)) {
                    throw new IllegalArgumentException("unknown day: " + d);
                }
                daySet.add(d);
            }
            int s = toMinutes(start);
            int e = toMinutes(end);
            if (s >= e) {
                throw new IllegalArgumentException("end must be after start");
            }
            return new RefSection(subject, name, daySet, s, e);
        }

        public String id(Object o) {
            RefSection s = (RefSection) o;
            return s.subject + "-" + s.name;
        }

        public int toMinutes(String time) {
            if (time == null) {
                throw new IllegalArgumentException("time is null");
            }
            Matcher m = timePattern.matcher(time.trim().toUpperCase());
            if (!m.matches()) {
                throw new IllegalArgumentException("bad time format: " + time);
            }
            int h = Integer.parseInt(m.group(1));
            int min = Integer.parseInt(m.group(2));
            if (h < 1 || h > 12 || min > 59) {
                throw new IllegalArgumentException("time out of range: " + time);
            }
            h = h % 12;
            if (m.group(3).equals("PM")) {
                h += 12;
            }
            return h * 60 + min;
        }

        public boolean isValidEntry(String days, String start, String end) {
            try {
                section("x", "x", days, start, end);
                return true;
            } catch (IllegalArgumentException ex) {
                return false;
            }
        }

        public boolean overlaps(Object a, Object b) {
            RefSection x = (RefSection) a, y = (RefSection) b;
            Set<String> common = new HashSet<String>(x.days);
            common.retainAll(y.days);
            if (common.isEmpty()) {
                return false;
            }
            return x.start < y.end && y.start < x.end;
        }

        public BigInteger count(int[] sectionCounts) {
            BigInteger total = BigInteger.ONE;
            for (int c : sectionCounts) {
                total = total.multiply(BigInteger.valueOf(c));
            }
            return total;
        }

        public List<List<Object>> generate(List<List<Object>> subjects) {
            List<List<Object>> results = new ArrayList<List<Object>>();
            for (List<Object> sections : subjects) {
                if (sections.isEmpty()) {
                    return results; // a subject with no sections: no complete schedule exists
                }
            }
            backtrack(0, subjects, new ArrayList<Object>(), results);
            return results;
        }

        private void backtrack(int k, List<List<Object>> subjects, List<Object> current,
                               List<List<Object>> results) {
            if (k == subjects.size()) {
                results.add(new ArrayList<Object>(current));
                return;
            }
            for (Object s : subjects.get(k)) {
                boolean conflict = false;
                for (Object t : current) {
                    if (overlaps(s, t)) {
                        conflict = true;
                        break;
                    }
                }
                if (!conflict) {
                    current.add(s);
                    backtrack(k + 1, subjects, current, results);
                    current.remove(current.size() - 1);
                }
            }
        }
    }

    // =====================================================================================
    // TEST HELPERS
    // =====================================================================================
    static int passed = 0, failed = 0;

    /** Runs one test. The body returns null when it passes, or a message describing the problem. */
    static void test(String id, String title, Callable<String> body) {
        String problem;
        try {
            problem = body.call();
        } catch (Exception ex) {
            problem = "threw " + ex;
        }
        if (problem == null) {
            passed++;
            System.out.println("[PASS] " + id + "  " + title);
        } else {
            failed++;
            System.out.println("[FAIL] " + id + "  " + title);
            System.out.println("         -> " + problem);
        }
    }

    static Object S(String subject, String name, String days, String start, String end) {
        return E.section(subject, name, days, start, end);
    }

    static List<Object> subj(Object... sections) {
        return Arrays.asList(sections);
    }

    @SafeVarargs
    static List<List<Object>> ds(List<Object>... subjects) {
        return Arrays.asList(subjects);
    }

    static int[] counts(List<List<Object>> data) {
        int[] c = new int[data.size()];
        for (int i = 0; i < c.length; i++) {
            c[i] = data.get(i).size();
        }
        return c;
    }

    /** "DS2-A|OOP-B" -> sorted, so the comparison ignores the order of sections inside a schedule. */
    static String normalize(List<String> ids) {
        List<String> copy = new ArrayList<String>(ids);
        Collections.sort(copy);
        return String.join("|", copy);
    }

    static Set<String> expectedKeys(String... keys) {
        Set<String> set = new TreeSet<String>();
        for (String k : keys) {
            set.add(normalize(Arrays.asList(k.split("\\|"))));
        }
        return set;
    }

    /** Compares the generated schedules with the answer key (order of schedules does not matter). */
    static String compareSchedules(List<List<Object>> actual, Set<String> expected) {
        Set<String> got = new TreeSet<String>();
        for (List<Object> schedule : actual) {
            List<String> ids = new ArrayList<String>();
            for (Object s : schedule) {
                ids.add(E.id(s));
            }
            got.add(normalize(ids));
        }
        if (got.size() != actual.size()) {
            return "the same schedule was returned more than once (" + actual.size()
                    + " returned, " + got.size() + " distinct)";
        }
        Set<String> missing = new TreeSet<String>(expected);
        missing.removeAll(got);
        Set<String> extra = new TreeSet<String>(got);
        extra.removeAll(expected);
        if (missing.isEmpty() && extra.isEmpty()) {
            return null;
        }
        return "expected " + expected.size() + " schedules, got " + actual.size()
                + "; missing " + missing + "; unexpected " + extra;
    }

    /** Runs both checks (total T and the exact list of valid schedules) for one data set. */
    static void runDataset(final String id, final String title, final List<List<Object>> data,
                           final String expectedT, final String... expectedValid) {
        final Set<String> expected = expectedKeys(expectedValid);
        test(id + "a", title + " - total combinations T = " + expectedT, new Callable<String>() {
            public String call() {
                BigInteger t = E.count(counts(data));
                return t.toString().equals(expectedT) ? null : "expected " + expectedT + ", got " + t;
            }
        });
        test(id + "b", title + " - exactly " + expected.size() + " valid schedule(s)", new Callable<String>() {
            public String call() {
                return compareSchedules(E.generate(data), expected);
            }
        });
    }

    // =====================================================================================
    // SAMPLE DATA SETS (same as SampleDataSets_AnswerKey.md)
    // =====================================================================================

    /** Data Set 1: no conflicts. Same days, but the subjects sit in separate time slots. */
    static List<List<Object>> dataSet1() {
        return ds(
                subj(S("DS2", "A", "Mon,Wed", "8:00 AM", "9:30 AM"),
                     S("DS2", "B", "Mon,Wed", "8:30 AM", "10:00 AM")),
                subj(S("OOP", "A", "Mon,Wed", "10:30 AM", "12:00 PM"),
                     S("OOP", "B", "Mon,Wed", "11:00 AM", "12:30 PM")),
                subj(S("Ethics", "A", "Mon,Wed", "1:00 PM", "2:30 PM"),
                     S("Ethics", "B", "Mon,Wed", "1:30 PM", "3:00 PM")));
    }

    /** Data Set 2: all conflicts. Every DS2 section overlaps every OOP section. */
    static List<List<Object>> dataSet2() {
        return ds(
                subj(S("DS2", "A", "Mon,Wed,Fri", "9:00 AM", "10:00 AM"),
                     S("DS2", "B", "Mon,Wed,Fri", "9:30 AM", "10:30 AM")),
                subj(S("OOP", "A", "Mon,Wed,Fri", "9:15 AM", "10:15 AM"),
                     S("OOP", "B", "Mon,Wed,Fri", "9:45 AM", "10:45 AM")));
    }

    /** Data Set 3: exactly one valid schedule (DS2-A, OOP-B, Ethics-A). */
    static List<List<Object>> dataSet3() {
        return ds(
                subj(S("DS2", "A", "Mon", "8:00 AM", "10:00 AM"),
                     S("DS2", "B", "Mon", "9:00 AM", "11:00 AM")),
                subj(S("OOP", "A", "Mon", "9:00 AM", "11:00 AM"),
                     S("OOP", "B", "Mon", "10:30 AM", "12:30 PM")),
                subj(S("Ethics", "A", "Mon", "1:00 PM", "3:00 PM"),
                     S("Ethics", "B", "Mon", "11:00 AM", "1:00 PM")));
    }

    /** Data Set 4: back-to-back classes (end = start is allowed) and a 1-minute overlap (not allowed). */
    static List<List<Object>> dataSet4() {
        return ds(
                subj(S("DS2", "A", "Mon", "8:00 AM", "10:00 AM"),
                     S("DS2", "B", "Mon", "10:00 AM", "12:00 PM")),
                subj(S("OOP", "A", "Mon", "10:00 AM", "12:00 PM"),
                     S("OOP", "B", "Mon", "8:00 AM", "10:00 AM"),
                     S("OOP", "C", "Mon", "9:59 AM", "11:00 AM")));
    }

    /** Data Set 5: realistic enrollment with multi-day sections (24 combinations, 13 valid). */
    static List<List<Object>> dataSet5() {
        return ds(
                subj(S("DS2", "A", "Mon,Wed", "8:00 AM", "9:30 AM"),
                     S("DS2", "B", "Tue,Thu", "8:00 AM", "9:30 AM")),
                subj(S("OOP", "A", "Mon,Wed", "9:00 AM", "10:30 AM"),
                     S("OOP", "B", "Tue,Thu", "10:00 AM", "11:30 AM"),
                     S("OOP", "C", "Fri", "8:00 AM", "11:00 AM")),
                subj(S("Ethics", "A", "Wed", "10:00 AM", "11:30 AM"),
                     S("Ethics", "B", "Fri", "1:00 PM", "2:30 PM")),
                subj(S("PE", "A", "Tue", "8:00 AM", "10:00 AM"),
                     S("PE", "B", "Sat", "8:00 AM", "10:00 AM")));
    }

    // =====================================================================================
    // THE TESTS
    // =====================================================================================
    public static void main(String[] args) {
        System.out.println("SmartClass test runner");
        System.out.println("Engine under test: " + E.name());
        System.out.println("------------------------------------------------------------");

        // ---------- Unit tests: time conversion ----------
        System.out.println("Unit tests: time conversion (TIME-TO-MINUTES)");
        final String[][] times = {
                {"8:00 AM", "480"}, {"12:00 AM", "0"}, {"12:00 PM", "720"},
                {"1:00 PM", "780"}, {"11:59 PM", "1439"}, {"9:59 AM", "599"}};
        for (final String[] t : times) {
            test("U-TIME", "\"" + t[0] + "\" -> " + t[1] + " minutes", new Callable<String>() {
                public String call() {
                    int got = E.toMinutes(t[0]);
                    return got == Integer.parseInt(t[1]) ? null : "expected " + t[1] + ", got " + got;
                }
            });
        }

        // ---------- Unit tests: overlap rule ----------
        System.out.println("Unit tests: overlap rule (Section 8.2)");
        overlapTest("Sample in 8.2: Mon 8-10 vs Mon 9-11 overlap",
                S("X", "1", "Mon", "8:00 AM", "10:00 AM"), S("Y", "1", "Mon", "9:00 AM", "11:00 AM"), true);
        overlapTest("Same time on different days does not conflict",
                S("X", "1", "Mon", "8:00 AM", "10:00 AM"), S("Y", "1", "Tue", "8:00 AM", "10:00 AM"), false);
        overlapTest("Back-to-back (ends 10:00, starts 10:00) does not conflict",
                S("X", "1", "Mon", "8:00 AM", "10:00 AM"), S("Y", "1", "Mon", "10:00 AM", "12:00 PM"), false);
        overlapTest("One-minute overlap (9:59 start vs 10:00 end) conflicts",
                S("X", "1", "Mon", "8:00 AM", "10:00 AM"), S("Y", "1", "Mon", "9:59 AM", "11:00 AM"), true);
        overlapTest("One class inside another conflicts",
                S("X", "1", "Mon", "8:00 AM", "12:00 PM"), S("Y", "1", "Mon", "9:00 AM", "10:00 AM"), true);
        overlapTest("Multi-day sections sharing one day (Wed) conflict",
                S("X", "1", "Mon,Wed", "8:00 AM", "10:00 AM"), S("Y", "1", "Wed,Fri", "9:00 AM", "11:00 AM"), true);
        overlapTest("Multi-day sections with no common day do not conflict",
                S("X", "1", "Mon,Wed", "8:00 AM", "10:00 AM"), S("Y", "1", "Tue,Thu", "8:00 AM", "10:00 AM"), false);
        overlapTest("Identical schedules conflict",
                S("X", "1", "Fri", "1:00 PM", "2:00 PM"), S("Y", "1", "Fri", "1:00 PM", "2:00 PM"), true);

        // ---------- Unit tests: counting formula ----------
        System.out.println("Unit tests: counting formula (Section 8.1 and 9.1)");
        countTest("2 x 2 x 2 = 8 (sample in 8.1)", new int[]{2, 2, 2}, "8");
        countTest("2 x 3 x 2 = 12 (example in 9.1)", new int[]{2, 3, 2}, "12");
        countTest("One subject with 5 sections = 5", new int[]{5}, "5");

        // ---------- Section 13 test cases ----------
        System.out.println("Section 13 test cases");
        runDataset("TC-01", "No conflicts (Data Set 1)", dataSet1(), "8",
                "DS2-A|OOP-A|Ethics-A", "DS2-A|OOP-A|Ethics-B", "DS2-A|OOP-B|Ethics-A", "DS2-A|OOP-B|Ethics-B",
                "DS2-B|OOP-A|Ethics-A", "DS2-B|OOP-A|Ethics-B", "DS2-B|OOP-B|Ethics-A", "DS2-B|OOP-B|Ethics-B");

        runDataset("TC-02", "All conflicts (Data Set 2)", dataSet2(), "4" /* no valid schedules */);

        runDataset("TC-03", "One valid schedule (Data Set 3)", dataSet3(), "8", "DS2-A|OOP-B|Ethics-A");

        runDataset("TC-04", "Back-to-back classes (Data Set 4)", dataSet4(), "6",
                "DS2-A|OOP-A", "DS2-B|OOP-B");

        // TC-05: invalid time entries
        test("TC-05a", "Invalid entries are rejected", new Callable<String>() {
            public String call() {
                String[][] bad = {
                        {"Mon", "9:00 AM", "8:00 AM"},   // end before start
                        {"Mon", "9:00 AM", "9:00 AM"},   // zero length
                        {"Mon", "25:00 PM", "9:00 AM"},  // hour out of range
                        {"Mon", "8:00", "9:00 AM"},      // missing AM/PM
                        {"Mon", "", "9:00 AM"},          // empty time
                        {"Mon", "8:75 AM", "9:00 AM"},   // minutes out of range
                        {"", "8:00 AM", "9:00 AM"},      // no days
                        {"Funday", "8:00 AM", "9:00 AM"} // unknown day
                };
                List<String> accepted = new ArrayList<String>();
                for (String[] row : bad) {
                    if (E.isValidEntry(row[0], row[1], row[2])) {
                        accepted.add(Arrays.toString(row));
                    }
                }
                return accepted.isEmpty() ? null : "wrongly accepted: " + accepted;
            }
        });
        test("TC-05b", "Valid entries are accepted", new Callable<String>() {
            public String call() {
                String[][] good = {
                        {"Mon,Wed", "8:00 AM", "9:30 AM"},
                        {"Sat", "12:00 AM", "11:59 PM"},
                        {"Fri", "1:00 PM", "2:30 PM"}
                };
                List<String> rejected = new ArrayList<String>();
                for (String[] row : good) {
                    if (!E.isValidEntry(row[0], row[1], row[2])) {
                        rejected.add(Arrays.toString(row));
                    }
                }
                return rejected.isEmpty() ? null : "wrongly rejected: " + rejected;
            }
        });
        test("TC-05c", "Malformed time text raises an error", new Callable<String>() {
            public String call() {
                String[] bad = {"", "abc", "13:00 PM", "8:75 AM", "8:00"};
                List<String> noError = new ArrayList<String>();
                for (String t : bad) {
                    try {
                        E.toMinutes(t);
                        noError.add("\"" + t + "\"");
                    } catch (IllegalArgumentException expected) {
                        // correct: the error was raised
                    }
                }
                return noError.isEmpty() ? null : "no error for: " + noError;
            }
        });

        // TC-06: a subject with 0 sections
        countTest("TC-06a", "A subject with 0 sections gives T = 0", new int[]{2, 0, 3}, "0");
        test("TC-06b", "A subject with 0 sections gives no schedules", new Callable<String>() {
            public String call() {
                List<List<Object>> data = ds(
                        subj(S("DS2", "A", "Mon", "8:00 AM", "9:00 AM"),
                             S("DS2", "B", "Mon", "9:00 AM", "10:00 AM")),
                        subj()); // OOP has no sections
                List<List<Object>> got = E.generate(data);
                return got.isEmpty() ? null : "expected no schedules, got " + got.size();
            }
        });

        // TC-07: large input (BigInteger)
        test("TC-07", "Large input: 25 subjects x 10 sections = 10^25 (more than a long can hold)",
                new Callable<String>() {
                    public String call() {
                        int[] c = new int[25];
                        Arrays.fill(c, 10);
                        BigInteger t = E.count(c);
                        String expected = "1" + "0000000000000000000000000"; // 10^25 has 25 zeros
                        if (t.compareTo(BigInteger.valueOf(Long.MAX_VALUE)) <= 0) {
                            return "the result fits in a long, so overflow is not being tested: " + t;
                        }
                        return t.toString().equals(expected) ? null : "expected " + expected + ", got " + t;
                    }
                });

        // TC-08: realistic multi-day enrollment
        runDataset("TC-08", "Realistic multi-day enrollment (Data Set 5)", dataSet5(), "24",
                "DS2-A|OOP-B|Ethics-A|PE-A", "DS2-A|OOP-B|Ethics-A|PE-B",
                "DS2-A|OOP-B|Ethics-B|PE-A", "DS2-A|OOP-B|Ethics-B|PE-B",
                "DS2-A|OOP-C|Ethics-A|PE-A", "DS2-A|OOP-C|Ethics-A|PE-B",
                "DS2-A|OOP-C|Ethics-B|PE-A", "DS2-A|OOP-C|Ethics-B|PE-B",
                "DS2-B|OOP-A|Ethics-B|PE-B", "DS2-B|OOP-B|Ethics-A|PE-B",
                "DS2-B|OOP-B|Ethics-B|PE-B", "DS2-B|OOP-C|Ethics-A|PE-B",
                "DS2-B|OOP-C|Ethics-B|PE-B");

        System.out.println("------------------------------------------------------------");
        System.out.println("Result: " + passed + " passed, " + failed + " failed (" + (passed + failed) + " checks)");
        System.exit(failed == 0 ? 0 : 1);
    }

    static void overlapTest(String title, final Object a, final Object b, final boolean expected) {
        test("U-OVERLAP", title, new Callable<String>() {
            public String call() {
                boolean ab = E.overlaps(a, b);
                boolean ba = E.overlaps(b, a);
                if (ab != ba) {
                    return "the rule is not symmetric: (a,b) = " + ab + " but (b,a) = " + ba;
                }
                return ab == expected ? null : "expected " + expected + ", got " + ab;
            }
        });
    }

    static void countTest(String title, final int[] sectionCounts, final String expected) {
        countTest("U-COUNT", title, sectionCounts, expected);
    }

    static void countTest(String id, String title, final int[] sectionCounts, final String expected) {
        test(id, title, new Callable<String>() {
            public String call() {
                BigInteger t = E.count(sectionCounts);
                return t.toString().equals(expected) ? null : "expected " + expected + ", got " + t;
            }
        });
    }

    // =====================================================================================
    // SKELETON for connecting the team's real code (fill in, then change `E` near the top)
    // =====================================================================================
    /*
    static class CheyEngine implements Engine {
        public String name() { return "Team code (Chey's Section class and algorithms)"; }

        public Object section(String subject, String name, String days, String start, String end) {
            return new Section(subject, name, days, start, end);      // adjust to the real constructor
        }
        public String id(Object o)                      { Section s = (Section) o; return s.getSubject() + "-" + s.getName(); }
        public int toMinutes(String time)               { return Scheduler.toMinutes(time); }
        public boolean isValidEntry(String d, String s, String e) { return Scheduler.isValidEntry(d, s, e); }
        public boolean overlaps(Object a, Object b)     { return Scheduler.overlaps((Section) a, (Section) b); }
        public BigInteger count(int[] counts)           { return Scheduler.countCombinations(counts); }

        public List<List<Object>> generate(List<List<Object>> perSubject) {
            // convert to List<List<Section>>, call Algorithm 2, convert the result back
            List<List<Section>> in = new ArrayList<List<Section>>();
            for (List<Object> subject : perSubject) {
                List<Section> row = new ArrayList<Section>();
                for (Object o : subject) row.add((Section) o);
                in.add(row);
            }
            List<List<Object>> out = new ArrayList<List<Object>>();
            for (List<Section> schedule : Scheduler.generateSchedules(in)) out.add(new ArrayList<Object>(schedule));
            return out;
        }
    }
    */
}