package gr.ictpro.jsalatas.agendawidget.ui;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.SystemClock;
import android.service.notification.StatusBarNotification;
import android.support.test.InstrumentationRegistry;
import android.support.test.runner.AndroidJUnit4;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import gr.ictpro.jsalatas.agendawidget.model.EventItem;
import gr.ictpro.jsalatas.agendawidget.model.calendar.ExtendedCalendarEvent;
import gr.ictpro.jsalatas.agendawidget.model.settings.Settings;

import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class ReminderGroupRefreshTest {
    private final Context context = InstrumentationRegistry.getTargetContext();
    private final AtomicInteger swipeCallbacks = new AtomicInteger();
    private final BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            swipeCallbacks.incrementAndGet();
        }
    };
    private NotificationManager manager;
    private AgendaUpdateService service;
    private String originalGrouping;

    @Before public void setUp() {
        manager = context.getSystemService(NotificationManager.class);
        originalGrouping = Settings.getStringPref(context, "separateRemindersByCalendar", AgendaUpdateService.appWidgetId);
        manager.createNotificationChannel(new NotificationChannel(AgendaUpdateService.NOTIFICATION_CHANNEL_ID,
                "Reminder refresh test", NotificationManager.IMPORTANCE_LOW));
        context.registerReceiver(receiver, new IntentFilter(AgendaUpdateService.ACTION_SWIPE_DISMISS));
        createService();
    }

    private void createService() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> service = new AgendaUpdateService() {
            { attachBaseContext(context); }
        });
    }

    @After public void tearDown() {
        manager.cancelAll();
        // Give Android time to remove the batch and decay its per-package enqueue rate.
        SystemClock.sleep(1500);
        context.unregisterReceiver(receiver);
        Settings.setPref(context, "separateRemindersByCalendar", AgendaUpdateService.appWidgetId, originalGrouping);
    }

    @Test public void renewsAgedCalendarSummaryAndKeepsOtherCalendarActive() {
        exerciseRefresh(true);
    }

    @Test public void upgradesLegacySummaryWithCombinedCalendars() {
        exerciseRefresh(false);
    }

    private void exerciseRefresh(boolean separateCalendars) {
        Settings.setPref(context, "separateRemindersByCalendar", AgendaUpdateService.appWidgetId,
                Boolean.toString(separateCalendars));
        Date start = new Date(System.currentTimeMillis() - 60_000);
        service.events.add(new Reminder(1, 31, start));
        service.events.add(new Reminder(2, 31, start));
        service.events.add(new Reminder(3, 18, start));
        service.updateNotifications(context);

        String group = service.reminderNotificationGroupKey(context, 31);
        String otherChild = service.eventNotificationTag(service.eventNotificationKey(3, start.getTime()));
        StatusBarNotification original = awaitPost(group, 0);
        long otherPost = awaitPost(otherChild, 0).getPostTime();
        if (separateCalendars) {
            awaitPost(service.reminderNotificationGroupKey(context, 18), 0);
        }
        // This manual replacement is also a notification update on the same channel.
        SystemClock.sleep(AgendaUpdateService.MIN_NOTIFICATION_POST_INTERVAL_MS + 100);
        Notification expiring = Notification.Builder.recoverBuilder(context, original.getNotification())
                .setTimeoutAfter(6000).build();
        if (separateCalendars) {
            expiring.extras.putLong(AgendaUpdateService.EXTRA_NOTIFICATION_CREATED_AT,
                    System.currentTimeMillis() - AgendaUpdateService.REMINDER_NOTIFICATION_REFRESH_INTERVAL_MS);
        } else {
            expiring.extras.remove(AgendaUpdateService.EXTRA_NOTIFICATION_CREATED_AT);
        }
        manager.notify(group, AgendaUpdateService.SUMMARY_NOTIFICATION_ID, expiring);
        long oldPost = awaitPost(group, original.getPostTime()).getPostTime();
        long started = System.currentTimeMillis();
        service.updateNotifications(context);
        StatusBarNotification renewed = awaitPost(group, oldPost);
        long createdAt = renewed.getNotification().extras.getLong(AgendaUpdateService.EXTRA_NOTIFICATION_CREATED_AT);
        assertTrue(createdAt >= started);
        assertEquals(Notification.GROUP_ALERT_CHILDREN, renewed.getNotification().getGroupAlertBehavior());
        String firstChild = service.eventNotificationTag(service.eventNotificationKey(1, start.getTime()));
        String secondChild = service.eventNotificationTag(service.eventNotificationKey(2, start.getTime()));
        assertTrue(awaitPost(firstChild, 0).getPostTime() >= started);
        assertTrue(awaitPost(secondChild, 0).getPostTime() >= started);
        long otherPostAfterRefresh = awaitPost(otherChild, 0).getPostTime();
        if (separateCalendars) {
            assertEquals(otherPost, otherPostAfterRefresh);
        } else {
            assertTrue(otherPostAfterRefresh >= started);
        }

        // A cold service adopts the existing summary's age, including when its count changes.
        List<EventItem> events = service.events;
        createService();
        service.events.addAll(events);
        service.events.remove(1);
        service.updateNotifications(context);
        StatusBarNotification updated = awaitPost(group, renewed.getPostTime());
        assertEquals(createdAt, updated.getNotification().extras.getLong(AgendaUpdateService.EXTRA_NOTIFICATION_CREATED_AT));
        service.updateNotifications(context);
        SystemClock.sleep(6500);
        assertEquals(updated.getPostTime(), awaitPost(group, 0).getPostTime());
        assertNotNull(awaitPost(firstChild, 0).getNotification().deleteIntent);
        assertNotNull(awaitPost(otherChild, 0));
        assertEquals(0, swipeCallbacks.get());
    }

    @Test public void overflowLeavesUiResponsiveAndPromotesTheNextReminder() {
        Settings.setPref(context, "separateRemindersByCalendar", AgendaUpdateService.appWidgetId, "false");
        final int count = 60;
        long base = System.currentTimeMillis() - 120_000;
        List<EventItem> reminders = new ArrayList<>();
        for (int i = 1; i <= count; i++) {
            reminders.add(new Reminder(i, 31, new Date(base + i * 1000L)));
        }
        service.events = reminders;

        // Also exercise the package budget for notifications outside the reminder group.
        Notification unrelated = new Notification.Builder(context, AgendaUpdateService.NOTIFICATION_CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle("Other notification")
                .setGroup("other").build();
        manager.notify(99, unrelated);
        manager.notify(100, unrelated);
        long started = SystemClock.elapsedRealtime();
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> service.updateNotifications(context));
        assertTrue("main thread waited for posting", SystemClock.elapsedRealtime() - started < 2000);

        // Two unrelated posts, the app summary, foreground service and Android auto-summary.
        int children = AgendaUpdateService.MAX_PACKAGE_NOTIFICATIONS - 5;
        int waitingId = count - children;
        String waiting = service.eventNotificationTag(service.eventNotificationKey(waitingId, base + waitingId * 1000L));
        String newest = service.eventNotificationTag(service.eventNotificationKey(count, base + count * 1000L));
        String group = service.reminderNotificationGroupKey(context, 31);
        StatusBarNotification summary = awaitPost(group, 0, 45000);
        assertEquals(count + " reminders triggered", summary.getNotification().extras.getCharSequence(Notification.EXTRA_TITLE));
        assertTrue(manager.getActiveNotifications().length <= AgendaUpdateService.MAX_PACKAGE_NOTIFICATIONS);
        int displayed = 0;
        for (StatusBarNotification n : manager.getActiveNotifications()) {
            if (service.isEventNotificationTag(n.getTag())) displayed++;
        }
        assertEquals(children, displayed);
        assertEquals(count, service.numTriggeredEvents());
        for (StatusBarNotification n : manager.getActiveNotifications()) {
            assertNotEquals(waiting, n.getTag());
        }

        // Repeated full-capacity scans must leave the visible posts alone.
        long newestPost = awaitPost(newest, 0).getPostTime();
        service.updateNotifications(context);
        SystemClock.sleep(1000);
        assertEquals(newestPost, awaitPost(newest, 0).getPostTime());
        assertEquals(summary.getPostTime(), awaitPost(group, 0).getPostTime());

        service.events = new ArrayList<>(reminders.subList(0, count - 1));
        service.updateNotifications(context);
        assertNotNull(awaitPost(waiting, 0));
        assertNotNull(awaitPost(group, summary.getPostTime()));
        for (StatusBarNotification n : manager.getActiveNotifications()) {
            assertNotEquals(newest, n.getTag());
        }
        assertEquals(0, swipeCallbacks.get());
    }

    private StatusBarNotification awaitPost(String tag, long after) {
        return awaitPost(tag, after, 4000);
    }

    private StatusBarNotification awaitPost(String tag, long after, long timeoutMs) {
        long deadline = SystemClock.elapsedRealtime() + timeoutMs;
        do {
            for (StatusBarNotification entry : manager.getActiveNotifications()) {
                if (tag.equals(entry.getTag()) && entry.getPostTime() > after) return entry;
            }
            SystemClock.sleep(40);
        } while (SystemClock.elapsedRealtime() < deadline);
        throw new AssertionError("Missing notification " + tag + " after " + after);
    }

    private static class Reminder extends ExtendedCalendarEvent {
        Reminder(long id, int calendarId, Date start) {
            super(id, 0, "Test reminder " + id, "", "", start, start, false, calendarId,
                    null, Collections.emptyList(), start);
        }
    }
}
