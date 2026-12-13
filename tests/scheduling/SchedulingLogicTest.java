package scheduling;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigInteger;
import java.time.DayOfWeek;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import org.junit.jupiter.api.Test;

class SchedulingLogicTest {

    @Test
    void convertsTwelveHourTimesToMinutes() {
        assertEquals(480, SchedulingLogic.toMinutes("8:00 AM"));
        assertEquals(720, SchedulingLogic.toMinutes("12:00 PM"));
        assertEquals(0, SchedulingLogic.toMinutes("12:00 AM"));
        assertEquals(1439, SchedulingLogic.toMinutes("11:59 PM"));
        assertEquals(810, SchedulingLogic.toMinutes(" 1:30 pm "));
    }

    @Test
    void formatsMinutesAsTwelveHourTimes() {
        assertEquals("8:00 AM", SchedulingLogic.toTimeString(480));
        assertEquals("12:00 PM", SchedulingLogic.toTimeString(720));
        assertEquals("12:00 AM", SchedulingLogic.toTimeString(0));
        assertEquals("11:59 PM", SchedulingLogic.toTimeString(1439));
    }

    @Test
    void rejectsMalformedTimesWithAnExplanation() {
        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class, () -> SchedulingLogic.toMinutes("13:00 PM"));
        assertTrue(error.getMessage().contains("out of range"));
    }

    @Test
    void parsesCompactAndNamedDaysWithoutAmbiguousThursdayOrSaturdayCodes() {
        assertEquals(EnumSet.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
                SchedulingLogic.parseDays("MWF"));
        assertEquals(EnumSet.of(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY),
                SchedulingLogic.parseDays("TTh"));
        assertEquals(EnumSet.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY),
                SchedulingLogic.parseDays("Mon/Wed"));
        assertEquals(EnumSet.of(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY),
                SchedulingLogic.parseDays("Sa/S"));
    }

    @Test
    void detectsAnOverlapOnTheSameDay() {
        Section first = section("CS101", "A", "Mon", "8:00 AM", "9:00 AM");
        Section second = section("MATH", "A", "Mon", "8:30 AM", "9:30 AM");

        assertTrue(first.overlaps(second));
    }

    @Test
    void treatsBackToBackClassesAsNonOverlapping() {
        Section first = section("CS101", "A", "Mon", "8:00 AM", "9:00 AM");
        Section second = section("MATH", "A", "Mon", "9:00 AM", "10:00 AM");

        assertFalse(first.overlaps(second));
    }

    @Test
    void doesNotConflictOnDifferentDaysAtTheSameTime() {
        Section first = section("CS101", "A", "Mon", "8:00 AM", "9:00 AM");
        Section second = section("MATH", "A", "Tue", "8:00 AM", "9:00 AM");

        assertFalse(first.overlaps(second));
    }

    @Test
    void detectsPartialOverlapAcrossMultiDayMeetingPatterns() {
        Section first = section("CS101", "A", "MWF", "8:00 AM", "9:00 AM");
        Section second = section("MATH", "A", "Wed", "8:30 AM", "9:30 AM");

        assertTrue(first.overlaps(second));
    }

    @Test
    void countsCombinationsWithBigIntegerAndHandlesEmptyInputs() {
        Section first = section("CS101", "A", "Mon", "8:00 AM", "9:00 AM");
        Section second = section("CS101", "B", "Tue", "8:00 AM", "9:00 AM");
        List<Section> twoSections = Arrays.asList(first, second);

        assertEquals(BigInteger.valueOf(6), SchedulingLogic.countCombinations(
                Arrays.asList(twoSections, Arrays.asList(first, second, first))));
        assertEquals(BigInteger.ONE, SchedulingLogic.countCombinations(Collections.emptyList()));
        assertEquals(BigInteger.ZERO, SchedulingLogic.countCombinations(
                Arrays.asList(Collections.<Section>emptyList())));
        assertEquals(BigInteger.ONE.shiftLeft(100), SchedulingLogic.countCombinations(
                Collections.nCopies(100, twoSections)));
    }

    @Test
    void generatesSchedulesAndExplainsPruningEndToEnd() {
        Section csMonday = section("CS101", "A", "Mon", "8:00 AM", "9:00 AM");
        Section csTuesday = section("CS101", "B", "Tue", "8:00 AM", "9:00 AM");
        Section mathMonday = section("MATH", "A", "Mon", "8:30 AM", "9:30 AM");
        Section mathTuesday = section("MATH", "B", "Tue", "9:00 AM", "10:00 AM");
        List<List<Section>> input = Arrays.asList(
                Arrays.asList(csMonday, csTuesday),
                Arrays.asList(mathMonday, mathTuesday));

        List<List<Section>> schedules = SchedulingLogic.generateSchedules(input);
        ScheduleResult result = SchedulingLogic.generateWithExplanation(input);

        assertEquals(3, schedules.size());
        assertEquals(schedules, result.getSchedules());
        assertEquals(BigInteger.valueOf(4), result.getTotalCombinations());
        assertTrue(result.getExplanation().contains("Pruned MATH-A M 8:30 AM-9:30 AM"));
        assertTrue(result.getExplanation().contains("conflicts with CS101-A M 8:00 AM-9:00 AM"));
        assertTrue(result.getExplanation().contains("Valid schedule #1:"));
        assertTrue(result.getExplanation().contains(
                "Final summary: 4 total combination(s), 3 valid schedule(s), 1 pruned candidate branch(es)."));
    }

    @Test
    void anEmptyCourseListProducesOneEmptySchedule() {
        ScheduleResult result = SchedulingLogic.generateWithExplanation(Collections.emptyList());

        assertEquals(BigInteger.ONE, result.getTotalCombinations());
        assertEquals(1, result.getSchedules().size());
        assertTrue(result.getSchedules().get(0).isEmpty());
    }

    private Section section(String course, String id, String days, String start, String end) {
        return new Section(course, id, SchedulingLogic.parseDays(days),
                SchedulingLogic.toMinutes(start), SchedulingLogic.toMinutes(end));
    }
}
