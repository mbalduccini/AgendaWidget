package gr.ictpro.jsalatas.agendawidget.ui;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.KeyguardManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.service.notification.StatusBarNotification;
import android.appwidget.AppWidgetManager;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.ContentUris;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.database.ContentObserver;
import android.hardware.display.DisplayManager;
import android.net.Uri;
import android.os.AsyncTask;
import android.os.Binder;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.os.Process;
import android.os.SystemClock;
import android.provider.CalendarContract;
import android.support.annotation.Nullable;
import android.support.v7.app.AlertDialog;
import android.support.v4.app.NotificationCompat;
import android.support.v4.app.NotificationManagerCompat;
import android.support.v4.content.LocalBroadcastManager;
import android.text.SpannableString;
import android.util.Patterns;
import android.util.Log;
import android.view.ContextThemeWrapper;
import android.view.Display;
import android.view.View;
import android.view.WindowManager;
import android.widget.NumberPicker;
import android.widget.Toast;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Date;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.Timer;
import java.util.TimerTask;

import gr.ictpro.jsalatas.agendawidget.BuildConfig;
import gr.ictpro.jsalatas.agendawidget.R;
import gr.ictpro.jsalatas.agendawidget.application.AgendaWidgetApplication;
import gr.ictpro.jsalatas.agendawidget.model.EventItem;
import gr.ictpro.jsalatas.agendawidget.model.Events;
import gr.ictpro.jsalatas.agendawidget.model.calendar.ExtendedCalendarEvent;
import gr.ictpro.jsalatas.agendawidget.model.calendar.ExtendedCalendars;
import gr.ictpro.jsalatas.agendawidget.model.settings.Settings;
import gr.ictpro.jsalatas.agendawidget.model.settings.TaskProviderListAdapter;
import gr.ictpro.jsalatas.agendawidget.model.task.TaskContract;
import gr.ictpro.jsalatas.agendawidget.model.task.TaskProvider;

import static android.app.Notification.EXTRA_NOTIFICATION_ID;
import static gr.ictpro.jsalatas.agendawidget.ui.MainActivity.formatDate;
import static gr.ictpro.jsalatas.agendawidget.ui.MainActivity.formatTitle;
import static gr.ictpro.jsalatas.agendawidget.utils.ISO8601Utilities.secondsToDate;

/*
    https://stackoverflow.com/questions/9440993/how-to-get-calendar-change-events-is-calendar-observer-working
    https://stackoverflow.com/questions/22245604/detect-changes-on-a-native-android-calendar
    https://www.grokkingandroid.com/use-contentobserver-to-listen-to-changes/
    https://stackoverflow.com/questions/4618591/android-cursor-registercontentobserver
    https://stackoverflow.com/questions/34724101/cursor-registercontentobserver-vs-contentresolver-registercontentobserver

    IMPORTANT: to set up notifications: https://stackoverflow.com/questions/21168766/listen-for-new-calendar-events

MORE CODE RELATED TO REGISTRATION OF OBSERVERS
        refreshCalendarList();

        String[] calendarsList = Settings.getStringPref(AgendaWidgetApplication.getContext(), "calendars", appWidgetId).split("@@@");
        if (calendarsList.length == 1 && calendarsList[0].isEmpty()) {
            Log.v("MYCALENDAR","No calendars -- not registering any observers");
            return;
        }
        for (String calendar : calendarsList) {
            CalendarObserver observer = new CalendarObserver(calendar,new Handler());
            AsyncTask.execute(new Runnable() {
                @Override
                public void run() {
                    Uri MYAPP_CONTENT_URI = CalendarContract.Calendars.CONTENT_URI.buildUpon().appendQueryParameter(CalendarContract.Calendars._ID, calendar).build();
                    Log.v("MYCALENDAR","Registering for "+MYAPP_CONTENT_URI);
                    getContentResolver().registerContentObserver(MYAPP_CONTENT_URI, false, observer);
                }
            });
        }

        AsyncTask.execute(new Runnable() {
            @Override
            public void run() {
                getContentResolver().registerContentObserver(CalendarContract.Calendars.CONTENT_URI, false, observer); //true
            }
        });


        String[] projection = new String[] { "_id" };
        Uri calendars = Uri.parse("content://calendar/calendars");

        Cursor managedCursor = managedQuery(calendars, projection, null, null, null);
        managedCursor.registerContentObserver(new CalendarObserver(new Handler()));


        getContentResolver().
                registerContentObserver(
                        calendars,
                        true,
                        new CalendarObserver(new Handler()));

    FROM Simple Calendar

    fun Context.syncCalDAVCalendars(callback: () -> Unit) {
        calDAVRefreshCallback = callback
        ensureBackgroundThread {
            val uri = CalendarContract.Calendars.CONTENT_URI
            contentResolver.unregisterContentObserver(calDAVSyncObserver)
            contentResolver.registerContentObserver(uri, false, calDAVSyncObserver)
            refreshCalDAVCalendars(config.caldavSyncedCalendarIds, true)
        }
    }

    // caldav refresh content observer triggers multiple times in a row at updating, so call the callback only a few seconds after the (hopefully) last one
    private val calDAVSyncObserver = object : ContentObserver(Handler()) {
        override fun onChange(selfChange: Boolean) {
            super.onChange(selfChange)
            if (!selfChange) {
                calDAVRefreshHandler.removeCallbacksAndMessages(null)
                calDAVRefreshHandler.postDelayed({
                    ensureBackgroundThread {
                        unregisterObserver()
                        calDAVRefreshCallback?.invoke()
                        calDAVRefreshCallback = null
                    }
                }, CALDAV_REFRESH_DELAY)
            }
        }
    }
*/
public class AgendaUpdateService extends Service {
    final static boolean PERSISTENT_NOTIFICATION = true;
    final static boolean PERSISTENT_NOTIFICATION_IS_SUMMARY = false;
    final static int FIRST_EVENT_NOTIFICATION_ID = 1;
    final static int EVENT_NOTIFICATION_ID = 0;
    final static int SUMMARY_NOTIFICATION_ID = 0;
    final static int LEGACY_SUMMARY_NOTIFICATION_ID = -1;
    final static int MAX_STALE_NOTIFICATION_ID_TO_CLEAN = 32;
    final static long MIN_NOTIFICATION_POST_INTERVAL_MS = 300;
    final static long REMINDER_NOTIFICATION_REFRESH_INTERVAL_MS = 24 * 60 * 60 * 1000L;
    final static long NOTIFICATION_DIAGNOSTIC_MAX_BYTES = 1024 * 1024;
    final static int RECENT_NOTIFICATION_OPERATIONS_MAX = 80;
    final static long SWIPE_DISMISS_BATCH_WINDOW_MS = 750;

    public final static boolean NEW_INTENTS = true;// this CANNOT be false. To switch to false, find a way to re-enable the block under condition "!NEW_INTENTS" that is currently commented out

    // Notification intent actions
    //public final static String ACTION_OPEN_APP = "open_app";
    public final static String ACTION_VIEW = "view";
    public final static String ACTION_SNOOZE = "snooze";
    public final static String ACTION_DISMISS = "dismiss";
    public final static String ACTION_SWIPE_DISMISS = "swipe_dismiss";
    public final static String ACTION_UPDATE = "gr.ictpro.jsalatas.agendawidget.action.UPDATE";

    final static String NOTIFICATION_CHANNEL_ID = "AgendaWidget Notification Channel";
    final static String SERV_NOTIFICATION_CHANNEL_ID = NOTIFICATION_CHANNEL_ID; //"Fg Service Notification Channel";
    final static String EXTRA_EVENT_ID = "eventId";
    final static String EXTRA_NOTIFICATION_TAG = "notificationTag";
    final static String EXTRA_NOTIFICATION_KEY = "notificationKey";
    final static String EXTRA_NOTIFICATION_GROUP_KEY = "notificationGroupKey";
    final static String EXTRA_NOTIFICATION_TITLE = "notificationTitle";
    final static String EXTRA_NOTIFICATION_TEXT = "notificationText";
    final static String EXTRA_NOTIFICATION_WHEN = "notificationWhen";
    final static String EXTRA_NOTIFICATION_CREATED_AT = "notificationCreatedAt";
    final static String EVENT_NOTIFICATION_TAG_PREFIX = "event:";
    // ID for grouping notifications
    final static String MY_NOTIFICATION_GROUP_ID = BuildConfig.APPLICATION_ID + ".GROUP_REMINDER_NOTIFICATIONS";
    final static String LEGACY_NOTIFICATION_GROUP_ID = "Notification Group";
    final static int SERV_NOTIFICATION_ID = -2;
    NotificationChannel notificationChannel = null;

    private IntentFilter intentFilter;
    private IntentFilter intentFilter2 = null;

    //// Look in AgendaWidget for a possibly better CalendarObserver
    //CalendarObserver observer = new CalendarObserver("", new Handler());
    private final static long CALENDAR_REFRESH_DELAY = 60; // how many seconds to wait before refreshing the list when a calendar change event is received
    private final static long CALENDAR_MAX_REFRESH_WAIT = 120; // how many seconds we accept to wait when change notifications keep coming in

    private final AgendaWidget.CalendarObserver calendarObserver = new AgendaWidget.CalendarObserver(new Handler());
    private AgendaUpdateService.CalendarObserver observer;

    private AgendaWidget.TaskObserver[] taskObservers;

    //BroadcastReceiver br = null;
    List<String> currentNotifications = new ArrayList<>();
    List<String> newNotifications = new ArrayList<>();
    Map<String, NotificationDetails> currentNotificationDetails = new HashMap<>();
    Map<String, String> currentSummarySignatures = new HashMap<>();
    List<EventItem> events = new ArrayList<>();
    boolean legacyUntaggedNotificationsCleaned = false;
    long lastNotificationPostMs = 0;
    private final Object swipeDismissDialogSyncObject = new Object();
    private final List<ExtendedCalendarEvent> pendingSwipeDismissConfirmations = new ArrayList<>();
    private final Handler swipeDismissBatchHandler = new Handler(Looper.getMainLooper());
    private boolean swipeDismissDialogShowing = false;
    private boolean swipeDismissBatchScheduled = false;
    private long nextSwipeDismissBatchId = 1;

    public final static int appWidgetId = 1;
    public final static String EVENTS_UPDATED_BROADCAST = AgendaUpdateService.class.getName() + "EventsUpdated";
    public final static String BROADCAST_EXTRA = "extraStringData";

    boolean updateInProgress = false;

    private Object mainSyncObject = new Object();
    private final Object notificationDiagnosticLogSyncObject = new Object();
    private final Object recentNotificationOperationsSyncObject = new Object();
    private final Deque<String> recentNotificationOperations = new ArrayDeque<>();

    boolean serviceRunning = false;
    private Timer notificationTimer;
    private Timer taskObserverRefreshTimer;
    private static class NotificationDetails {
        final String title;
        final String description;
        final String location;
        final long startTime;
        final long triggerTime;
        final String groupKey;

        NotificationDetails(String title, String description, String location, long startTime, long triggerTime, String groupKey) {
            this.title = title;
            this.description = description;
            this.location = location == null ? "" : location.trim();
            this.startTime = startTime;
            this.triggerTime = triggerTime;
            this.groupKey = groupKey;
        }

        boolean matches(NotificationDetails other) {
            if (other == null) return false;
            return startTime == other.startTime
                    && triggerTime == other.triggerTime
                    && groupKey.equals(other.groupKey)
                    && title.equals(other.title)
                    && location.equals(other.location)
                    && description.equals(other.description);
        }
    }

    private static class PendingReminderNotification {
        final long eventId;
        final String notificationKey;
        final NotificationDetails details;
        final boolean needsUpdate;
        final boolean cancelBeforeNotify;
        final String updateReason;

        PendingReminderNotification(long eventId, String notificationKey, NotificationDetails details,
                                    boolean needsUpdate, boolean cancelBeforeNotify, String updateReason) {
            this.eventId = eventId;
            this.notificationKey = notificationKey;
            this.details = details;
            this.needsUpdate = needsUpdate;
            this.cancelBeforeNotify = cancelBeforeNotify;
            this.updateReason = updateReason;
        }
    }

    public class CalendarObserver extends ContentObserver {
        String calendar;
        AgendaUpdateService.CalendarObserver myself;
        Timer scheduledTimer;
        long curTimeSecAtWaitStart;

