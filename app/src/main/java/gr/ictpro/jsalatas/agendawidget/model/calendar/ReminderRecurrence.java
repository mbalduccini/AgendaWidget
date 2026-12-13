package gr.ictpro.jsalatas.agendawidget.model.calendar;

import org.dmfs.rfc5545.DateTime;
import org.dmfs.rfc5545.recur.InvalidRecurrenceRuleException;
import org.dmfs.rfc5545.recur.RecurrenceRule;
import org.dmfs.rfc5545.recur.RecurrenceRuleIterator;

import java.util.Date;
import java.util.HashSet;
import java.util.Set;
import java.util.TimeZone;

import gr.ictpro.jsalatas.agendawidget.model.calendar.ExtendedCalendarEvent.Reminder;

/** Recurrence fallback for calendars where Android doesn't expand a valid meeting. */
final class ReminderRecurrence {
    private ReminderRecurrence() {}

    static Date firstActive(long startMillis, String rrule, TimeZone zone, String exdate,
                            Set<Long> overriddenStarts, Reminder reminder) {
        try {
            RecurrenceRule rule = new RecurrenceRule(rrule);
            DateTime until = rule.getUntil();
            if (until != null && until.isFloating() && !until.isAllDay()) {
                rule.setUntil(until.swapTimeZone(zone));
            }
            RecurrenceRuleIterator occurrences = rule.iterator(startMillis, zone);
            Set<Long> excluded = excludedStarts(exdate, zone, startMillis);
            boolean snoozed = reminder.absoluteTS != -1L;
            long cutoff = reminder.ack == -1L ? reminder.absoluteTS : reminder.ack;
            if (!snoozed && reminder.ack >= 0) {
                occurrences.fastForward((reminder.ack + reminder.minutes * 60L) * 1000L);
            }
            Date snoozedOccurrence = null;
            while (occurrences.hasNext()) {
                long begin = occurrences.nextMillis();
                long seconds = begin / 1000L;
                boolean skipped = excluded.contains(begin) || overriddenStarts.contains(begin);
                if (snoozed) {
                    // A snooze may be set before the first meeting starts. Stop at the
                    // first later occurrence, even when the series has no end date.
                    if (seconds > cutoff) {
                        if (begin == startMillis && !skipped) return new Date(begin);
                        break;
                    }
                    // Don't move a cancelled snooze back to an older occurrence.
                    snoozedOccurrence = skipped ? null : new Date(begin);
                } else if (!skipped && seconds - reminder.minutes * 60L > reminder.ack) {
                    return new Date(begin);
                }
            }
            return snoozedOccurrence;
        } catch (InvalidRecurrenceRuleException | IllegalArgumentException e) {
            // An unusable rule or exclusion list cannot safely supply a missing instance.
            return null;
        }
    }

    // Android stores a list as [TZID;]date,date,... . A trailing Z always means UTC.
    private static Set<Long> excludedStarts(String exdate, TimeZone eventZone, long startMillis) {
        Set<Long> excluded = new HashSet<>();
        if (exdate == null || exdate.trim().isEmpty()) return excluded;

        DateTime start = new DateTime(eventZone, startMillis);
        for (String line : exdate.split("\\r?\\n")) {
            int separator = line.indexOf(';');
            TimeZone zone = separator < 0 ? eventZone : TimeZone.getTimeZone(line.substring(0, separator));
            for (String value : line.substring(separator + 1).split(",")) {
                DateTime date = DateTime.parse(zone, value.trim());
                if (date.isAllDay()) {
                    // Match a date-only exclusion at the series' local start time.
                    date = new DateTime(eventZone, date.getYear(), date.getMonth(), date.getDayOfMonth(),
                            start.getHours(), start.getMinutes(), start.getSeconds());
                }
                excluded.add(date.getTimestamp());
            }
        }
        return excluded;
    }
}
