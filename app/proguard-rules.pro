# Guava names this annotation, which only matters to a Java to Objective-C translator, but does not ship it.
-dontwarn com.google.j2objc.annotations.ReflectionSupport
-dontwarn com.google.j2objc.annotations.ReflectionSupport$Level

# WorkManager (pulled in by Glance) instantiates WorkDatabase_Impl reflectively; R8 full mode strips <init>().
-keep class androidx.work.impl.WorkDatabase_Impl {
    public <init>();
}
