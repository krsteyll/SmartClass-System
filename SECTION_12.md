# Section 12: Source Code Excerpts

## 1. Section model fields

These fields separate course and section identity from meeting data. The scalar meeting fields describe the first pattern, while the list preserves every recurring pattern.

```java
    private final String courseCode;
    private final String sectionId;
    // These scalar fields describe the first meeting; meetings retains every recurring pattern.
    private final Set<DayOfWeek> days;
    private final int startMinutes;
    private final int endMinutes;
    private final List<Meeting> meetings;
```

## 2. Overlap check

The method checks all meeting pairs and requires a shared day plus strict interval overlap. Strict comparisons allow classes to meet back-to-back.

```java
    public boolean overlaps(Section other) {
        if (other == null) {
            throw new IllegalArgumentException("other section must not be null.");
        }
        for (Meeting first : meetings) {
            for (Meeting second : other.meetings) {
                if (!Collections.disjoint(first.days, second.days)
                        && first.startMinutes < second.endMinutes
                        && second.startMinutes < first.endMinutes) {
                    // Strict inequalities keep back-to-back meetings conflict-free.
                    return true;
                }
            }
        }
        return false;
    }
```

## 3. Time conversion

The parser trims input and rejects malformed or out-of-range values. Converting 12 to zero before applying the PM adjustment handles midnight and noon correctly.

```java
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
```

## 4. Combination counter

Each course contributes its number of available sections as a factor. `BigInteger` avoids overflow, and its initial value of one gives the correct result for an empty course list.

```java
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
```

## 5. Recursive backtracking and pruning

The base case saves a copy of the completed schedule. A candidate that overlaps a previously chosen section is recorded and skipped immediately, so its descendants are never explored.

```java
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
```

## 6. Explanation builder

The explanation lists section counts and their multiplication, then delegates schedule exploration to the same backtracking routine. It concludes with raw combinations, valid schedules, and pruned candidate branches.

```java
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
```
