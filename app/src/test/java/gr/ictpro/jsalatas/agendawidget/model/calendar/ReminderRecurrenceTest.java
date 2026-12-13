package gr.ictpro.jsalatas.agendawidget.model.calendar;

import org.junit.Test;

import java.time.Instant;
import java.util.Collections;
import java.util.Date;
import java.util.TimeZone;

import gr.ictpro.jsalatas.agendawidget.model.calendar.ExtendedCalendarEvent.Reminder;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class ReminderRecurrenceTest {
    private static final TimeZone EASTERN = TimeZone.getTimeZone("America/New_York");
    private static final String ONE_WEDNESDAY = "FREQ=WEEKLY;UNTIL=20260916T035959Z;BYDAY=WE";
    private static final String EXCLUDED = "America/New_York;20260909T133000";
    private static final long START = Instant.parse("2026-09-09T17:30:00Z").toEpochMilli();
    private static final long WEEK = 7 * 86400000L;
    private final Reminder reminder = new Reminder(15, Reminder.REMINDER_NOTIFICATION);

    private Date fallback(String rule, String exdate) {
        return ReminderRecurrence.firstActive(START, rule, EASTERN, exdate, Collections.emptySet(), reminder);
    }

    @Test public void onlyOccurrenceWasCancelled() {
        assertNull(fallback(ONE_WEDNESDAY, EXCLUDED));
    }

    @Test public void validMeetingMissingFromProviderStillGetsReminder() {
        assertEquals(new Date(START), fallback(ONE_WEDNESDAY, null));
        assertEquals(new Date(START), fallback(ONE_WEDNESDAY, "20260909T131500"));
    }

    @Test public void exclusionsMatchStartTimeAcrossZones() {
        assertNull(fallback(ONE_WEDNESDAY, "20260909T173000Z"));
        assertNull(fallback(ONE_WEDNESDAY, "20260909T133000"));
        assertNull(fallback(ONE_WEDNESDAY, "America/Los_Angeles;20260909T103000"));
        assertEquals(new Date(START), fallback(ONE_WEDNESDAY, "20260909T133000Z"));
    }

    @Test public void skipsSeveralExclusionsButKeepsTheNextValidWeek() {
        assertEquals(new Date(START + 3 * WEEK), fallback("FREQ=WEEKLY;COUNT=4",
                EXCLUDED + ",20260916T133000\n20260923T173000Z"));
        assertNull(fallback("FREQ=WEEKLY;COUNT=2", EXCLUDED + ",20260916T133000"));
    }

    @Test public void cancelledOrMovedExceptionSupersedesOnlyOriginalSlot() {
        assertEquals(new Date(START + WEEK), ReminderRecurrence.firstActive(START, "FREQ=WEEKLY;COUNT=2",
                EASTERN, null, Collections.singleton(START), reminder));
        assertNull(ReminderRecurrence.firstActive(START, ONE_WEDNESDAY,
                EASTERN, null, Collections.singleton(START), reminder));
    }

    @Test public void acknowledgedAndExcludedOccurrencesAreBothSkipped() {
        reminder.ack = START / 1000L;
        assertEquals(new Date(START + 2 * WEEK), fallback("FREQ=WEEKLY;COUNT=3", "20260916T133000"));
        assertNull(fallback("FREQ=WEEKLY;COUNT=2", "20260916T133000"));
    }

    @Test public void floatingEndTimeUsesTheCalendarTimeZone() {
        assertEquals(new Date(START), fallback("FREQ=WEEKLY;UNTIL=20260909T133000", null));
        assertNull(fallback("FREQ=WEEKLY;UNTIL=20260909T132959", null));
    }

    @Test public void invalidExclusionDoesNotCreateAPhantomOccurrence() {
        assertNull(fallback(ONE_WEDNESDAY, "not-a-date"));
    }

    @Test public void daylightSavingChangeKeepsMeetingInLocalTime() {
        long october = Instant.parse("2026-10-28T17:30:00Z").toEpochMilli();
        assertEquals(Date.from(Instant.parse("2026-11-11T18:30:00Z")),
                ReminderRecurrence.firstActive(october, "FREQ=WEEKLY;COUNT=3", EASTERN,
                        "America/New_York;20261028T133000,20261104T133000", Collections.emptySet(), reminder));
    }

    @Test public void allDayDatesMatchMidnightUtc() {
        long midnight = Instant.parse("2026-09-09T00:00:00Z").toEpochMilli();
        for (String date : new String[]{"20260909", "20260909T000000Z"}) {
            assertNull(ReminderRecurrence.firstActive(midnight, "FREQ=DAILY;UNTIL=20260909",
                    TimeZone.getTimeZone("UTC"), date, Collections.emptySet(), reminder));
        }
    }

    @Test(timeout = 2000) public void snoozeRespectsCancellationsAndStopsOnAnOpenEndedSeries() {
        reminder.ack = START / 1000L + 5;
        reminder.absoluteTS = reminder.ack + 900;
        assertNull(fallback(ONE_WEDNESDAY, EXCLUDED));
        assertNull(fallback("FREQ=WEEKLY", EXCLUDED));
        assertEquals(new Date(START), fallback("FREQ=WEEKLY", null));
    }

    @Test public void earlySnoozeStillBelongsToTheFirstMeeting() {
        reminder.ack = START / 1000L - 900;
        reminder.absoluteTS = reminder.ack + 300;
        assertEquals(new Date(START), fallback(ONE_WEDNESDAY, null));
        assertNull(fallback(ONE_WEDNESDAY, EXCLUDED));
    }

    @Test public void cancelledSnoozeIsNotAssignedToAnEarlierWeek() {
        reminder.ack = (START + WEEK) / 1000L + 60;
        reminder.absoluteTS = reminder.ack + 300;
        assertNull(fallback("FREQ=WEEKLY;COUNT=2", "20260916T133000"));
    }
}
