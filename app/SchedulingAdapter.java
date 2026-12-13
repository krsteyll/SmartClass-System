import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import scheduling.ScheduleResult;
import scheduling.SchedulingLogic;
import scheduling.Section;

/**
 * Adapts the pure scheduling API to the existing GUI's solver interface.
 */
final class SchedulingAdapter implements SolverEngine {

    /**
     * Converts GUI model objects to pure sections, runs the scheduler, and maps results back.
     *
     * @param subjects sections grouped by course in the existing GUI model
     * @return the result shape expected by the existing GUI
     */
    @Override
    public SolveResult solve(List<List<ClassSection>> subjects) {
        if (subjects == null) {
            throw new IllegalArgumentException("subjects must not be null.");
        }
        Map<Section, ClassSection> originalSections = new IdentityHashMap<Section, ClassSection>();
        List<List<Section>> sectionsPerCourse = new ArrayList<List<Section>>();
        for (List<ClassSection> subject : subjects) {
            if (subject == null) {
                throw new IllegalArgumentException("A subject section list must not be null.");
            }
            List<Section> sections = new ArrayList<Section>();
            for (ClassSection source : subject) {
                if (source == null) {
                    throw new IllegalArgumentException("A subject section must not be null.");
                }
                List<Section.Meeting> meetings = new ArrayList<Section.Meeting>();
                for (ClassSection.Meeting meeting : source.getMeetings()) {
                    meetings.add(new Section.Meeting(
                            SchedulingLogic.parseDays(meeting.daysText()),
                            meeting.getStart(),
                            meeting.getEnd()));
                }
                Section section = Section.withMeetings(
                        source.getSubject(), source.getName(), meetings);
                sections.add(section);
                originalSections.put(section, source);
            }
            sectionsPerCourse.add(sections);
        }

        ScheduleResult result = SchedulingLogic.generateWithExplanation(sectionsPerCourse);
        List<List<ClassSection>> schedules = new ArrayList<List<ClassSection>>();
        for (List<Section> schedule : result.getSchedules()) {
            List<ClassSection> originalSchedule = new ArrayList<ClassSection>();
            for (Section section : schedule) {
                originalSchedule.add(originalSections.get(section));
            }
            schedules.add(originalSchedule);
        }
        List<String> explanationLines = result.getExplanation().isEmpty()
                ? Collections.<String>emptyList()
                : Arrays.asList(result.getExplanation().split("\\R"));
        return new SolveResult(result.getTotalCombinations(), schedules, explanationLines, false);
    }
}
