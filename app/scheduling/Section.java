package scheduling;

import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * One course section and its recurring meeting times.
 */
public final class Section {
    private final String courseCode;
    private final String sectionId;
    // These scalar fields describe the first meeting; meetings retains every recurring pattern.
    private final Set<DayOfWeek> days;
    private final int startMinutes;
    private final int endMinutes;
    private final List<Meeting> meetings;

    /**
     * Creates a section with one meeting pattern.
     *
     * @param courseCode course identifier
     * @param sectionId section identifier
     * @param days days on which the meeting occurs
     * @param startMinutes meeting start, measured from midnight
     * @param endMinutes meeting end, measured from midnight
     */
    public Section(String courseCode, String sectionId, Set<DayOfWeek> days,
                   int startMinutes, int endMinutes) {
        this(courseCode, sectionId,
                Collections.singletonList(new Meeting(days, startMinutes, endMinutes)));
    }

    private Section(String courseCode, String sectionId, List<Meeting> meetings) {
        this.courseCode = requireText(courseCode, "courseCode");
        this.sectionId = requireText(sectionId, "sectionId");
        if (meetings == null || meetings.isEmpty()) {
            throw new IllegalArgumentException("A section must have at least one meeting.");
        }
        List<Meeting> copy = new ArrayList<Meeting>(meetings);
        if (copy.contains(null)) {
            throw new IllegalArgumentException("A section cannot contain a null meeting.");
        }
        this.meetings = Collections.unmodifiableList(copy);
        Meeting firstMeeting = copy.get(0);
        this.days = firstMeeting.getDays();
        this.startMinutes = firstMeeting.getStartMinutes();
        this.endMinutes = firstMeeting.getEndMinutes();
    }

    /**
     * Creates a section with more than one meeting pattern, such as a lecture and a lab.
     *
     * @param courseCode course identifier
     * @param sectionId section identifier
     * @param meetings immutable snapshot of the section's meeting patterns
     * @return the new section
     */
    public static Section withMeetings(String courseCode, String sectionId, List<Meeting> meetings) {
        return new Section(courseCode, sectionId, meetings);
    }

    /**
     * Returns the course identifier.
     *
     * @return course identifier
     */
    public String getCourseCode() {
        return courseCode;
    }

    /**
     * Returns the section identifier.
     *
     * @return section identifier
     */
    public String getSectionId() {
        return sectionId;
    }

    /**
     * Returns the days of the first meeting pattern.
     *
     * @return an immutable set of meeting days
     */
    public Set<DayOfWeek> getDays() {
        return days;
    }

    /**
     * Returns the start time of the first meeting pattern.
     *
     * @return minutes after midnight
     */
    public int getStartMinutes() {
        return startMinutes;
    }

    /**
     * Returns the end time of the first meeting pattern.
     *
     * @return minutes after midnight
     */
    public int getEndMinutes() {
        return endMinutes;
    }

    /**
     * Returns every meeting pattern in this section.
     *
     * @return immutable meeting list
     */
    public List<Meeting> getMeetings() {
        return meetings;
    }

    /**
     * Checks whether any meeting in this section overlaps any meeting in another section.
     *
     * @param other section to compare with
     * @return {@code true} when at least one meeting pair conflicts
     */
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

    /**
     * Formats a set of days using compact, unambiguous day codes.
     *
     * @param days days to format
     * @return compact day string such as {@code MWF} or {@code TTh}
     */
    public static String formatDays(Set<DayOfWeek> days) {
        if (days == null || days.isEmpty()) {
            throw new IllegalArgumentException("At least one day is required.");
        }
        Set<DayOfWeek> ordered = EnumSet.copyOf(days);
        StringBuilder text = new StringBuilder();
        for (DayOfWeek day : ordered) {
            switch (day) {
                case MONDAY: text.append('M'); break;
                case TUESDAY: text.append('T'); break;
                case WEDNESDAY: text.append('W'); break;
                case THURSDAY: text.append("Th"); break;
                case FRIDAY: text.append('F'); break;
                case SATURDAY: text.append("Sa"); break;
                case SUNDAY: text.append('S'); break;
                default: throw new IllegalArgumentException("Unsupported day: " + day);
            }
        }
        return text.toString();
    }

    static String formatTime(int minutes) {
        if (minutes < 0 || minutes >= 24 * 60) {
            throw new IllegalArgumentException("Minutes must be between 0 and 1439.");
        }
        int hour24 = minutes / 60;
        int hour12 = hour24 % 12 == 0 ? 12 : hour24 % 12;
        int minute = minutes % 60;
        return hour12 + ":" + (minute < 10 ? "0" : "") + minute
                + (hour24 < 12 ? " AM" : " PM");
    }

    private static String requireText(String value, String name) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(name + " must not be empty.");
        }
        return value.trim();
    }

    @Override
    public String toString() {
        StringBuilder text = new StringBuilder(courseCode).append('-').append(sectionId).append(' ');
        for (int i = 0; i < meetings.size(); i++) {
            if (i > 0) {
                text.append("; ");
            }
            text.append(meetings.get(i));
        }
        return text.toString();
    }

    /**
     * A single recurring meeting pattern belonging to a section.
     */
    public static final class Meeting {
        private final Set<DayOfWeek> days;
        private final int startMinutes;
        private final int endMinutes;

        /**
         * Creates a recurring meeting pattern.
         *
         * @param days days on which it occurs
         * @param startMinutes start time, measured from midnight
         * @param endMinutes end time, measured from midnight
         */
        public Meeting(Set<DayOfWeek> days, int startMinutes, int endMinutes) {
            if (days == null || days.isEmpty()) {
                throw new IllegalArgumentException("A meeting must have at least one day.");
            }
            if (startMinutes < 0 || endMinutes >= 24 * 60 || startMinutes >= endMinutes) {
                throw new IllegalArgumentException("Meeting times must be within one day and end after they start.");
            }
            this.days = Collections.unmodifiableSet(
                    new LinkedHashSet<DayOfWeek>(EnumSet.copyOf(days)));
            this.startMinutes = startMinutes;
            this.endMinutes = endMinutes;
        }

        /**
         * Returns the immutable set of meeting days.
         *
         * @return meeting days
         */
        public Set<DayOfWeek> getDays() {
            return days;
        }

        /**
         * Returns the meeting start time.
         *
         * @return minutes after midnight
         */
        public int getStartMinutes() {
            return startMinutes;
        }

        /**
         * Returns the meeting end time.
         *
         * @return minutes after midnight
         */
        public int getEndMinutes() {
            return endMinutes;
        }

        @Override
        public String toString() {
            return formatDays(days) + " " + formatTime(startMinutes) + "-" + formatTime(endMinutes);
        }
    }
}
