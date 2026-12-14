# Mantener modelos de kotlinx.serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.tes.app.core.domain.model.**$$serializer { *; }
-keepclassmembers class com.tes.app.core.domain.model.** {
    *** Companion;
}
-keepclasseswithmembers class com.tes.app.core.domain.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Mantener Room y Workers
-keep class com.tes.app.core.data.database.** { *; }
-keep class com.tes.app.core.sync.folder_watcher.SafSyncWorker { *; }
-keep class com.tes.app.feature.notifications.MicroDefNotificationWorker { *; }
