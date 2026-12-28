# CoatCrew R8 Full-Mode ProGuard Rules

-keep class com.northfield.coatcrew.** { *; }

# Kotlinx Serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.northfield.coatcrew.domain.model.**$$serializer { *; }
-keepclassmembers class com.northfield.coatcrew.domain.model.** {
    *** Companion;
}
-keepclasseswithmembers class com.northfield.coatcrew.domain.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclassmembers class com.northfield.coatcrew.data.ai.** {
    *** Companion;
}
-keepclasseswithmembers class com.northfield.coatcrew.data.ai.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Room Database & Entities
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * {
    <init>(...);
}
-keepclassmembers class com.northfield.coatcrew.data.local.** {
    <init>(...);
}

# Play Billing Library v8
-keep class com.android.billingclient.api.** { *; }

# Glance AppWidget
-keep class com.northfield.coatcrew.widget.** { *; }

# Firebase & Coroutines
-dontwarn com.google.firebase.**
-dontwarn org.robolectric.**