        public CalendarObserver(String calendar, Handler handler) {
            super(handler);
            this.calendar = calendar;
            this.myself = this;
            this.scheduledTimer = null;
            curTimeSecAtWaitStart = -1;
        }

        public boolean deliverSelfNotifications() {
            return true;
        }

        @Override
        public void onChange(boolean selfChange) {
            onChange(selfChange, null);
        }

        public void clearTimer() {
            Log.v("MYCALENDAR", "clearing any pending CalendarObserver timers");
            if (scheduledTimer != null) {
                scheduledTimer.cancel();
                scheduledTimer = null;
            }
        }

        void executeRefresh() {
            Log.v("MYCALENDAR", "Inside timer's async task");
            //getContentResolver().unregisterContentObserver(myself);
            Context context = AgendaWidgetApplication.getContext();
            refreshList(context);
            // TODO: send an intent to the main app's UI and tell it to refresh the UI
            //refreshListInUI();
            //getContentResolver().registerContentObserver(CalendarContract.Calendars.CONTENT_URI, false/*true*/, myself);
            Log.v("MYCALENDAR", "Done with timer's async task");
        }

        // Implement the onChange(boolean, Uri) method to take advantage of the new Uri argument.
        @Override
        public synchronized void onChange(boolean selfChange, Uri uri) {
            super.onChange(selfChange);
            if (!selfChange) {
                Log.v("MYCALENDAR", "Calendar changes; selfChange=" + selfChange + "; uri=" + uri + "; calendar=" + calendar);
                if (scheduledTimer == null) {
                    curTimeSecAtWaitStart = System.currentTimeMillis() / 1000L;
                    Log.v("MYCALENDAR", "First notification of a change at " + secondsToDate(curTimeSecAtWaitStart) + "; will wait for " + CALENDAR_MAX_REFRESH_WAIT + " sec max");
                } else {
                    clearTimer();
                    if (((System.currentTimeMillis() / 1000L) - curTimeSecAtWaitStart) >= CALENDAR_MAX_REFRESH_WAIT) {
                        Log.v("MYCALENDAR", "We waited more than " + CALENDAR_MAX_REFRESH_WAIT + " sec for changes to stop. Canceling timer and forcing a refresh");
                        executeRefresh();
                        return;
                    }
                }
                scheduledTimer = new Timer();
                Log.v("MYCALENDAR", "Scheduling timer for " + CALENDAR_REFRESH_DELAY + " sec");
                scheduledTimer.schedule(new TimerTask() {
                    @Override
                    public void run() {
                        Log.v("MYCALENDAR", "Timer run method is starting. About to execute async task");
                        AsyncTask.execute(new Runnable() {
                            @Override
                            public void run() {
                                clearTimer();
                                executeRefresh();
                            }
                        });
                    }
                }, CALENDAR_REFRESH_DELAY * 1000L);
            }
        }
    }

    private void sendBroadcastMessage(String msg) {
        sendBroadcastMessage(msg,"");
    }

    private void sendBroadcastMessage(String msg,String extra) {
        Log.v("MYCALENDAR", "sending broadcast "+msg+"; extra="+extra);
        Intent intent = new Intent(msg);
        intent.putExtra(BROADCAST_EXTRA, extra);
        LocalBroadcastManager.getInstance(this).sendBroadcast(intent);
    }

    public void handleDismiss(Context context, ExtendedCalendarEvent event) {
        Log.v("MYCALENDAR", "in handleDismiss(); " + describeEvent(event));
        ExtendedCalendars.dismissCalDAVEventReminders(event);
        // TODO just call updateNotifications() after the refresh instead of using removeNotification()
        removeNotification(context, event.getId());
        refreshOneEvent(appWidgetId, event.getId());
        sendBroadcastMessage(EVENTS_UPDATED_BROADCAST);
    }

    public ExtendedCalendarEvent findCalendarEvent(long eventId) {
        for (EventItem item : events) {
            if (item instanceof ExtendedCalendarEvent) {
                ExtendedCalendarEvent event = (ExtendedCalendarEvent) item;
                if (event.getId() == eventId) return event;
            }
        }
        return null;
    }

    public void snoozeEvent(Context context, ExtendedCalendarEvent event, long snoozeMinutes) {
        ExtendedCalendars.snoozeCalDAVEventReminders(event, snoozeMinutes);
        // TODO just call updateNotifications() after the refresh instead of using removeNotification()
        removeNotification(context, event.getId());
        refreshOneEvent(appWidgetId, event.getId());
        sendBroadcastMessage(EVENTS_UPDATED_BROADCAST);
    }

