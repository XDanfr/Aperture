# Project-specific R8 / ProGuard rules for Aperture.

# The Jellyfin SDK logs through kotlin-logging's SLF4J backend; slf4j-api is bundled and, with no
# binding, logs nowhere. Its optional binding classes aren't present.
-dontwarn org.slf4j.impl.**

# Moshi codegen adapters live in :shared. Its KSP-generated keep rules
# (META-INF/proguard/moshi-*.pro) are not packaged into the library, so R8
# strips the adapters and Moshi fails to find them by name at runtime.
-if @com.squareup.moshi.JsonClass class *
-keepnames class <1>
-if @com.squareup.moshi.JsonClass class **$*
-keepnames class <1>$<2>
-if @com.squareup.moshi.JsonClass class *
-keep class <1>JsonAdapter {
    <init>(...);
    <fields>;
}
-if @com.squareup.moshi.JsonClass class **$*
-keep class <1>$<2>JsonAdapter {
    <init>(...);
    <fields>;
}
