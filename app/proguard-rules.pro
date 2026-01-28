# Add project specific ProGuard rules here.
# By default, the flags in this file are appended to flags specified
# in the SDK tools.

# Keep FHIR data models
-keep class com.neurohis.data.fhir.** { *; }

# Room
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *

# Hilt
-keep class dagger.hilt.** { *; }
-keep class javax.inject.** { *; }

# ML Kit
-keep class com.google.mlkit.** { *; }

# SQLCipher
-keep class net.sqlcipher.** { *; }
-keep class net.sqlcipher.database.** { *; }

# Application Specific
-keep class com.neurohis.philhealth.** { *; }
-keep class com.neurohis.ai.** { *; }
-keep class com.neurohis.ui.cockpit.panels.** { *; }