    public void handleSnooze(Context context, ExtendedCalendarEvent event) {

        // The code below is a combination of:
        //   https://stackoverflow.com/questions/3599563/alert-dialog-from-android-service
        //   https://stackoverflow.com/questions/7918571/how-to-display-a-dialog-from-a-service
        //   https://stackoverflow.com/questions/7847623/how-to-pick-a-second-using-timepicker-android
        // Note: user must give "draw over other apps / appear on top" permission
        // in Settings > Apps > Special access
        // or else the app will CRASH
/*                        AlertDialog alertDialog = new AlertDialog.Builder(context)
                            .setTitle("Title")
                            .setMessage("Are you sure?")
                            .create();
*/
        Log.v("MYCALENDAR", "in handleSnooze() event; id=" + event.getId());

        // Close the notification tray
        // I think I need to use the following to close the notification bar on the phone
        // https://stackoverflow.com/questions/5029354/how-can-i-programmatically-open-close-notifications-in-android#:~:text=You%20can%20programmatically%20close%20the,and%20the%20recent%20tasks%20dialog.
        // https://gist.github.com/XinyueZ/7bad2c02be425b350b7f
        // https://developer.android.com/about/versions/12/behavior-changes-all?msclkid=3ad37f25cf7411ecb536010741f51e42#user_experience
        Intent closeIntent = new Intent(Intent.ACTION_CLOSE_SYSTEM_DIALOGS);
        context.sendBroadcast(closeIntent);

        // Display the snooze picker
        Context dialogContext = new ContextThemeWrapper(context, R.style.AlertDialogTheme);
        View view = View.inflate(dialogContext, R.layout.time_dialog, null);
        final NumberPicker numberPickerAmount = view.findViewById(R.id.numpicker_amount);
        numberPickerAmount.setMinValue(1);
        numberPickerAmount.setMaxValue(99);
        numberPickerAmount.setValue(1);//sharedPreferences.getInt("Seconds", 0));
        // https://stackoverflow.com/questions/8227073/using-numberpicker-widget-with-strings
        final NumberPicker numberPickerUnit = view.findViewById(R.id.numpicker_unit);
        numberPickerUnit.setMinValue(0);
        numberPickerUnit.setMaxValue(3);
        final String[] units = new String[]{"minutes", "hours", "days", "weeks"};
        final int[] minsPerUnit = new int[]{1, 60, 60 * 24, 60 * 24 * 7};
        numberPickerUnit.setDisplayedValues(new String[]{"minutes", "hours", "days", "weeks"});

        AlertDialog.Builder builder = new AlertDialog.Builder(dialogContext);
        builder.setView(view);
        builder.setNegativeButton("Cancel", null);
        builder.setPositiveButton("OK", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                Log.v("MYCALENDAR", "snooze picked: " + numberPickerAmount.getValue() + " in " + numberPickerUnit.getValue() + "; mins=" + ((long) numberPickerAmount.getValue()) * ((long) minsPerUnit[numberPickerUnit.getValue()]));
//                        timeTV.setText(String.format("%1$d:%2$02d:%3$02d", numberPickerHour.getValue(), numberPickerMinutes.getValue(), numberPickerSeconds.getValue()));
//                    SharedPreferences.Editor editor = sharedPreferences.edit();
//                    editor.putInt("Hours", numberPickerHour.getValue());
//                    editor.putInt("Minutes", numberPickerMinutes.getValue());
//                    editor.putInt("Seconds", numberPickerSeconds.getValue());
//                    editor.apply();

                long snoozeMinutes = ((long) numberPickerAmount.getValue()) * ((long) minsPerUnit[numberPickerUnit.getValue()]);
                snoozeEvent(context, event, snoozeMinutes);
            }
        });
        final AlertDialog alertDialog = builder.create();
        if (context instanceof MainActivity.SnoozeReminderActivity) {
            alertDialog.setOnDismissListener(new DialogInterface.OnDismissListener() {
                @Override
                public void onDismiss(DialogInterface dialog) {
                    ((Activity) context).finish();
                }
            });
        }
        if (!(context instanceof Activity)) {
            alertDialog.getWindow().setType(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY);//.TYPE_SYSTEM_ALERT);
        }
        alertDialog.show();
    }

    public void handleSwipeDismiss(Context context, ExtendedCalendarEvent event) {
        appendNotificationDiagnostic(context, "handleSwipeDismiss(): deleteIntent received for " + describeEvent(event));
        appendNotificationSnapshot(context, "handleSwipeDismiss()");
        if (!Settings.getBoolPref(AgendaWidgetApplication.getContext(), "confirmSwipeDismiss", appWidgetId)) {
            appendNotificationDiagnostic(context, "handleSwipeDismiss(): confirmSwipeDismiss is disabled; dismissing immediately " + describeEvent(event));
            handleDismiss(context, event);
            return;
        }

        synchronized (swipeDismissDialogSyncObject) {
            pendingSwipeDismissConfirmations.add(event);
            appendNotificationDiagnostic(context, "handleSwipeDismiss(): queued swipe-dismiss confirmation; pendingBatchSize="
                    + pendingSwipeDismissConfirmations.size()
                    + "; dialogShowing=" + swipeDismissDialogShowing
                    + "; batchScheduled=" + swipeDismissBatchScheduled
                    + "; " + describeEvent(event));
            if (swipeDismissDialogShowing || swipeDismissBatchScheduled) {
                return;
            }
            swipeDismissBatchScheduled = true;
        }
        swipeDismissBatchHandler.postDelayed(new Runnable() {
            @Override
            public void run() {
                showSwipeDismissBatchDialog(AgendaUpdateService.this);
            }
        }, SWIPE_DISMISS_BATCH_WINDOW_MS);
    }

    private void showSwipeDismissBatchDialog(Context context) {
        final List<ExtendedCalendarEvent> batch;
        final long batchId;
        synchronized (swipeDismissDialogSyncObject) {
            swipeDismissBatchScheduled = false;
            if (swipeDismissDialogShowing) {
                return;
            }
            if (pendingSwipeDismissConfirmations.isEmpty()) {
                return;
            }
            batch = new ArrayList<>(pendingSwipeDismissConfirmations);
            pendingSwipeDismissConfirmations.clear();
            swipeDismissDialogShowing = true;
            batchId = nextSwipeDismissBatchId++;
            appendNotificationDiagnostic(context, "showSwipeDismissBatchDialog(): showing confirmation; batchId="
                    + batchId + "; batchSize=" + batch.size()
                    + "; events=" + describeEvents(batch));
        }

        Intent closeIntent = new Intent(Intent.ACTION_CLOSE_SYSTEM_DIALOGS);
        context.sendBroadcast(closeIntent);

        Context dialogContext = new ContextThemeWrapper(context, R.style.AlertDialogTheme);
        AlertDialog.Builder builder = new AlertDialog.Builder(dialogContext);
        if (batch.size() == 1) {
            final ExtendedCalendarEvent event = batch.get(0);
            builder.setTitle(context.getString(R.string.confirm_dismiss_title));
            builder.setMessage(context.getString(R.string.confirm_dismiss_message) + "\n\n" + event.getTitle());
        } else {
            builder.setTitle(context.getString(R.string.confirm_dismiss_multiple_title, batch.size()));
            builder.setMessage(swipeDismissBatchMessage(context, batch));
        }
        builder.setNegativeButton(context.getString(R.string.cancel), new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                appendNotificationDiagnostic(AgendaUpdateService.this, "showSwipeDismissBatchDialog(): user canceled swipe-dismiss confirmation; batchId="
                        + batchId + "; batchSize=" + batch.size()
                        + "; events=" + describeEvents(batch));
                refreshList(AgendaUpdateService.this);
            }
        });
        int positiveButtonText = batch.size() == 1 ? R.string.dismiss : R.string.dismiss_all;
        builder.setPositiveButton(context.getString(positiveButtonText), new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                appendNotificationDiagnostic(AgendaUpdateService.this, "showSwipeDismissBatchDialog(): user confirmed swipe-dismiss; batchId="
                        + batchId + "; batchSize=" + batch.size()
                        + "; events=" + describeEvents(batch));
                for (ExtendedCalendarEvent event : batch) {
                    handleDismiss(AgendaUpdateService.this, event);
                }
            }
        });
        final AlertDialog alertDialog = builder.create();
        alertDialog.setOnCancelListener(new DialogInterface.OnCancelListener() {
            @Override
            public void onCancel(DialogInterface dialog) {
                appendNotificationDiagnostic(AgendaUpdateService.this, "showSwipeDismissBatchDialog(): confirmation dialog canceled; batchId="
                        + batchId + "; batchSize=" + batch.size()
                        + "; events=" + describeEvents(batch));
                refreshList(AgendaUpdateService.this);
            }
        });
        alertDialog.setOnDismissListener(new DialogInterface.OnDismissListener() {
            @Override
            public void onDismiss(DialogInterface dialog) {
                boolean shouldScheduleNextBatch = false;
                synchronized (swipeDismissDialogSyncObject) {
                    swipeDismissDialogShowing = false;
                    appendNotificationDiagnostic(AgendaUpdateService.this, "showSwipeDismissBatchDialog(): dialog dismissed; batchId="
                            + batchId + "; pendingBatchSize=" + pendingSwipeDismissConfirmations.size());
                    if (!pendingSwipeDismissConfirmations.isEmpty() && !swipeDismissBatchScheduled) {
                        swipeDismissBatchScheduled = true;
                        shouldScheduleNextBatch = true;
                    }
                }
                if (shouldScheduleNextBatch) {
                    swipeDismissBatchHandler.postDelayed(new Runnable() {
                        @Override
                        public void run() {
                            showSwipeDismissBatchDialog(AgendaUpdateService.this);
                        }
                    }, SWIPE_DISMISS_BATCH_WINDOW_MS);
                }
            }
        });
        if (!(dialogContext instanceof Activity)) {
            alertDialog.getWindow().setType(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY);
        }
        alertDialog.show();
    }

    // TODO remove this and fold into the other receiver -- or decide once and for all to keep them separate
    private final BroadcastReceiver agendaChangedReceiver = new
            BroadcastReceiver() {
                @Override
                public void onReceive(Context context, Intent intent) {
                    Log.v("MYCALENDAR", "agendaChangedReceiver() --GENERAL STUFF-- onReceive(); intent=" + intent);
                    if (intent.getAction().equals(Intent.ACTION_MY_PACKAGE_REPLACED)) {
                        // TODO: figure out if I need to restore these lines
                        //AgendaWidget.updateTaskObservers();
                    } else if (intent.getAction().equals(Intent.ACTION_PACKAGE_REMOVED) && !intent.getBooleanExtra(Intent.EXTRA_REPLACING, false)) {
                        String packageName = intent.getData().toString().replace("package:", "");
                        // TODO: figure out if I need to restore these lines
                        //updateTaskProviders(context, packageName);
                        //MainActicity.updateTaskObservers();
                    } else if (intent.getAction().equals(Intent.ACTION_PACKAGE_ADDED)) {
                        // TODO: figure out if I need to restore these lines
                        //AgendaWidget.updateTaskObservers();
                    }

                    // TODO sendupdate() is probably useless
                    Log.v("MYCALENDAR", "sendupdate() is probably useless");
                    sendUpdate(context, intent);
                }
            };

    public static class StartMyServiceAtBootReceiver extends BroadcastReceiver {

        @Override
        public void onReceive(Context context, Intent intent) {
            if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
//                    Intent serviceIntent = new Intent(context, MyService.class);
//                    context.startService(serviceIntent);
                // TODO restore start-at-boot functionality
                Log.v("MYCALENDAR", "received BOOT_COMPLETED event");
                Log.v("MYCALENDAR", "===BAD!!! MUST FIGURE OUT HOW TO CALL updateTaskObservers()!!!!!!!!!!!!!!!!");
                //updateTaskObservers();
            }
        }
    }

    // TODO make this private again. To do that, I need to expose handleSnooze() so that MainActivity can get to it
    public final BroadcastReceiver br2 = new
            BroadcastReceiver() {
                ExtendedCalendarEvent eventFromIntent(Context context, Intent intent) {
                    int id = intent.getIntExtra(EXTRA_NOTIFICATION_ID, -1);
                    appendNotificationDiagnostic(context, "br2: received action=" + intent.getAction()
                            + "; notificationRequestId=" + id
                            + "; rawIntent=" + intent
                            + "; extras=" + describeIntentExtras(intent));
                    if (id == -1) return (null);
                    Log.v("MYCALENDAR", "br2: got dismiss for id=" + id);
                    long eventId = intent.getLongExtra(EXTRA_EVENT_ID, -1);
                    if (eventId == -1) return (null);
                    Log.v("MYCALENDAR", "br2: got dismiss for eventid=" + eventId);

                    ExtendedCalendarEvent event = null;
                    for (EventItem item : events) {
                        if (item instanceof ExtendedCalendarEvent) {
                            event = (ExtendedCalendarEvent) item;
                            if (event.getId() == eventId) break;
                        }
                    }
                    if (event == null) {
                        // TODO: this should never happen
                        appendNotificationDiagnostic(context, "br2: operation clicked for event with id=" + eventId + ", but no such id was found in events. Ignoring");
                    } else {
                        appendNotificationDiagnostic(context, "br2: resolved action=" + intent.getAction() + " to " + describeEvent(event));
                    }
                    return (event);
                }

                @Override
                public void onReceive(Context context, Intent intent) {
                    if (intent.getAction().equals(ACTION_DISMISS)) {
                        Log.v("MYCALENDAR", "received dismiss event");
                        ExtendedCalendarEvent event = eventFromIntent(context, intent);
                        if (event != null) {
                            handleDismiss(context, event);
                        }
                    } else if (intent.getAction().equals(ACTION_SWIPE_DISMISS)) {
                        appendNotificationDiagnostic(context, "received swipe dismiss event; intent=" + intent);
                        appendNotificationDiagnostic(context, "br2 ACTION_SWIPE_DISMISS intent details: " + describeIntentExtras(intent));
                        appendRuntimeState(context, "br2 ACTION_SWIPE_DISMISS");
                        appendRecentNotificationOperations(context, "br2 ACTION_SWIPE_DISMISS");
                        appendNotificationSnapshot(context, "br2 ACTION_SWIPE_DISMISS before event lookup");
                        ExtendedCalendarEvent event = eventFromIntent(context, intent);
                        if (event != null) {
                            handleSwipeDismiss(context, event);
                        }
                    } else if (intent.getAction().equals(ACTION_SNOOZE)) {
                        {
                            Log.v("MYCALENDAR", "received snooze event");
                            StringBuilder sb = new StringBuilder();
                            sb.append("Action: " + intent.getAction() + "\n");
                            sb.append("URI: " + intent.toUri(Intent.URI_INTENT_SCHEME).toString() + "\n");
                            sb.append("Extras:" + intent.getExtras());
                            String log = sb.toString();
                            Log.d("MYCALENDAR", log);
                            Toast.makeText(context, log, Toast.LENGTH_LONG).show();
                        }

                        ExtendedCalendarEvent event = eventFromIntent(context, intent);
                        if (event != null) {
                            handleSnooze(context, event);
                        }
                    } else if (intent.getAction().equals(ACTION_VIEW)) {
                        Log.v("MYCALENDAR", "received view event: " + intent);
                        Bundle bundle = intent.getExtras();
                        if (bundle != null) {
                            for (String key : bundle.keySet()) {
                                Log.e("MYCALENDAR", key + " : " + (bundle.get(key) != null ? bundle.get(key) : "NULL"));
                            }
                        }
                        //int id=intent.getIntExtra(EXTRA_NOTIFICATION_ID,-1);
                        //if (id==-1) return;
                        long eventId = intent.getLongExtra(EXTRA_EVENT_ID, -1);
                        if (eventId == -1) return;
                        Uri uri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, eventId);
                        Intent viewIntent = new Intent(Intent.ACTION_VIEW)
                                .setData(uri);
                        // https://stackoverflow.com/questions/3689581/calling-startactivity-from-outside-of-an-activity
                        viewIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        startActivity(viewIntent);
                    } else {
                        Log.v("MYCALENDAR", "br2: Received a broadcast!");
                        StringBuilder sb = new StringBuilder();
                        sb.append("br2: Action: " + intent.getAction() + "\n");
                        sb.append("URI: " + intent.toUri(Intent.URI_INTENT_SCHEME).toString() + "\n");
                        sb.append("Extras:" + intent.getExtras());
                        String log = sb.toString();
                        Log.d("MYCALENDAR", log);
                        Toast.makeText(context, log, Toast.LENGTH_LONG).show();
                    }
                }
            };

    private void setupService(Intent intent, int flags, int startId) {
        Context context = this; //AgendaWidgetApplication.getContext();
        // TODO: check if using this thread really helps with Application-Not-Responding (ANR) errors
        Thread mainThread = new Thread() {
            public void run() {
                observer = new AgendaUpdateService.CalendarObserver("", new Handler(getMainLooper()));
                intentFilter = new IntentFilter();
                intentFilter.addAction(Intent.ACTION_TIME_TICK);
                intentFilter.addAction(Intent.ACTION_TIMEZONE_CHANGED);
                intentFilter.addAction(Intent.ACTION_TIME_CHANGED);
                intentFilter.addAction(Intent.ACTION_SCREEN_ON);
                intentFilter.addAction(Intent.ACTION_DATE_CHANGED);
                intentFilter.addAction(Intent.ACTION_MY_PACKAGE_REPLACED);
                intentFilter.addAction(Intent.ACTION_PACKAGE_REMOVED);
                intentFilter.addAction(Intent.ACTION_PACKAGE_ADDED);
                intentFilter.addDataScheme("package");
                intentFilter.addAction(ACTION_UPDATE);

                if (NEW_INTENTS) {
                    intentFilter2 = new IntentFilter();
                    intentFilter2.addAction(ACTION_VIEW);
                    intentFilter2.addAction(ACTION_SNOOZE);
                    intentFilter2.addAction(ACTION_DISMISS);
                    intentFilter2.addAction(ACTION_SWIPE_DISMISS);
                }

                Log.v("MYCALENDAR", "inside setupService()");
                updateTaskObservers();

                try {
                    getContentResolver().registerContentObserver(CalendarContract.Events.CONTENT_URI, true, calendarObserver);
                } catch (SecurityException e) {
                    // java.lang.SecurityException: Permission Denial: opening provider com.android.providers.calendar.CalendarProvider2
                    Toast toast = Toast.makeText(context, context.getString(R.string.select_calendars), Toast.LENGTH_LONG);
                    toast.show();
                }
                for (AgendaWidget.TaskObserver taskObserver : taskObservers) {
                    getContentResolver().registerContentObserver(Uri.parse("content://" + taskObserver.uri), true, taskObserver);
                }

                registerReceiver(agendaChangedReceiver, intentFilter);
                if (intent != null && intent.getAction() != null) {
                    if (intent.getAction().equals(ACTION_UPDATE)) {
                        agendaChangedReceiver.onReceive(context, intent);
                    }
                }

                try {
                    getContentResolver().registerContentObserver(CalendarContract.Calendars.CONTENT_URI, false/*true*/, observer);
                } catch (SecurityException e) {
                    Log.e("MYCALENDAR", "Calendar permission is missing; not registering calendar observer", e);
                    Toast toast = Toast.makeText(context, context.getString(R.string.select_calendars), Toast.LENGTH_LONG);
                    toast.show();
                }

        /*
        TEMPORARY ATTEMPT WITH PERMANENT BROADCASTRECEIVER
         */
                if (NEW_INTENTS) {
                    Log.v("MYCALENDAR", "Registering receiver br2!!!");
                    registerReceiver(br2, intentFilter2);
                }
                /*===*/

                refreshList(context);
                // refresh the notifications at every minute
                // TODO: to avoid waking up the service unnecessarily, it would be better to schedule the next notification update based on the event that will be triggered first
                notificationTimer = new Timer();
                notificationTimer.scheduleAtFixedRate(new TimerTask() {
                    @Override
                    public void run() {
                        Log.v("MYCALENDAR", "in updateNotifications/Broadcast loop");
                        updateNotifications(context);
                    }
                }, (60L * 1000L), (60L * 1000L)); // every 1 min
            }
        };
        mainThread.start();
    }

    // TODO remove
    /*
    private void setupServiceFULL(Intent intent, int flags, int startId) {
        Context context = this; //AgendaWidgetApplication.getContext();
        Thread mainThread = new Thread() {
            public void run() {
        observer = new AgendaUpdateService.CalendarObserver("", new Handler());
        intentFilter = new IntentFilter();
        intentFilter.addAction(Intent.ACTION_TIME_TICK);
        intentFilter.addAction(Intent.ACTION_TIMEZONE_CHANGED);
        intentFilter.addAction(Intent.ACTION_TIME_CHANGED);
        intentFilter.addAction(Intent.ACTION_SCREEN_ON);
        intentFilter.addAction(Intent.ACTION_DATE_CHANGED);
        intentFilter.addAction(Intent.ACTION_MY_PACKAGE_REPLACED);
        intentFilter.addAction(Intent.ACTION_PACKAGE_REMOVED);
        intentFilter.addAction(Intent.ACTION_PACKAGE_ADDED);
        intentFilter.addDataScheme("package");
        intentFilter.addAction(ACTION_UPDATE);

        if (NEW_INTENTS) {
            intentFilter2 = new IntentFilter();
            intentFilter2.addAction(ACTION_VIEW);
            intentFilter2.addAction(ACTION_SNOOZE);
            intentFilter2.addAction(ACTION_DISMISS);
        }

        Log.v("MYCALENDAR", "inside setupService()");
        updateTaskObservers();

        try {
            getContentResolver().registerContentObserver(CalendarContract.Events.CONTENT_URI, true, calendarObserver);
        } catch (SecurityException e) {
            // java.lang.SecurityException: Permission Denial: opening provider com.android.providers.calendar.CalendarProvider2
            Toast toast = Toast.makeText(context, context.getString(R.string.select_calendars), Toast.LENGTH_LONG);
            toast.show();
        }
        for (AgendaWidget.TaskObserver taskObserver : taskObservers) {
            getContentResolver().registerContentObserver(Uri.parse("content://" + taskObserver.uri), true, taskObserver);
        }
        registerReceiver(agendaChangedReceiver, intentFilter);
        if (intent != null && intent.getAction() != null) {
            if (intent.getAction().equals(ACTION_UPDATE)) {
                agendaChangedReceiver.onReceive(context, intent);
            }
        }

        getContentResolver().registerContentObserver(CalendarContract.Calendars.CONTENT_URI, false,observer);//true, observer);

        //TEMPORARY ATTEMPT WITH PERMANENT BROADCASTRECEIVER
        if (NEW_INTENTS) {
            Log.v("MYCALENDAR", "Registering receiver br2!!!");
            registerReceiver(br2, intentFilter2);
        }

        refreshList(context);
        // refresh the notifications at every minute
        new Timer().scheduleAtFixedRate(new TimerTask() {
            @Override
            public void run() {
                updateNotifications(context);
            }
        }, (60L*1000L), (60L * 1000L)); // every 1 min
            }
        };
        mainThread.run();
    }
    */

    /*
    @Override
    public void onCreate() {
        super.onCreate();
        Log.v("MYCALENDAR","in service's onCreate!!!!!!!!");
    }
    */

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        Log.v("MYCALENDAR","Service started");
        appendNotificationDiagnostic(this, "AgendaUpdateService.onStartCommand(): notification diagnostics path="
                + notificationDiagnosticLogFile(this).getAbsolutePath()
                + "; intent=" + intent
                + "; flags=" + flags
                + "; startId=" + startId);
        boolean wasRunning = serviceRunning;
        serviceRunning=true;

        if (wasRunning) {
            if (intent != null && ACTION_UPDATE.equals(intent.getAction())) {
                clearObserverTimer();
                refreshList(this);
            }
            return START_STICKY;
        }

        if (PERSISTENT_NOTIFICATION) {
            createNotificationChannel(this,NOTIFICATION_CHANNEL_ID);
            createNotificationChannel(this,SERV_NOTIFICATION_CHANNEL_ID);
            if (PERSISTENT_NOTIFICATION_IS_SUMMARY) {
                Notification n = createSummaryNotification(this, NOTIFICATION_CHANNEL_ID);
                appendNotificationOperation(this, "startForeground legacy summary; id=" + LEGACY_SUMMARY_NOTIFICATION_ID);
                startForeground(LEGACY_SUMMARY_NOTIFICATION_ID, n);
            }
            else {
                Notification n=createForegroundServiceNotification(this);
                appendNotificationOperation(this, "startForeground service notification; id=" + SERV_NOTIFICATION_ID);
                startForeground(SERV_NOTIFICATION_ID,n);
            }
            Log.v("MYCALENDAR","calling startForeground()");
        }

        setupService(intent, flags, startId);

        clearObserverTimer();
        // all refreshList() calls moved to the service
