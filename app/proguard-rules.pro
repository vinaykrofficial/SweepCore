-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Keep Shizuku UserService & AIDL stubs
-keep class com.sweepcore.cleaner.core.data.shizuku.SweepShellUserService { *; }
-keep class com.sweepcore.cleaner.ISweepShellService** { *; }
-keep class rikka.shizuku.** { *; }

# Keep kotlinx.serialization serializers
-keepattributes SourceFile,LineNumberTable
-keepclassmembers class * implements kotlinx.serialization.KSerializer {
    public static final ** INSTANCE;
}
-keep,includedescriptorclasses class com.sweepcore.cleaner.core.model.**$$serializer { *; }
-keepclassmembers class com.sweepcore.cleaner.core.model.** {
    *** Companion;
}
