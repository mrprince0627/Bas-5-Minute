# Bas 5 Minute — R8 / ProGuard optimization & keep rules

# Keep Android entry points referenced from AndroidManifest.xml and system IPC
-keep public class com.prince.bas5minute.MainActivity
-keep public class com.prince.bas5minute.widget.QuickStartWidgetProvider {
    public <init>();
    public void onUpdate(...);
    public void onReceive(...);
}
-keep public class com.prince.bas5minute.reminder.TomorrowReminderReceiver {
    public <init>();
    public void onReceive(...);
}
-keep public class com.prince.bas5minute.service.TimerForegroundService {
    public <init>();
}

# Keep FileProvider for ShareCardGenerator PNG sharing
-keep class androidx.core.content.FileProvider { *; }

# Keep data models used for backup/restore JSON serialization and state snapshots
-keep class com.prince.bas5minute.data.CompletedTask { *; }
-keep class com.prince.bas5minute.data.DailyRecord { *; }
-keep class com.prince.bas5minute.data.PlannedTask { *; }
-keep class com.prince.bas5minute.data.AppStateSnapshot { *; }

# Preserve source file & line numbers only for crash stack traces
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Strip verbose/debug/info logs automatically in release builds
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