//                refreshList(context);
//                refreshListInUI();

        // TODO had to put it in a timer. If it's not delayed, it causes an exception because startForeground() was not called in time
        taskObserverRefreshTimer = new Timer();
        taskObserverRefreshTimer.schedule(new TimerTask() {
            @Override
            public void run() {
                // TODO: see if it's correct to call this one here. I don't think the widget does it
                Log.v("MYCALENDAR","in TimerTask; calling updateTaskObservers()");
                updateTaskObservers();
            }
        }, 5000);

        return START_STICKY;
    }

    String eventNotificationKey(long eventId, long startTime) {
        return eventId + ":" + startTime;
    }

    String eventNotificationTag(String notificationKey) {
        return EVENT_NOTIFICATION_TAG_PREFIX + notificationKey;
    }

    String reminderNotificationGroupKey(Context context, int calendarId) {
        if (!Settings.getBoolPref(context, "separateRemindersByCalendar", appWidgetId)) {
            return MY_NOTIFICATION_GROUP_ID;
        }
        return MY_NOTIFICATION_GROUP_ID + ".calendar." + calendarId;
    }

    boolean isEventNotificationTag(String tag) {
        return tag != null && tag.startsWith(EVENT_NOTIFICATION_TAG_PREFIX);
    }

    Long eventIdFromNotificationTag(String tag) {
        if (!isEventNotificationTag(tag)) {
            return null;
        }
        try {
            String notificationKey = tag.substring(EVENT_NOTIFICATION_TAG_PREFIX.length());
            int separator = notificationKey.indexOf(':');
            String eventIdPart = separator == -1 ? notificationKey : notificationKey.substring(0, separator);
            return Long.parseLong(eventIdPart);
        } catch (NumberFormatException e) {
            Log.w("MYCALENDAR", "Invalid event notification tag: " + tag, e);
            return null;
        }
    }

    String notificationKeyFromTag(String tag) {
        if (!isEventNotificationTag(tag)) {
            return null;
        }
        return tag.substring(EVENT_NOTIFICATION_TAG_PREFIX.length());
    }

    int notificationRequestCode(String notificationKey) {
        return notificationKey.hashCode();
    }

    String notificationContentText(NotificationDetails details) {
        if (details.location.isEmpty()) {
            return details.description;
        }
        return details.description + ", " + details.location;
    }

    String notificationBigText(NotificationDetails details) {
        if (details.location.isEmpty()) {
            return details.description;
        }
        return details.description + "\n" + details.location;
    }

    String describeEvent(ExtendedCalendarEvent event) {
        if (event == null) {
            return "event=null";
        }
        return "eventId=" + event.getId()
                + "; title=\"" + event.getTitle() + "\""
                + "; calendarId=" + event.getCalendarId()
                + "; start=" + event.getStartDate()
                + "; trigger=" + event.getTrigger();
    }

    String describeEvents(List<ExtendedCalendarEvent> events) {
        StringBuilder builder = new StringBuilder();
        builder.append("[");
        for (int i = 0; i < events.size(); i++) {
            if (i > 0) {
                builder.append("; ");
            }
            builder.append(describeEvent(events.get(i)));
        }
        builder.append("]");
        return builder.toString();
    }

    String swipeDismissBatchMessage(Context context, List<ExtendedCalendarEvent> events) {
        StringBuilder builder = new StringBuilder();
        builder.append(context.getString(R.string.confirm_dismiss_multiple_message, events.size()));
        builder.append("\n\n");

        int maxDisplayedEvents = 8;
        int displayedEvents = Math.min(events.size(), maxDisplayedEvents);
        for (int i = 0; i < displayedEvents; i++) {
            builder.append("- ");
            builder.append(events.get(i).getTitle());
            if (i < displayedEvents - 1) {
                builder.append("\n");
            }
        }
        if (events.size() > displayedEvents) {
            builder.append("\n");
            builder.append(context.getString(R.string.confirm_dismiss_more, events.size() - displayedEvents));
        }
        return builder.toString();
    }

    String describeNotification(StatusBarNotification notification) {
        if (notification == null) {
            return "notification=null";
        }
        CharSequence title = notification.getNotification().extras == null
                ? null
                : notification.getNotification().extras.getCharSequence(Notification.EXTRA_TITLE);
        CharSequence text = notification.getNotification().extras == null
                ? null
                : notification.getNotification().extras.getCharSequence(Notification.EXTRA_TEXT);
        return "pkg=" + notification.getPackageName()
                + "; id=" + notification.getId()
                + "; tag=" + notification.getTag()
                + "; key=" + notification.getKey()
                + "; title=\"" + title + "\""
                + "; text=\"" + text + "\"";
    }

    private File notificationDiagnosticLogFile(Context context) {
        File baseDir = null;
        File[] mediaDirs = context.getExternalMediaDirs();
        if (mediaDirs != null && mediaDirs.length > 0 && mediaDirs[0] != null) {
            baseDir = mediaDirs[0];
        }
        if (baseDir == null) {
            baseDir = context.getExternalFilesDir(null);
        }
        if (baseDir == null) {
            baseDir = context.getFilesDir();
        }
        return new File(baseDir, "notification-diagnostics.log");
    }

    // TODO: remove this persistent notification diagnostic logging once the notification TTL issue is resolved.
    private void appendNotificationDiagnostic(Context context, String message) {
        Log.w("MYCALENDAR", message);
        synchronized (notificationDiagnosticLogSyncObject) {
            File logFile = notificationDiagnosticLogFile(context);
            File parent = logFile.getParentFile();
            if (parent != null && !parent.exists() && !parent.mkdirs()) {
                Log.w("MYCALENDAR", "Cannot create notification diagnostic log directory: " + parent);
                return;
            }

            if (logFile.exists() && logFile.length() > NOTIFICATION_DIAGNOSTIC_MAX_BYTES) {
                File oldLogFile = new File(parent, "notification-diagnostics.previous.log");
                if (oldLogFile.exists() && !oldLogFile.delete()) {
                    Log.w("MYCALENDAR", "Cannot delete old notification diagnostic log: " + oldLogFile);
                }
                if (!logFile.renameTo(oldLogFile)) {
                    Log.w("MYCALENDAR", "Cannot rotate notification diagnostic log: " + logFile);
                }
            }

            SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS Z", Locale.US);
            FileWriter writer = null;
            try {
                writer = new FileWriter(logFile, true);
                writer.write(dateFormat.format(new Date()));
                writer.write(" ");
                writer.write(message);
                writer.write("\n");
            } catch (IOException e) {
                Log.w("MYCALENDAR", "Cannot write notification diagnostic log: " + logFile, e);
            } finally {
                if (writer != null) {
                    try {
                        writer.close();
                    } catch (IOException e) {
                        Log.w("MYCALENDAR", "Cannot close notification diagnostic log: " + logFile, e);
                    }
                }
            }
        }
    }

    private void appendNotificationOperation(Context context, String operation) {
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS Z", Locale.US);
        String entry = dateFormat.format(new Date())
                + " " + operation
                + "; thread=" + Thread.currentThread().getName();
        synchronized (recentNotificationOperationsSyncObject) {
            recentNotificationOperations.addLast(entry);
            while (recentNotificationOperations.size() > RECENT_NOTIFICATION_OPERATIONS_MAX) {
                recentNotificationOperations.removeFirst();
            }
        }
        appendNotificationDiagnostic(context, "notification operation: " + operation);
    }

    private void appendRecentNotificationOperations(Context context, String reason) {
        StringBuilder builder = new StringBuilder();
        builder.append(reason).append(": recent notification operations begin");
        synchronized (recentNotificationOperationsSyncObject) {
            if (recentNotificationOperations.isEmpty()) {
                builder.append("\n  <none>");
            } else {
                for (String operation : recentNotificationOperations) {
                    builder.append("\n  ").append(operation);
                }
            }
        }
        builder.append("\n").append(reason).append(": recent notification operations end");
        appendNotificationDiagnostic(context, builder.toString());
    }

    private void appendNotificationSnapshot(Context context, String reason) {
        NotificationManager notificationManager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (notificationManager == null) {
            appendNotificationDiagnostic(context, reason + ": cannot snapshot active notifications; NotificationManager is null");
            return;
        }

        try {
            StringBuilder builder = new StringBuilder();
            builder.append(reason).append(": active notification snapshot begin");
            for (StatusBarNotification activeNotification : notificationManager.getActiveNotifications()) {
                if (!BuildConfig.APPLICATION_ID.equals(activeNotification.getPackageName())) {
                    continue;
                }
                builder.append("\n  ").append(describeNotification(activeNotification));
            }
            builder.append("\n").append(reason).append(": active notification snapshot end");
            appendNotificationDiagnostic(context, builder.toString());
        } catch (RuntimeException e) {
            appendNotificationDiagnostic(context, reason + ": cannot snapshot active notifications: " + e);
        }
    }

    private String describeIntentExtras(Intent intent) {
        Bundle extras = intent.getExtras();
        if (extras == null || extras.isEmpty()) {
            return "<none>";
        }

        StringBuilder builder = new StringBuilder();
        boolean first = true;
        for (String key : extras.keySet()) {
            if (!first) {
                builder.append("; ");
            }
            first = false;
            Object value = extras.get(key);
            builder.append(key).append("=").append(value);
        }
        return builder.toString();
    }

    private void appendRuntimeState(Context context, String reason) {
        StringBuilder builder = new StringBuilder();
        builder.append(reason).append(": runtime state; currentTimeMs=").append(System.currentTimeMillis())
                .append("; elapsedRealtimeMs=").append(SystemClock.elapsedRealtime())
                .append("; uptimeMs=").append(SystemClock.uptimeMillis())
                .append("; pid=").append(Process.myPid())
                .append("; thread=").append(Thread.currentThread().getName());

        try {
            ActivityManager.RunningAppProcessInfo processInfo = new ActivityManager.RunningAppProcessInfo();
            ActivityManager.getMyMemoryState(processInfo);
            builder.append("; processImportance=").append(processInfo.importance)
                    .append("; processImportanceReasonCode=").append(processInfo.importanceReasonCode);
        } catch (RuntimeException e) {
            builder.append("; processStateError=").append(e);
        }

        PowerManager powerManager = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
        if (powerManager != null) {
            builder.append("; interactive=").append(powerManager.isInteractive());
        } else {
            builder.append("; interactive=<no PowerManager>");
        }

        KeyguardManager keyguardManager = (KeyguardManager) context.getSystemService(Context.KEYGUARD_SERVICE);
        if (keyguardManager != null) {
            builder.append("; keyguardLocked=").append(keyguardManager.isKeyguardLocked())
                    .append("; deviceLocked=").append(keyguardManager.isDeviceLocked());
        } else {
            builder.append("; keyguard=<no KeyguardManager>");
        }

        DisplayManager displayManager = (DisplayManager) context.getSystemService(Context.DISPLAY_SERVICE);
        if (displayManager != null) {
            Display[] displays = displayManager.getDisplays();
            builder.append("; displays=");
            if (displays == null || displays.length == 0) {
                builder.append("<none>");
            } else {
                for (int i = 0; i < displays.length; i++) {
                    if (i > 0) {
                        builder.append(", ");
                    }
                    Display display = displays[i];
                    builder.append("[id=").append(display.getDisplayId())
                            .append(", name=").append(display.getName())
                            .append(", state=").append(displayStateName(display.getState()))
                            .append("]");
                }
            }
        } else {
            builder.append("; displays=<no DisplayManager>");
        }

        appendNotificationDiagnostic(context, builder.toString());
    }

    private String displayStateName(int state) {
        switch (state) {
            case Display.STATE_OFF:
                return "OFF";
            case Display.STATE_ON:
                return "ON";
            case Display.STATE_DOZE:
                return "DOZE";
            case Display.STATE_DOZE_SUSPEND:
                return "DOZE_SUSPEND";
            case Display.STATE_UNKNOWN:
                return "UNKNOWN";
            default:
                return String.valueOf(state);
        }
    }

    boolean isWebUrl(String value) {
        return value != null && Patterns.WEB_URL.matcher(value.trim()).matches();
    }

    String webUrlWithScheme(String value) {
        String url = value.trim();
        if (!url.matches("(?i)^[a-z][a-z0-9+.-]*:.*")) {
            return "https://" + url;
        }
        return url;
    }

    PendingIntent createLocationActionIntent(Context context, int requestCode, NotificationDetails details) {
        if (details.location.isEmpty()) {
            return null;
        }

        Intent intent;
        if (isWebUrl(details.location)) {
            intent = new Intent(Intent.ACTION_VIEW, Uri.parse(webUrlWithScheme(details.location)));
        } else {
            intent = new Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode(details.location)));
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return PendingIntent.getActivity(context, requestCode, intent, PendingIntent.FLAG_UPDATE_CURRENT);
    }

    PendingIntent createActionIntent(Context context,int id,long eventId,String action) {
        return createActionIntent(context, id, eventId, action, null, null, -1);
    }

    PendingIntent createActionIntent(Context context, int id, long eventId, String action,
                                     @Nullable String notificationKey,
                                     @Nullable NotificationDetails details,
                                     long notificationWhen) {
        //if (!NEW_INTENTS) setupBroadcastReceiver();

        Log.v("MYCALENDAR","creating intent with id="+id+" and event id="+eventId+" for action "+action);

        Intent actionIntent = new Intent(action);
        actionIntent.setAction(action);
        actionIntent.putExtra(EXTRA_NOTIFICATION_ID, id);
        actionIntent.putExtra(EXTRA_EVENT_ID, eventId);
        if (notificationKey != null) {
            actionIntent.putExtra(EXTRA_NOTIFICATION_KEY, notificationKey);
            actionIntent.putExtra(EXTRA_NOTIFICATION_TAG, eventNotificationTag(notificationKey));
        }
        if (details != null) {
            actionIntent.putExtra(EXTRA_NOTIFICATION_GROUP_KEY, details.groupKey);
            actionIntent.putExtra(EXTRA_NOTIFICATION_TITLE, details.title);
            actionIntent.putExtra(EXTRA_NOTIFICATION_TEXT, notificationContentText(details));
        }
        if (notificationWhen >= 0) {
            actionIntent.putExtra(EXTRA_NOTIFICATION_WHEN, notificationWhen);
        }
        actionIntent.putExtra(EXTRA_NOTIFICATION_CREATED_AT, System.currentTimeMillis());
        // TODO remove this line
        PendingIntent actionPendingIntent =
                PendingIntent.getBroadcast(context, id, actionIntent, PendingIntent.FLAG_UPDATE_CURRENT);

        // Note: In Android 10 (API level 29) and higher, the platform automatically generates notification action buttons if an app does not provide its own. If you don't want your app's notifications to display any suggested replies or actions, you can opt-out of system-generated replies and actions by using setAllowGeneratedReplies() and setAllowSystemGeneratedContextualActions().

        return(actionPendingIntent);
    }

    // TODO: remove if unused
    PendingIntent createActivityActionIntent(Context context,int id,long eventId,String action) {
        //if (!NEW_INTENTS) setupBroadcastReceiver();

        Log.v("MYCALENDAR","creating activity intent with id="+id+" and event id="+eventId+" for action "+action);

        Intent actionIntent = new Intent(context, MainActivity.SnoozeReminderActivity.class);//action);
        actionIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        // https://stackoverflow.com/questions/9772927/flag-activity-new-task-clarification-needed
        //startActivity(actionIntent);
        actionIntent.setAction(action);
        actionIntent.putExtra(EXTRA_NOTIFICATION_ID, id);
        actionIntent.putExtra(EXTRA_EVENT_ID, eventId);
        PendingIntent actionPendingIntent =
                PendingIntent.getActivity(context, id, actionIntent, PendingIntent.FLAG_UPDATE_CURRENT);
        // Note: In Android 10 (API level 29) and higher, the platform automatically generates notification action buttons if an app does not provide its own. If you don't want your app's notifications to display any suggested replies or actions, you can opt-out of system-generated replies and actions by using setAllowGeneratedReplies() and setAllowSystemGeneratedContextualActions().

        return(actionPendingIntent);
    }

    private void createNotificationChannel(Context context,String CHANNEL_ID) {
        // Create the NotificationChannel, but only on API 26+ because
        // the NotificationChannel class is new and not in the support library
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            CharSequence name = "CalDAV Event Notifications";
            String description = "Channel for the event notifications about CalDAV events";
            int importance = NotificationManager.IMPORTANCE_HIGH; //IMPORTANCE_DEFAULT;
            notificationChannel = new NotificationChannel(CHANNEL_ID, name, importance);
            notificationChannel.setDescription(description);
            // Register the channel with the system; you can't change the importance
            // or other notification behaviors after this
            NotificationManager notificationManager = context.getSystemService(NotificationManager.class);
            notificationManager.createNotificationChannel(notificationChannel);
        }
    }

    void createNotification(Context context,long eventId,String notificationKey,NotificationDetails details,long notificationWhen) {
        createNotification(context, eventId, notificationKey, details, notificationWhen, false);
    }

    void createNotification(Context context,long eventId,String notificationKey,NotificationDetails details,long notificationWhen, boolean cancelBeforeNotify) {
        //createNotificationChannel(context,NOTIFICATION_CHANNEL_ID);

        int requestCode=notificationRequestCode(notificationKey);
        PendingIntent tapIntent=createActionIntent(context,requestCode,eventId,ACTION_VIEW, notificationKey, details, notificationWhen);
//        PendingIntent snoozePendingIntent=createActionIntent(context,id,eventId,ACTION_SNOOZE);
        PendingIntent snoozePendingIntent=createActivityActionIntent(context,requestCode,eventId,ACTION_SNOOZE);
        PendingIntent dismissPendingIntent=createActionIntent(context,requestCode,eventId,ACTION_DISMISS, notificationKey, details, notificationWhen);
        PendingIntent swipeDismissPendingIntent=createActionIntent(context,requestCode,eventId,ACTION_SWIPE_DISMISS, notificationKey, details, notificationWhen);
        PendingIntent locationPendingIntent=createLocationActionIntent(context, requestCode ^ 0x31f17c09, details);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, NOTIFICATION_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notes)
                .setContentTitle(details.title)
                .setContentText(notificationContentText(details))
                .setWhen(notificationWhen)
                .setShowWhen(false)
                .setPriority(NotificationCompat.PRIORITY_MAX) //PRIORITY_DEFAULT)
                .setCategory(NotificationCompat.CATEGORY_EVENT)
                .setStyle(new NotificationCompat.BigTextStyle()
                        .bigText(notificationBigText(details)))
