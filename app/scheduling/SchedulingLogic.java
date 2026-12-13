package scheduling;

import java.math.BigInteger;
import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Pure Java utilities and algorithms for building conflict-free class schedules.
 */
public final class SchedulingLogic {
    private static final Pattern TIME_PATTERN =
            Pattern.compile("^(\\d{1,2}):(\\d{2})\\s*(AM|PM)$", Pattern.CASE_INSENSITIVE);

    private SchedulingLogic() {
    }

    /**
     * Converts a 12-hour clock time to minutes after midnight.
     *
     * @param time a time such as {@code 8:00 AM}
     * @return minutes after midnight
     * @throws IllegalArgumentException if the time is missing, malformed, or out of range
     */
    public static int toMinutes(String time) {
        if (time == null || time.trim().isEmpty()) {
            throw new IllegalArgumentException("Time must not be empty; expected a value such as 8:00 AM.");
        }
        String normalized = time.trim();
        Matcher matcher = TIME_PATTERN.matcher(normalized);
        if (!matcher.matches()) {
            throw new IllegalArgumentException("Invalid time \"" + normalized
                    + "\"; expected h:mm AM/PM, for example 8:00 AM.");
        }
        int hour = Integer.parseInt(matcher.group(1));
        int minute = Integer.parseInt(matcher.group(2));
        if (hour < 1 || hour > 12 || minute > 59) {
            throw new IllegalArgumentException("Time \"" + normalized
                    + "\" is out of range; hours must be 1-12 and minutes 00-59.");
        }
        // Convert 12 to 0 first; adding 12 below then handles noon but not midnight.
        hour %= 12;
        if (matcher.group(3).equalsIgnoreCase("PM")) {
            hour += 12;
        }
        return hour * 60 + minute;
    }

    /**
     * Formats minutes after midnight as a 12-hour clock time.
     *
     * @param minutes minutes after midnight, from 0 through 1439
     * @return formatted time such as {@code 8:00 AM}
     * @throws IllegalArgumentException if minutes is outside one day
     */
    public static String toTimeString(int minutes) {
        return Section.formatTime(minutes);
    }

    /**
     * Parses day names, delimited names, or compact day codes into an immutable set.
     * Compact examples include {@code MWF} and {@code TTh}; delimited examples include
     * {@code Mon/Wed}.
     *
     * @param text day names or codes
     * @return selected days in weekday order
     * @throws IllegalArgumentException if the input is empty or contains an unknown day
     */
    public static Set<DayOfWeek> parseDays(String text) {
        if (text == null || text.trim().isEmpty()) {
            throw new IllegalArgumentException("Days must not be empty; use a value such as MWF or Mon/Wed.");
        }
        EnumSet<DayOfWeek> days = EnumSet.noneOf(DayOfWeek.class);
        String[] tokens = text.trim().split("[,;/\\s]+");
        for (String token : tokens) {
            if (token.isEmpty()) {
                continue;
            }
            addDayToken(token, days);
        }
        if (days.isEmpty()) {
            throw new IllegalArgumentException("Days must include at least one weekday.");
        }
        return Collections.unmodifiableSet(EnumSet.copyOf(days));
    }

    /**
     * Formats selected days using compact codes such as {@code MWF} or {@code TTh}.
     *
     * @param days days to format
     * @return compact day string
     */
    public static String formatDays(Set<DayOfWeek> days) {
        return Section.formatDays(days);
    }

    /**
     * Counts the raw section combinations before checking schedule conflicts.
     *
     * @param sectionsPerCourse one list of available sections per course
     * @return the product of the available section counts
     * @throws IllegalArgumentException if the input or a course list is null
     */
    public static BigInteger countCombinations(List<List<Section>> sectionsPerCourse) {
        if (sectionsPerCourse == null) {
            throw new IllegalArgumentException("sectionsPerCourse must not be null.");
        }
        BigInteger total = BigInteger.ONE;
        for (List<Section> sections : sectionsPerCourse) {
            if (sections == null) {
                throw new IllegalArgumentException("A course section list must not be null.");
            }
            // BigInteger keeps the product exact, and ONE is the empty-list identity.
            total = total.multiply(BigInteger.valueOf(sections.size()));
            if (total.signum() == 0) {
                return BigInteger.ZERO;
            }
        }
        return total;
    }

