# Core: keep only what kotlinx.serialization and enum lookups need; R8 may shrink and optimize the rest of the BLE,
# crypto and policy code (code review A10: "-keep class de.juliandigitalproducts.evtriggerflows.core.**" switched R8 off for the whole core).
-keep @kotlinx.serialization.Serializable class de.juliandigitalproducts.evtriggerflows.core.** { *; }
-keepclassmembers enum de.juliandigitalproducts.evtriggerflows.core.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
    public static kotlin.enums.EnumEntries getEntries();
}
-keep class * extends androidx.work.ListenableWorker { <init>(...); }
-keepclassmembers class * { @kotlinx.serialization.* <fields>; }
-keepclasseswithmembers class * { kotlinx.serialization.KSerializer serializer(...); }

# AGP 9 / R8 strips constructors that libraries only reach via reflection. WorkManager creates its
# Room database (WorkDatabase_Impl) and the androidx.startup initializers reflectively at app start;
# without these rules the app crashes immediately (v1.3.1).
-keep class * extends androidx.room.RoomDatabase { <init>(); }
-keep class * implements androidx.startup.Initializer { <init>(); }
-keep class * extends androidx.work.InputMerger { <init>(); }
-keep class * extends androidx.glance.appwidget.GlanceAppWidgetReceiver { <init>(); }