//                        .addLine(str1)
//                        .addLine(str2)
//                        .setContentTitle("")
//                        .setSummaryText("+3 more"))
// Do not trigger an alert if the notification is already showing and is updated
                .setOnlyAlertOnce(true)
                // Apparently this causes it to be displayed as Heads-up notification
                // https://stackoverflow.com/questions/26451893/heads-up-notification-android-lollipop
                // https://stackoverflow.com/questions/33510861/how-to-show-heads-up-notifications-android
                //.setDefaults(Notification.DEFAULT_VIBRATE)
                .setDefaults(Notification.DEFAULT_ALL)
                // Set the intent that will fire when the user taps the notification
                .setContentIntent(tapIntent)
                .setDeleteIntent(swipeDismissPendingIntent)
                .addAction(R.drawable.ic_calendar_event/*ic_snooze*/, context.getString(R.string.snooze),
                        snoozePendingIntent)
                .addAction(R.drawable.ic_calendar_event/*ic_snooze*/, context.getString(R.string.dismiss),
                        dismissPendingIntent)
                // https://stackoverflow.com/questions/73074639/android-foreground-service-notification-delayed
                // but it requires API level 31
                //.setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
                ;

        if (locationPendingIntent != null) {
            int locationLabel = isWebUrl(details.location) ? R.string.visit_url : R.string.directions;
            builder.addAction(R.drawable.ic_location, context.getString(locationLabel), locationPendingIntent);
        }

        // Group the notifications
        // https://developer.android.com/training/notify-user/group
        // By default, notifications are sorted according to when they were posted, but you can change order by calling setSortKey().
        //
        // If alerts for a notification's group should be handled by a different notification, call setGroupAlertBehavior(). For example, if you want only the summary of your group to make noise, all children in the group should have the group alert behavior GROUP_ALERT_SUMMARY. The other options are GROUP_ALERT_ALL and GROUP_ALERT_CHILDREN.
        //
        builder=builder.setGroup(details.groupKey)
                .setGroupAlertBehavior(NotificationCompat.GROUP_ALERT_SUMMARY);

        NotificationManagerCompat notificationManager = NotificationManagerCompat.from(context);

        try {
            if (cancelBeforeNotify) {
                appendNotificationDiagnostic(context, "createNotification(): canceling existing notification before repost; tag="
                        + eventNotificationTag(notificationKey)
                        + "; id=" + EVENT_NOTIFICATION_ID
                        + "; notificationKey=" + notificationKey);
                appendNotificationOperation(context, "cancel event before repost; tag="
                        + eventNotificationTag(notificationKey)
                        + "; id=" + EVENT_NOTIFICATION_ID
                        + "; notificationKey=" + notificationKey);
                notificationManager.cancel(eventNotificationTag(notificationKey), EVENT_NOTIFICATION_ID);
            }
            throttleNotificationPost();
            appendNotificationOperation(context, "notify event; tag=" + eventNotificationTag(notificationKey)
                    + "; id=" + EVENT_NOTIFICATION_ID
                    + "; eventId=" + eventId
                    + "; notificationKey=" + notificationKey
                    + "; title=\"" + details.title + "\""
                    + "; notificationWhen=" + notificationWhen);
            notificationManager.notify(eventNotificationTag(notificationKey), EVENT_NOTIFICATION_ID, builder.build());
            lastNotificationPostMs = System.currentTimeMillis();
        } catch (RuntimeException e) {
            Log.e("MYCALENDAR", "Failed to post reminder notification key=" + notificationKey, e);
        }
    }

    private void throttleNotificationPost() {
        long now = System.currentTimeMillis();
        long nextAllowedPostMs = lastNotificationPostMs + MIN_NOTIFICATION_POST_INTERVAL_MS;
        if (now >= nextAllowedPostMs) {
            return;
        }

        try {
            Thread.sleep(nextAllowedPostMs - now);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    public Notification createSummaryNotification(Context appContext,String channel) {
        return createSummaryNotification(appContext, channel, MY_NOTIFICATION_GROUP_ID, new ArrayList<NotificationDetails>(), false);
    }

    public Notification createSummaryNotification(Context appContext,String channel, boolean doDisplayNotification) {
        return createSummaryNotification(appContext, channel, MY_NOTIFICATION_GROUP_ID, new ArrayList<NotificationDetails>(), doDisplayNotification);
    }

    public Notification createSummaryNotification(Context appContext, String channel, List<NotificationDetails> reminderDetails, boolean doDisplayNotification) {
        return createSummaryNotification(appContext, channel, MY_NOTIFICATION_GROUP_ID, reminderDetails, doDisplayNotification);
    }

    public Notification createSummaryNotification(Context appContext, String channel, String groupKey, List<NotificationDetails> reminderDetails, boolean doDisplayNotification) {
        return createSummaryNotification(appContext, channel, groupKey, reminderDetails, doDisplayNotification,
                System.currentTimeMillis(), false);
    }

    private Notification createSummaryNotification(Context appContext, String channel, String groupKey,
            List<NotificationDetails> reminderDetails, boolean doDisplayNotification, long createdAt, boolean quietRefresh) {
        //createNotificationChannel(appContext,channel);
        //PendingIntent tapIntent=createActionIntent(appContext,0,0,ACTION_OPEN_APP);
        PackageManager pm = getPackageManager();
        Intent launchIntent = pm.getLaunchIntentForPackage(BuildConfig.APPLICATION_ID);
        PendingIntent tapIntent = PendingIntent.getActivity(this, 0, launchIntent, 0);
        int reminderCount = reminderDetails == null ? 0 : reminderDetails.size();
        String title;
        String contentText;
        if (reminderCount == 0) {
            title = "Reminders";
            contentText = "No reminders triggered";
        }
        else if (reminderCount == 1) {
            title = "1 reminder triggered";
            contentText = "Expand to view the reminder";
        }
        else {
            title = reminderCount + " reminders triggered";
            contentText = "Expand to view reminders";
        }

        NotificationCompat.Builder builder =
                new NotificationCompat.Builder(appContext, channel)
                        .setContentTitle(title)
                        .setContentText(contentText)
                        .setSmallIcon(R.drawable.ic_notes)
                        .setPriority(NotificationCompat.PRIORITY_MAX)//PRIORITY_DEFAULT)
                        .setContentIntent(tapIntent)
                        // Do not trigger an alert if the notification is already showing and is updated
                        .setOnlyAlertOnce(true)
                        // Group the notifications
                        // https://developer.android.com/training/notify-user/group
                        // By default, notifications are sorted according to when they were posted, but you can change order by calling setSortKey().
                        //
                        // If alerts for a notification's group should be handled by a different notification, call setGroupAlertBehavior(). For example, if you want only the summary of your group to make noise, all children in the group should have the group alert behavior GROUP_ALERT_SUMMARY. The other options are GROUP_ALERT_ALL and GROUP_ALERT_CHILDREN.
                        //
                        .setGroup(groupKey)
                        //set this notification as the summary for the group
                        .setGroupSummary(true)
                        .setSortKey("0_summary")
                        .setGroupAlertBehavior(quietRefresh ? NotificationCompat.GROUP_ALERT_CHILDREN : NotificationCompat.GROUP_ALERT_SUMMARY);

        // Keep the age of the original summary across in-place updates and service restarts.
        builder.getExtras().putLong(EXTRA_NOTIFICATION_CREATED_AT, createdAt);
        Notification summaryNotification = builder.build();
        if (doDisplayNotification) {
            NotificationManagerCompat notificationManager = NotificationManagerCompat.from(appContext);
            appendNotificationDiagnostic(appContext, "createSummaryNotification(): canceling legacy summary id=" + LEGACY_SUMMARY_NOTIFICATION_ID);
            appendNotificationOperation(appContext, "cancel legacy summary; id=" + LEGACY_SUMMARY_NOTIFICATION_ID);
            notificationManager.cancel(LEGACY_SUMMARY_NOTIFICATION_ID);
            appendNotificationDiagnostic(appContext, "createSummaryNotification(): canceling legacy tagged summary tag="
                    + LEGACY_NOTIFICATION_GROUP_ID + "; id=" + SUMMARY_NOTIFICATION_ID);
            appendNotificationOperation(appContext, "cancel legacy tagged summary; tag="
                    + LEGACY_NOTIFICATION_GROUP_ID + "; id=" + SUMMARY_NOTIFICATION_ID);
            notificationManager.cancel(LEGACY_NOTIFICATION_GROUP_ID, SUMMARY_NOTIFICATION_ID);
            throttleNotificationPost();
            appendNotificationOperation(appContext, "notify summary; tag=" + groupKey
                    + "; id=" + SUMMARY_NOTIFICATION_ID
                    + "; reminderCount=" + reminderCount);
            notificationManager.notify(groupKey, SUMMARY_NOTIFICATION_ID, summaryNotification);
            lastNotificationPostMs = System.currentTimeMillis();
        }
        return(summaryNotification);
    }

    public Notification createForegroundServiceNotification(Context appContext) {
        return(createForegroundServiceNotification(appContext, false));
    }

    public Notification createForegroundServiceNotification(Context appContext, boolean doDisplayNotification) {
        //createNotificationChannel(appContext,SERV_NOTIFICATION_CHANNEL_ID);
        Log.v("MYCALENDAR","Creating foreground service notification on "+SERV_NOTIFICATION_CHANNEL_ID);
        //PendingIntent tapIntent=createActionIntent(appContext,0,0,ACTION_OPEN_APP);
        // Ensure that the activity is started only once
        // https://stackoverflow.com/questions/9598348/android-how-do-i-avoid-starting-activity-which-is-already-in-stack
        PackageManager pm = getPackageManager();
        Intent launchIntent = pm.getLaunchIntentForPackage(BuildConfig.APPLICATION_ID);
        PendingIntent tapIntent = PendingIntent.getActivity(this, 0, launchIntent, 0);
        Notification summaryNotification =
                new NotificationCompat.Builder(appContext, SERV_NOTIFICATION_CHANNEL_ID)
                        .setContentTitle("AgendaWidget Service")
                        //set content text to support devices running API level < 24
                        .setContentText("Android requires that this notification be displayed. You can swipe it away now.")
                        .setSmallIcon(R.drawable.ic_notes)
/*
                        //build summary info into InboxStyle template
                        .setStyle(new NotificationCompat.InboxStyle()
                                .addLine("Alex Faarborg  Check this out")
                                .addLine("Jeff Chang    Launch Party")
                                .setBigContentTitle("2 new messages")
                                .setSummaryText("janedoe@example.com"))
 */
                        .setPriority(NotificationCompat.PRIORITY_MAX)//PRIORITY_DEFAULT)
                        .setCategory(NotificationCompat.CATEGORY_EVENT)
                        .setContentIntent(tapIntent)
                        //.setStyle(new NotificationCompat.InboxStyle())
                        // Do not trigger an alert if the notification is already showing and is updated
                        .setOnlyAlertOnce(true)
                        // Group the notifications
                        // https://developer.android.com/training/notify-user/group
                        // By default, notifications are sorted according to when they were posted, but you can change order by calling setSortKey().
                        //
                        // If alerts for a notification's group should be handled by a different notification, call setGroupAlertBehavior(). For example, if you want only the summary of your group to make noise, all children in the group should have the group alert behavior GROUP_ALERT_SUMMARY. The other options are GROUP_ALERT_ALL and GROUP_ALERT_CHILDREN.
                        //
                        //.setGroup(MY_NOTIFICATION_GROUP_ID)
                        //set this notification as the summary for the group
                        //.setGroupSummary(true)
                        .setOngoing(false) // allow the user to swipe it away
                        .build();
        if (doDisplayNotification) {
            NotificationManagerCompat notificationManager = NotificationManagerCompat.from(appContext);
            appendNotificationOperation(appContext, "notify foreground service notification; id=" + SERV_NOTIFICATION_ID);
            notificationManager.notify(SERV_NOTIFICATION_ID, summaryNotification);
        }
        return(summaryNotification);
    }

    public void removeSummaryNotification(Context appContext) {
        NotificationManagerCompat notificationManager = NotificationManagerCompat.from(appContext);
        for (String groupKey : currentSummarySignatures.keySet()) {
            appendNotificationDiagnostic(appContext, "removeSummaryNotification(): canceling current summary tag="
                    + groupKey + "; id=" + SUMMARY_NOTIFICATION_ID);
            appendNotificationOperation(appContext, "cancel current summary; tag="
                    + groupKey + "; id=" + SUMMARY_NOTIFICATION_ID);
            notificationManager.cancel(groupKey, SUMMARY_NOTIFICATION_ID);
        }
        appendNotificationDiagnostic(appContext, "removeSummaryNotification(): canceling untagged summary id=" + SUMMARY_NOTIFICATION_ID);
        appendNotificationOperation(appContext, "cancel untagged summary; tag="
                + MY_NOTIFICATION_GROUP_ID + "; id=" + SUMMARY_NOTIFICATION_ID);
        notificationManager.cancel(MY_NOTIFICATION_GROUP_ID, SUMMARY_NOTIFICATION_ID);
        appendNotificationDiagnostic(appContext, "removeSummaryNotification(): canceling legacy untagged summary id=" + LEGACY_SUMMARY_NOTIFICATION_ID);
        appendNotificationOperation(appContext, "cancel legacy untagged summary; id=" + LEGACY_SUMMARY_NOTIFICATION_ID);
        notificationManager.cancel(LEGACY_SUMMARY_NOTIFICATION_ID);
        appendNotificationDiagnostic(appContext, "removeSummaryNotification(): canceling legacy tagged summary tag="
                + LEGACY_NOTIFICATION_GROUP_ID + "; id=" + SUMMARY_NOTIFICATION_ID);
        appendNotificationOperation(appContext, "cancel legacy tagged summary; tag="
                + LEGACY_NOTIFICATION_GROUP_ID + "; id=" + SUMMARY_NOTIFICATION_ID);
        notificationManager.cancel(LEGACY_NOTIFICATION_GROUP_ID, SUMMARY_NOTIFICATION_ID);
    }

    private void removeStaleIndividualNotifications(Context context) {
        if (legacyUntaggedNotificationsCleaned) {
            return;
        }

        NotificationManager notificationManager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (notificationManager == null) {
            Log.w("MYCALENDAR", "Cannot clean legacy notifications: NotificationManager is null");
            return;
        }

        try {
            for (StatusBarNotification activeNotification : notificationManager.getActiveNotifications()) {
                if (!BuildConfig.APPLICATION_ID.equals(activeNotification.getPackageName())) {
                    continue;
                }
                if (activeNotification.getTag() != null) {
                    continue;
                }

                int notificationId = activeNotification.getId();
                if (notificationId >= FIRST_EVENT_NOTIFICATION_ID && notificationId <= MAX_STALE_NOTIFICATION_ID_TO_CLEAN) {
                    appendNotificationDiagnostic(context, "removeStaleIndividualNotifications(): canceling legacy untagged notification; "
                            + describeNotification(activeNotification));
                    appendNotificationOperation(context, "cancel stale legacy untagged notification; id="
                            + notificationId + "; " + describeNotification(activeNotification));
                    notificationManager.cancel(notificationId);
                }
            }
            legacyUntaggedNotificationsCleaned = true;
        } catch (RuntimeException e) {
            Log.w("MYCALENDAR", "Cannot clean legacy notifications", e);
        }
    }

    private List<String> getActiveNotificationKeys(Context context) {
        List<String> activeNotificationKeys = new ArrayList<>();
        NotificationManager notificationManager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (notificationManager == null) {
            Log.w("MYCALENDAR", "Cannot query active notifications: NotificationManager is null");
            return null;
        }

        try {
            for (StatusBarNotification activeNotification : notificationManager.getActiveNotifications()) {
                if (!BuildConfig.APPLICATION_ID.equals(activeNotification.getPackageName())) {
                    continue;
                }

                String notificationKey = notificationKeyFromTag(activeNotification.getTag());
                if (notificationKey != null && !activeNotificationKeys.contains(notificationKey)) {
                    activeNotificationKeys.add(notificationKey);
                }
            }
        } catch (RuntimeException e) {
            Log.w("MYCALENDAR", "Cannot query active notifications; falling back to cached notification state", e);
            return null;
        }

        return activeNotificationKeys;
    }

    private Map<String, Long> getActiveNotificationPostTimes(Context context) {
        Map<String, Long> activeNotificationPostTimes = new HashMap<>();
        NotificationManager notificationManager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (notificationManager == null) {
            Log.w("MYCALENDAR", "Cannot query active notification post times: NotificationManager is null");
            return null;
        }

        try {
            for (StatusBarNotification activeNotification : notificationManager.getActiveNotifications()) {
                if (!BuildConfig.APPLICATION_ID.equals(activeNotification.getPackageName())) {
                    continue;
                }

                String notificationKey = notificationKeyFromTag(activeNotification.getTag());
                if (notificationKey != null) {
                    activeNotificationPostTimes.put(notificationKey, activeNotification.getPostTime());
                }
            }
        } catch (RuntimeException e) {
            Log.w("MYCALENDAR", "Cannot query active notification post times", e);
            return null;
        }

        return activeNotificationPostTimes;
    }

    private Map<String, Long> getActiveSummaryCreationTimes(Context context) {
        Map<String, Long> creationTimes = new HashMap<>();
        NotificationManager notificationManager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (notificationManager == null) {
            Log.w("MYCALENDAR", "Cannot query active summary notifications: NotificationManager is null");
            return null;
        }

        try {
            for (StatusBarNotification activeNotification : notificationManager.getActiveNotifications()) {
                if (!BuildConfig.APPLICATION_ID.equals(activeNotification.getPackageName())) {
                    continue;
                }

                if (activeNotification.getId() == SUMMARY_NOTIFICATION_ID
                        && activeNotification.getTag() != null
                        && activeNotification.getTag().startsWith(MY_NOTIFICATION_GROUP_ID)) {
                    // Summaries from older releases have no timestamp. Renew them on the first scan.
                    creationTimes.put(activeNotification.getTag(),
                            activeNotification.getNotification().extras.getLong(EXTRA_NOTIFICATION_CREATED_AT, 0L));
                }
            }
        } catch (RuntimeException e) {
            Log.w("MYCALENDAR", "Cannot query active summary notifications; falling back to cached summary state", e);
            return null;
        }

        return creationTimes;
    }

    private void removeStaleTaggedNotifications(Context context, List<String> activeNotificationKeys) {
        NotificationManager notificationManager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (notificationManager == null) {
            Log.w("MYCALENDAR", "Cannot remove stale tagged notifications: NotificationManager is null");
            return;
        }

        try {
            for (StatusBarNotification activeNotification : notificationManager.getActiveNotifications()) {
                if (!BuildConfig.APPLICATION_ID.equals(activeNotification.getPackageName())) {
                    continue;
                }

                String notificationKey = notificationKeyFromTag(activeNotification.getTag());
                if (notificationKey != null && !activeNotificationKeys.contains(notificationKey)) {
                    appendNotificationDiagnostic(context, "removeStaleTaggedNotifications(): canceling stale event notification; notificationKey="
                            + notificationKey + "; " + describeNotification(activeNotification));
                    appendNotificationOperation(context, "cancel stale tagged event notification; notificationKey="
                            + notificationKey + "; tag=" + activeNotification.getTag()
                            + "; id=" + activeNotification.getId());
                    notificationManager.cancel(activeNotification.getTag(), activeNotification.getId());
                }
            }
        } catch (RuntimeException e) {
            Log.w("MYCALENDAR", "Cannot remove stale tagged notifications", e);
        }
    }

    private void removeStaleSummaryNotifications(Context context, Map<String, String> activeSummarySignatures) {
        NotificationManager notificationManager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (notificationManager == null) {
            Log.w("MYCALENDAR", "Cannot remove stale summary notifications: NotificationManager is null");
            return;
        }

        try {
            for (StatusBarNotification activeNotification : notificationManager.getActiveNotifications()) {
                if (!BuildConfig.APPLICATION_ID.equals(activeNotification.getPackageName())) {
                    continue;
                }

                String tag = activeNotification.getTag();
                if (tag != null && tag.startsWith(MY_NOTIFICATION_GROUP_ID)
                        && !activeSummarySignatures.containsKey(tag)) {
                    appendNotificationDiagnostic(context, "removeStaleSummaryNotifications(): canceling stale summary notification; "
                            + describeNotification(activeNotification));
                    appendNotificationOperation(context, "cancel stale summary notification; tag="
                            + tag + "; id=" + activeNotification.getId());
                    notificationManager.cancel(tag, activeNotification.getId());
                }
            }
        } catch (RuntimeException e) {
            Log.w("MYCALENDAR", "Cannot remove stale summary notifications", e);
        }
    }

    private String buildSummarySignature(List<NotificationDetails> reminderDetails) {
        StringBuilder builder = new StringBuilder();
        builder.append(reminderDetails.size());
        for (NotificationDetails details : reminderDetails) {
            builder.append('|')
                    .append(details.startTime)
                    .append('|')
                    .append(details.triggerTime)
                    .append('|')
                    .append(details.description)
                    .append('|')
                    .append(details.location)
                    .append('|')
                    .append(details.title);
        }
        return builder.toString();
    }


    public void updateNotifications(Context context) {
        updateNotifications(context, true);
    }

    private void updateNotifications(Context context, boolean sendChangedBroadcast) {
        synchronized(mainSyncObject) {
            if (updateInProgress) {
                Log.w("MYCALENDAR", "updateNotifications(): update already in progress; ignoring the additional updateNotifications request");
                return;
            }
            updateInProgress = true;
        }

        boolean changed;
        try {
            changed = reconcileNotifications(context);
        } catch (RuntimeException e) {
            Log.e("MYCALENDAR", "Cannot finish updating reminder notifications; will retry on the next scan", e);
            return;
        } finally {
            synchronized (mainSyncObject) {
                updateInProgress = false;
            }
        }
        if (changed && sendChangedBroadcast) {
            sendBroadcastMessage(EVENTS_UPDATED_BROADCAST);
        }
    }

    private boolean reconcileNotifications(Context context) {
        boolean changed = false;
        List<String> previousNotifications = currentNotifications;
        Map<String, NotificationDetails> previousNotificationDetails = currentNotificationDetails;
        Map<String, NotificationDetails> newNotificationDetails = new HashMap<>();
        List<String> activeNotificationKeys = getActiveNotificationKeys(context);
        Map<String, Long> activeNotificationPostTimes = getActiveNotificationPostTimes(context);
        Map<String, Long> activeSummaryCreationTimes = getActiveSummaryCreationTimes(context);
        List<NotificationDetails> triggeredReminderDetails = new ArrayList<>();
        Map<String, List<NotificationDetails>> triggeredReminderDetailsByGroup = new HashMap<>();
        List<PendingReminderNotification> pendingReminderNotifications = new ArrayList<>();
        removeStaleIndividualNotifications(context);
        long updateStartTime = System.currentTimeMillis();

        // Create or update only the notifications whose content actually changed.
        newNotifications=new ArrayList<>();
        for(EventItem event : events) {
            if (event instanceof ExtendedCalendarEvent) {
                ExtendedCalendarEvent calendarEvent = (ExtendedCalendarEvent) event;

                if (calendarEvent.isTriggered()) {
                    SpannableString spanDate = formatDate(context, calendarEvent, false); //new SpannableString(sb.toString());
                    SpannableString spanTitle = formatTitle(context, calendarEvent); //new SpannableString(calendarEvent.getTitle());
                    long eventId = calendarEvent.getId();
                    long triggerTime = calendarEvent.getTrigger() == null ? calendarEvent.getStartDate().getTime() : calendarEvent.getTrigger().getTime();
                    String groupKey = reminderNotificationGroupKey(context, calendarEvent.getCalendarId());
                    NotificationDetails details = new NotificationDetails(spanTitle.toString(), spanDate.toString(), calendarEvent.getLocation(), calendarEvent.getStartDate().getTime(), triggerTime, groupKey);
                    String notificationKey = eventNotificationKey(eventId, details.startTime);
                    NotificationDetails previousDetails = previousNotificationDetails.get(notificationKey);
                    triggeredReminderDetails.add(details);
                    List<NotificationDetails> groupReminderDetails = triggeredReminderDetailsByGroup.get(details.groupKey);
                    if (groupReminderDetails == null) {
                        groupReminderDetails = new ArrayList<>();
                        triggeredReminderDetailsByGroup.put(details.groupKey, groupReminderDetails);
                    }
                    groupReminderDetails.add(details);
                    boolean isCached = previousNotifications.contains(notificationKey);
                    boolean isActive = activeNotificationKeys == null || activeNotificationKeys.contains(notificationKey);
                    Long activeNotificationPostTime = activeNotificationPostTimes == null ? null : activeNotificationPostTimes.get(notificationKey);
                    boolean needsPeriodicRefresh = isActive
                            && activeNotificationPostTime != null
                            && updateStartTime - activeNotificationPostTime >= REMINDER_NOTIFICATION_REFRESH_INTERVAL_MS;
                    boolean detailsChanged = !details.matches(previousDetails);
                    boolean needsUpdate = !isCached || !isActive || detailsChanged || needsPeriodicRefresh;
                    String updateReason = null;
                    if (!isCached) {
                        updateReason = "not cached";
                    } else if (!isActive) {
                        updateReason = "not active";
                    } else if (detailsChanged) {
                        updateReason = "details changed";
                    } else if (needsPeriodicRefresh) {
                        updateReason = "periodic hard refresh before Samsung notification TTL; activeNotificationAgeMs="
                                + (updateStartTime - activeNotificationPostTime);
                    }
                    pendingReminderNotifications.add(new PendingReminderNotification(eventId, notificationKey,
                            details, needsUpdate, needsPeriodicRefresh, updateReason));
                    newNotifications.add(notificationKey);
                    newNotificationDetails.put(notificationKey, details);
                }
            }
        }

        java.util.Collections.sort(pendingReminderNotifications, new java.util.Comparator<PendingReminderNotification>() {
            @Override
            public int compare(PendingReminderNotification first, PendingReminderNotification second) {
                if (first.details.triggerTime < second.details.triggerTime) return 1;
                if (first.details.triggerTime > second.details.triggerTime) return -1;
                return first.details.title.compareTo(second.details.title);
            }
        });

        // Android also removes a summary's children when the app cancels it. Cancel first,
        // then repost every still-triggered child of that group before restoring its summary.
        NotificationManagerCompat notificationManager = NotificationManagerCompat.from(context);
        Set<String> groupsToRefresh = new HashSet<>();
        if (activeSummaryCreationTimes != null) {
            for (Map.Entry<String, Long> summary : activeSummaryCreationTimes.entrySet()) {
                String groupKey = summary.getKey();
                long createdAt = summary.getValue();
                if (triggeredReminderDetailsByGroup.containsKey(groupKey)
                        && (createdAt > updateStartTime || updateStartTime - createdAt >= REMINDER_NOTIFICATION_REFRESH_INTERVAL_MS)) {
                    appendNotificationOperation(context, "refresh reminder group before timeout; tag=" + groupKey
                            + "; summaryCreatedAt=" + createdAt);
                    notificationManager.cancel(groupKey, SUMMARY_NOTIFICATION_ID);
                    groupsToRefresh.add(groupKey);
                }
            }
        }

        long notificationOrderBase = System.currentTimeMillis();
        for (int index = 0; index < pendingReminderNotifications.size(); index++) {
            PendingReminderNotification pendingNotification = pendingReminderNotifications.get(index);
            boolean refreshingGroup = groupsToRefresh.contains(pendingNotification.details.groupKey);
            if (pendingNotification.needsUpdate || refreshingGroup) {
                long notificationWhen = notificationOrderBase - index;
                appendNotificationDiagnostic(context, "updateNotifications(): posting reminder notification; notificationKey="
                        + pendingNotification.notificationKey
                        + "; reason=" + (refreshingGroup ? "group summary refresh" : pendingNotification.updateReason));
                createNotification(context, pendingNotification.eventId, pendingNotification.notificationKey,
                        pendingNotification.details, notificationWhen, pendingNotification.cancelBeforeNotify && !refreshingGroup);
                changed = true;
            }
        }

        removeStaleTaggedNotifications(context, newNotifications);

        // See if we have any new notifications
        for(String notificationKey : newNotifications) {
            if (!previousNotifications.contains(notificationKey)) {
                changed=true;
                break;
            }
        }

        // Remove all leftover notifications
        for(String notificationKey : previousNotifications) {
            if (!newNotifications.contains(notificationKey)) {
                appendNotificationDiagnostic(context, "updateNotifications(): canceling leftover event notification; notificationKey="
                        + notificationKey + "; tag=" + eventNotificationTag(notificationKey)
                        + "; id=" + EVENT_NOTIFICATION_ID);
                appendNotificationOperation(context, "cancel leftover event notification; notificationKey="
                        + notificationKey + "; tag=" + eventNotificationTag(notificationKey)
                        + "; id=" + EVENT_NOTIFICATION_ID);
                notificationManager.cancel(eventNotificationTag(notificationKey), EVENT_NOTIFICATION_ID);
                changed=true;
            }
        }
        currentNotifications=new ArrayList<>(newNotifications);
        currentNotificationDetails = newNotificationDetails;
        Map<String, String> newSummarySignatures = new HashMap<>();
        for (String groupKey : triggeredReminderDetailsByGroup.keySet()) {
            List<NotificationDetails> groupReminderDetails = triggeredReminderDetailsByGroup.get(groupKey);
            String newSummarySignature = buildSummarySignature(groupReminderDetails);
            newSummarySignatures.put(groupKey, newSummarySignature);
            String previousSummarySignature = currentSummarySignatures.get(groupKey);
            boolean missing = activeSummaryCreationTimes != null && !activeSummaryCreationTimes.containsKey(groupKey);
            boolean refreshingGroup = groupsToRefresh.contains(groupKey);
            if (refreshingGroup || missing || !newSummarySignature.equals(previousSummarySignature)) {
                long summaryCreatedAt = System.currentTimeMillis();
                if (!refreshingGroup && !missing) {
                    // Retain the original deadline. An unknown age is retried on the next scan.
                    summaryCreatedAt = activeSummaryCreationTimes == null ? 0L : activeSummaryCreationTimes.get(groupKey);
                }
                createSummaryNotification(context, NOTIFICATION_CHANNEL_ID, groupKey, groupReminderDetails, true,
                        summaryCreatedAt, refreshingGroup && (previousSummarySignature == null
                                || newSummarySignature.equals(previousSummarySignature)));
                changed = true;
            }
        }
        for (String groupKey : currentSummarySignatures.keySet()) {
            if (!newSummarySignatures.containsKey(groupKey)) {
                appendNotificationDiagnostic(context, "updateNotifications(): canceling leftover summary notification; tag="
                        + groupKey + "; id=" + SUMMARY_NOTIFICATION_ID);
                appendNotificationOperation(context, "cancel leftover summary notification; tag="
                        + groupKey + "; id=" + SUMMARY_NOTIFICATION_ID);
                notificationManager.cancel(groupKey, SUMMARY_NOTIFICATION_ID);
                changed = true;
            }
        }
        removeStaleSummaryNotifications(context, newSummarySignatures);
        currentSummarySignatures = newSummarySignatures;
        if (!AgendaUpdateService.PERSISTENT_NOTIFICATION /*|| !AgendaUpdateService.PERSISTENT_NOTIFICATION_IS_SUMMARY*/) {
            boolean hadSummary = previousNotifications.size()>1;
            boolean needsSummary = currentNotifications.size()>1;
            if (hadSummary != needsSummary) {
                if (needsSummary) {
                    createSummaryNotification(context,NOTIFICATION_CHANNEL_ID);
                }
                else {
                    removeSummaryNotification(context);
                }
            }
        }

        return changed;
    }

    int numTriggeredEvents() {
        int cnt=0;
        for(EventItem e : events) {
            if ((!(e instanceof ExtendedCalendarEvent)) || ((ExtendedCalendarEvent)e).isTriggered()) cnt++;
        }
        return(cnt);
    }

    public void refreshOneEvent(int appWidgetId,long ids) {
        events=ExtendedCalendars.refreshOneEvent(appWidgetId,ids,events);
    }

    public void refreshList(Context context) {
        synchronized(mainSyncObject) {
            if (updateInProgress) {
                Log.w("MYCALENDAR", "refreshList(): update already in progress; ignoring the additional refreshList request");
                return;
            }
            updateInProgress = true;
        }
        Log.w("MYCALENDAR","about to get events");
        events = Events.getEvents(appWidgetId);
        Log.w("MYCALENDAR","got events: "+events.size()+"; triggered="+numTriggeredEvents());

        synchronized(mainSyncObject) {
            updateInProgress = false;
        }

        sendBroadcastMessage(EVENTS_UPDATED_BROADCAST);
        updateNotifications(context, false);
    }

    public synchronized void updateTaskObservers() {
        List<TaskContract> providersInUser = TaskProvider.getProvidersInUse();
        List<String> taskProviderURIs = new ArrayList<>();
        for (TaskContract t : providersInUser) {
            try {
                if (!t.getProviderURI().isEmpty() && TaskProviderListAdapter.providerExists(t)) {
                    taskProviderURIs.add(t.getProviderURI());
                }
            } catch (SecurityException e) {
                // Do nothing
            }
        }

        //Context context = AgendaWidgetApplication.getContext();
        //context.stopService(new Intent(context, AgendaUpdateService.class));

        taskObservers = new AgendaWidget.TaskObserver[taskProviderURIs.size()];
        int i = 0;
        for (String uri : taskProviderURIs) {
            taskObservers[i] = new AgendaWidget.TaskObserver(new Handler(getMainLooper()), uri);
            i++;
        }
    }

    private void sendUpdate(Context context, Intent intent) {
        ComponentName thisAppWidget = new ComponentName(context.getPackageName(), MainActivity.class.getName());
        AppWidgetManager appWidgetManager = AppWidgetManager.getInstance(context);
        int[] appWidgetIds = appWidgetManager.getAppWidgetIds(thisAppWidget);
        Intent widgetUpdateIntent = new Intent();
        // TODO: see if I need to change the classes used below
        widgetUpdateIntent.setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE);
        widgetUpdateIntent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, appWidgetIds);
        if (!intent.getAction().equals(Intent.ACTION_TIME_TICK)) {
            widgetUpdateIntent.putExtra(AgendaWidget.ACTION_FORCE_UPDATE, true);
        }

        context.sendBroadcast(widgetUpdateIntent);
    }

    void removeNotification(Context ctx,long eventId) {
        NotificationManager notificationManager = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (notificationManager == null) {
            Log.w("MYCALENDAR", "Cannot remove notification: NotificationManager is null");
            return;
        }

        try {
            for (StatusBarNotification activeNotification : notificationManager.getActiveNotifications()) {
                if (!BuildConfig.APPLICATION_ID.equals(activeNotification.getPackageName())) {
                    continue;
                }

                Long activeEventId = eventIdFromNotificationTag(activeNotification.getTag());
                if (activeEventId != null && activeEventId == eventId) {
                    appendNotificationDiagnostic(ctx, "removeNotification(): canceling notification for eventId="
                            + eventId + "; " + describeNotification(activeNotification));
                    appendNotificationOperation(ctx, "cancel event notification by eventId; eventId="
                            + eventId + "; tag=" + activeNotification.getTag()
                            + "; id=" + activeNotification.getId());
                    notificationManager.cancel(activeNotification.getTag(), activeNotification.getId());
                }
            }
        } catch (RuntimeException e) {
            Log.w("MYCALENDAR", "Cannot remove notification for event " + eventId, e);
        }
    }

    /* external API =====> */

    @Override
    public void onDestroy() {
        Log.v("MYCALENDAR", "in destroy of SERVICE!!!");
        serviceRunning = false;
        if (notificationTimer != null) {
            notificationTimer.cancel();
            notificationTimer = null;
        }
        if (taskObserverRefreshTimer != null) {
            taskObserverRefreshTimer.cancel();
            taskObserverRefreshTimer = null;
        }
        try {
            unregisterReceiver(agendaChangedReceiver);
            if (NEW_INTENTS) {
                unregisterReceiver(br2); //, intentFilter2);
            }
        } catch (IllegalArgumentException e) {
            // java.lang.IllegalArgumentException: Receiver not registered: gr.ictpro.jsalatas.agendawidget.ui.AgendaWidget$AgendaUpdateService
            // do nothing
        }
        if (taskObservers != null) {
            for (AgendaWidget.TaskObserver taskObserver : taskObservers) {
                getContentResolver().unregisterContentObserver(taskObserver);
            }
        }
        if (observer != null) {
            getContentResolver().unregisterContentObserver(observer);
        }
        getContentResolver().unregisterContentObserver(calendarObserver);
        super.onDestroy();
    }

    IBinder mBinder = new LocalBinder();

    public class LocalBinder extends Binder {
        public AgendaUpdateService getServerInstance() {
            Log.v("MYCALENDAR","in getServerInstance()");
            return AgendaUpdateService.this;
        }
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        Log.v("MYCALENDAR","in onBind()");
        return mBinder;
    }

    public void clearObserverTimer() {
        if (observer != null) {
            observer.clearTimer();
        }
    }

    public List<EventItem> getEvents() {
        return(events);
    }

    public boolean isRunning() {
        return(serviceRunning);
    }
    /* <===== external API */
}