    /**
     * Generates every conflict-free schedule, choosing exactly one section per course.
     *
     * @param sectionsPerCourse one list of available sections per course
     * @return all complete schedules without overlapping meetings
     * @throws IllegalArgumentException if the input, a course list, or a section is null
     */
    public static List<List<Section>> generateSchedules(List<List<Section>> sectionsPerCourse) {
        validateSections(sectionsPerCourse);
        List<List<Section>> results = new ArrayList<List<Section>>();
        new BacktrackingRun(sectionsPerCourse, null)
                .backtrack(0, new ArrayList<Section>(), results);
        return results;
    }

    /**
     * Counts combinations, generates schedules, and builds a detailed plain-text trace.
     *
     * @param sectionsPerCourse one list of available sections per course
     * @return schedules, raw combination count, and the explanation
     * @throws IllegalArgumentException if the input, a course list, or a section is null
     */
    public static ScheduleResult generateWithExplanation(List<List<Section>> sectionsPerCourse) {
        validateSections(sectionsPerCourse);
        BigInteger total = countCombinations(sectionsPerCourse);
        StringBuilder explanation = new StringBuilder();
        explanation.append("STEP 1: COUNT COMBINATIONS\n");
        explanation.append("-------------------------\n");

        StringBuilder multiplication = new StringBuilder();
        for (int i = 0; i < sectionsPerCourse.size(); i++) {
            List<Section> courseSections = sectionsPerCourse.get(i);
            String courseName = courseSections.isEmpty()
                    ? "Course " + (i + 1) : courseSections.get(0).getCourseCode();
            int count = courseSections.size();
            explanation.append(courseName).append(": ").append(count)
                    .append(count == 1 ? " section\n" : " sections\n");
            // Keep each factor in input order so the displayed product is easy to follow.
            if (multiplication.length() > 0) {
                multiplication.append(" x ");
            }
            multiplication.append(count);
        }
        if (multiplication.length() == 0) {
            multiplication.append('1');
        }
        explanation.append("Total raw combinations: ").append(multiplication)
                .append(" = ").append(total).append("\n\n");
        explanation.append("STEP 2: GENERATE CONFLICT-FREE SCHEDULES\n");
        explanation.append("----------------------------------------\n");
        explanation.append("Overlap rule: shared day and start1 < end2 and start2 < end1.\n");
        explanation.append("Back-to-back meetings do not overlap.\n");

        List<List<Section>> results = new ArrayList<List<Section>>();
        BacktrackingRun run = new BacktrackingRun(sectionsPerCourse, explanation);
        run.backtrack(0, new ArrayList<Section>(), results);
        // Report candidate rejections separately from the raw combinations and valid schedules.
        explanation.append("\nFinal summary: ").append(total).append(" total combination(s), ")
                .append(results.size()).append(" valid schedule(s), ")
                .append(run.prunedCount).append(" pruned candidate branch(es).\n");
        return new ScheduleResult(results, total, explanation.toString());
    }

    private static void validateSections(List<List<Section>> sectionsPerCourse) {
        if (sectionsPerCourse == null) {
            throw new IllegalArgumentException("sectionsPerCourse must not be null.");
        }
        for (List<Section> courseSections : sectionsPerCourse) {
            if (courseSections == null) {
                throw new IllegalArgumentException("A course section list must not be null.");
            }
            if (courseSections.contains(null)) {
                throw new IllegalArgumentException("A course section list must not contain null sections.");
            }
        }
    }

    private static final class BacktrackingRun {
        private final List<List<Section>> sectionsPerCourse;
        private final StringBuilder explanation;
        private int prunedCount;

