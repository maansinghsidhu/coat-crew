# CoatCrew R8 Full-Mode ProGuard Rules

# Preserve annotations, generic signatures, and enclosing methods for Kotlinx Serialization & Room
-keepattributes *Annotation*, InnerClasses, Signature, EnclosingMethod

# Kotlinx Serialization
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.northfield.coatcrew.domain.model.** { *; }
-keep,includedescriptorclasses class com.northfield.coatcrew.data.ai.**$$serializer { *; }
-keepclassmembers class com.northfield.coatcrew.data.ai.** {
    *** Companion;
}
-keepclasseswithmembers class com.northfield.coatcrew.data.ai.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Room Database, Entities, DAOs & Relation POJOs
-keep class * extends androidx.room.RoomDatabase {
    <init>(...);
}
-keep @androidx.room.Entity class * {
    <init>(...);
    <fields>;
}
-keepclassmembers class com.northfield.coatcrew.data.local.** {
    <init>(...);
    <fields>;
}
-keep class com.northfield.coatcrew.data.local.CoatCrewDatabase_Impl { *; }
-keep class com.northfield.coatcrew.data.local.PaintBidDao_Impl { *; }

# ViewModel, Application, Receivers & Glance AppWidget
-keep class * extends androidx.lifecycle.AndroidViewModel {
    <init>(...);
}
-keep class com.northfield.coatcrew.CoatCrewApplication { *; }
-keep class com.northfield.coatcrew.service.JobTimerActionReceiver { *; }
-keep class com.northfield.coatcrew.widget.** { *; }

# Play Billing Library v8
-keep class com.android.billingclient.api.** { *; }

# Firebase AI & Cloud
-dontwarn com.google.firebase.**
-dontwarn org.robolectric.**
