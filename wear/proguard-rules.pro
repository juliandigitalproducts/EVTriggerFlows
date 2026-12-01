# Core: keep only what kotlinx.serialization and enum lookups need; R8 may shrink and optimize the rest of the BLE,
# crypto and policy code (code review A10: "-keep class de.juliandigitalproducts.evtriggerflows.core.**" switched R8 off for the whole core).
-keep @kotlinx.serialization.Serializable class de.juliandigitalproducts.evtriggerflows.core.** { *; }
-keepclassmembers enum de.juliandigitalproducts.evtriggerflows.core.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
    public static kotlin.enums.EnumEntries getEntries();
}
-keepclassmembers class * { @kotlinx.serialization.* <fields>; }
-keepclasseswithmembers class * { kotlinx.serialization.KSerializer serializer(...); }

# AGP 9 / R8: keep constructors that libraries create via reflection.
-keep class * implements androidx.startup.Initializer { <init>(); }
