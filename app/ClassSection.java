import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class ClassSection {

    static final String[] DAY_NAMES = {"Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"};
    private static final String[] FULL_DAY_NAMES =
            {"monday", "tuesday", "wednesday", "thursday", "friday", "saturday", "sunday"};

    private static final Pattern TIME_PATTERN =
            Pattern.compile("^(\\d{1,2}):(\\d{2})\\s*(AM|PM)$", Pattern.CASE_INSENSITIVE);

    private final String subject;
    private final String name;
    private final List<Meeting> meetings;

    private ClassSection(String subject, String name, List<Meeting> meetings) {
        this.subject = subject;
        this.name = name;
        this.meetings = Collections.unmodifiableList(new ArrayList<Meeting>(meetings));
    }

    static final class Meeting {
        private final Set<String> days;
        private final int start;
        private final int end;

        private Meeting(Set<String> days, int start, int end) {
            this.days = Collections.unmodifiableSet(days);
            this.start = start;
            this.end = end;
        }

        Set<String> getDays() { return days; }
        int getStart() { return start; }
        int getEnd() { return end; }

        // OVERLAPS (Section 8.2): two meetings conflict only if they share a day
        // AND Start1 < End2 AND Start2 < End1. The strict "<" means back-to-back classes do not conflict.
        boolean overlaps(Meeting other) {
            boolean shareDay = false;
            for (String d : days) {
                if (other.days.contains(d)) {
                    shareDay = true;
                    break;
                }
            }
            if (!shareDay) {
                return false;
            }
            return start < other.end && other.start < end;
        }

        String daysText() {
            return String.join(",", new ArrayList<String>(days));
        }

        String timeText() {
            return formatMinutes(start) + " - " + formatMinutes(end);
        }

        @Override
        public String toString() {
            return daysText() + " " + timeText();
        }
    }

    static Meeting meeting(String days, String start, String end) {
        Set<String> daySet = parseDays(days);
        int s = toMinutes(start);
        int e = toMinutes(end);
        if (s >= e) {
            throw new IllegalArgumentException("The end time must be after the start time.");
        }
        return new Meeting(daySet, s, e);
    }

    static ClassSection of(String subject, String name, List<Meeting> meetings) {
        if (meetings.isEmpty()) {
            throw new IllegalArgumentException("A section needs at least one meeting.");
        }
        return new ClassSection(subject.trim(), name.trim(), meetings);
    }

    static ClassSection create(String subject, String name, String days, String start, String end) {
        return of(subject, name, Collections.singletonList(meeting(days, start, end)));
    }

    static Set<String> parseDays(String text) {
        if (text == null || text.trim().isEmpty()) {
            throw new IllegalArgumentException("Days is empty. Example: Mon,Wed");
        }
        boolean[] picked = new boolean[DAY_NAMES.length];
        boolean any = false;
        for (String token : text.trim().split("[,;/\\s]+")) {
            if (token.isEmpty()) {
                continue;
            }
            int idx = dayIndexOf(token);
            if (idx < 0) {
                throw new IllegalArgumentException("Unknown day \"" + token + "\". Use Mon, Tue, Wed, "
                        + "Thu, Fri, Sat or Sun, separated by commas.");
            }
            picked[idx] = true;
            any = true;
        }
        if (!any) {
            throw new IllegalArgumentException("Days is empty. Example: Mon,Wed");
        }
        Set<String> ordered = new LinkedHashSet<String>();
        for (int i = 0; i < picked.length; i++) {
            if (picked[i]) {
                ordered.add(DAY_NAMES[i]);
            }
        }
        return ordered;
    }

    private static int dayIndexOf(String token) {
        String t = token.toLowerCase();
        for (int i = 0; i < DAY_NAMES.length; i++) {
            if (t.equals(DAY_NAMES[i].toLowerCase()) || t.equals(FULL_DAY_NAMES[i])) {
                return i;
            }
        }
        return -1;
    }

    static int dayIndex(String canonicalDay) {
        return dayIndexOf(canonicalDay);
    }

    // TIME-TO-MINUTES (Section 10.2): converts "8:00 AM" to minutes after midnight (8:00 AM = 480).
    // Throws an error with a readable message if the time is malformed or out of range.
    static int toMinutes(String text) {
        if (text == null || text.trim().isEmpty()) {
            throw new IllegalArgumentException("Time is empty. Example: 8:00 AM");
        }
        Matcher m = TIME_PATTERN.matcher(text.trim());
        if (!m.matches()) {
            throw new IllegalArgumentException("\"" + text.trim() + "\" is not a valid time. "
                    + "Use the format h:mm AM/PM, for example 8:00 AM.");
        }
        int h = Integer.parseInt(m.group(1));
        int mm = Integer.parseInt(m.group(2));
        if (h < 1 || h > 12 || mm > 59) {
            throw new IllegalArgumentException("\"" + text.trim() + "\" is out of range. "
                    + "Hours are 1 to 12 and minutes are 00 to 59.");
        }
        // 12 AM becomes 0, and 12 PM becomes 0 before 12 is added for PM
        h = h % 12;
        if (m.group(3).equalsIgnoreCase("PM")) {
            h += 12;
        }
        return h * 60 + mm;
    }

    static String formatMinutes(int minutes) {
        int h24 = minutes / 60;
        int mm = minutes % 60;
        int h12 = h24 % 12 == 0 ? 12 : h24 % 12;
        return h12 + ":" + (mm < 10 ? "0" : "") + mm + (h24 < 12 ? " AM" : " PM");
    }

    // Two sections conflict if any meeting of one overlaps any meeting of the other.
    boolean overlaps(ClassSection other) {
        return firstOverlap(other) != null;
    }

    private Meeting[] firstOverlap(ClassSection other) {
        for (Meeting a : meetings) {
            for (Meeting b : other.meetings) {
                if (a.overlaps(b)) {
                    return new Meeting[]{a, b};
                }
            }
        }
        return null;
    }

    String overlapDetail(ClassSection other) {
        Meeting[] pair = firstOverlap(other);
        return pair == null ? "" : pair[0] + " overlaps " + other.getId() + " " + pair[1];
    }

    // Writes the overlap check with the real numbers, for the Explanation panel.
    String[] overlapReport(ClassSection other) {
        Meeting[] pair = firstOverlap(other);
        if (pair == null) {
            return null;
        }
        return new String[]{
                pair[0].toString(),
                pair[1].toString(),
                formatMinutes(pair[0].getStart()) + " < " + formatMinutes(pair[1].getEnd()) + "  = true",
                formatMinutes(pair[1].getStart()) + " < " + formatMinutes(pair[0].getEnd()) + "  = true"};
    }

    String getSubject() { return subject; }
    String getName() { return name; }
    List<Meeting> getMeetings() { return meetings; }
    boolean hasSeveralMeetings() { return meetings.size() > 1; }

    Set<String> getDays() { return meetings.get(0).getDays(); }
    int getStart() { return meetings.get(0).getStart(); }
    int getEnd() { return meetings.get(0).getEnd(); }

    String getId() { return subject + "-" + name; }

    String daysText() { return meetings.get(0).daysText(); }

    String timeText() { return meetings.get(0).timeText(); }

    String scheduleText() {
        StringBuilder sb = new StringBuilder();
        for (Meeting m : meetings) {
            sb.append(sb.length() == 0 ? "" : "; ").append(m);
        }
        return sb.toString();
    }

    @Override
    public String toString() {
        return getId() + " (" + scheduleText() + ")";
    }

    static List<ClassSection> listOf(ClassSection... sections) {
        List<ClassSection> list = new ArrayList<ClassSection>();
        Collections.addAll(list, sections);
        return list;
    }
}