        private BacktrackingRun(List<List<Section>> sectionsPerCourse, StringBuilder explanation) {
            this.sectionsPerCourse = sectionsPerCourse;
            this.explanation = explanation;
        }

        private void backtrack(int courseIndex, List<Section> current, List<List<Section>> results) {
            if (courseIndex == sectionsPerCourse.size()) {
                // Save a snapshot because current is mutated as recursion unwinds.
                results.add(new ArrayList<Section>(current));
                if (explanation != null) {
                    explanation.append("Valid schedule #").append(results.size()).append(": ")
                            .append(current).append('\n');
                }
                return;
            }
            for (Section candidate : sectionsPerCourse.get(courseIndex)) {
                Section conflict = firstConflict(candidate, current);
                if (conflict != null) {
                    // Report the rejected and chosen sections, then prune before exploring descendants.
                    prunedCount++;
                    if (explanation != null) {
                        explanation.append("Pruned ").append(candidate).append(" because it conflicts with ")
                                .append(conflict).append(".\n");
                    }
                    continue;
                }
                current.add(candidate);
                backtrack(courseIndex + 1, current, results);
                current.remove(current.size() - 1);
            }
        }
    }

    private static Section firstConflict(Section candidate, List<Section> current) {
        for (Section chosen : current) {
            if (candidate.overlaps(chosen)) {
                return chosen;
            }
        }
        return null;
    }

    private static void addDayToken(String token, EnumSet<DayOfWeek> days) {
        DayOfWeek namedDay = namedDay(token);
        if (namedDay != null) {
            days.add(namedDay);
            return;
        }

        String code = token.toLowerCase();
        int position = 0;
        while (position < code.length()) {
            char current = code.charAt(position);
            switch (current) {
                case 'm':
                    days.add(DayOfWeek.MONDAY);
                    position++;
                    break;
                case 't':
                    if (position + 1 < code.length() && code.charAt(position + 1) == 'h') {
                        days.add(DayOfWeek.THURSDAY);
                        position += 2;
                    } else {
                        days.add(DayOfWeek.TUESDAY);
                        position++;
                    }
                    break;
                case 'w':
                    days.add(DayOfWeek.WEDNESDAY);
                    position++;
                    break;
                case 'f':
                    days.add(DayOfWeek.FRIDAY);
                    position++;
                    break;
                case 's':
                    if (position + 1 < code.length() && code.charAt(position + 1) == 'a') {
                        days.add(DayOfWeek.SATURDAY);
                        position += 2;
                    } else if (position + 1 < code.length() && code.charAt(position + 1) == 'u') {
                        days.add(DayOfWeek.SUNDAY);
                        position += 2;
                    } else {
                        days.add(DayOfWeek.SUNDAY);
                        position++;
                    }
                    break;
                default:
                    throw unknownDay(token);
            }
        }
    }

    private static DayOfWeek namedDay(String token) {
        String name = token.toLowerCase();
        if (name.equals("mon") || name.equals("monday")) {
            return DayOfWeek.MONDAY;
        }
        if (name.equals("tue") || name.equals("tues") || name.equals("tuesday")) {
            return DayOfWeek.TUESDAY;
        }
        if (name.equals("wed") || name.equals("wednesday")) {
            return DayOfWeek.WEDNESDAY;
        }
        if (name.equals("thu") || name.equals("thur") || name.equals("thurs")
                || name.equals("thursday")) {
            return DayOfWeek.THURSDAY;
        }
        if (name.equals("fri") || name.equals("friday")) {
            return DayOfWeek.FRIDAY;
        }
        if (name.equals("sat") || name.equals("saturday")) {
            return DayOfWeek.SATURDAY;
        }
        if (name.equals("sun") || name.equals("sunday")) {
            return DayOfWeek.SUNDAY;
        }
        return null;
    }

    private static IllegalArgumentException unknownDay(String token) {
        return new IllegalArgumentException("Unknown day code \"" + token
                + "\"; use M, T, W, Th, F, Sa, S or full day names.");
    }
}
