# MyMark ProGuard / R8 rules
# Coil + Okio keep rules ship with the libraries.
-keep class androidx.exifinterface.** { *; }
# Keep our template / brand registries (referenced by id strings in UI state)
-keep class com.mymark.app.data.** { *; }
