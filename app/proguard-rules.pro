-keep class com.parcelpool.data.model.** { *; }
-keepclassmembers class com.parcelpool.data.model.** { *; }

# Supabase / ktor
-keep class io.github.jan.supabase.** { *; }
-keep class io.ktor.** { *; }

# kotlinx.serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class **$$serializer { *; }

# Hilt
-keep class dagger.hilt.** { *; }
-keep class javax.inject.** { *; }
