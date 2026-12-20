# KernelSU UI-only release R8 rules
# Code shrinking/optimization/obfuscation is enabled, resource shrinking stays disabled.

# Keep metadata commonly used by Compose/Kotlin and libraries that inspect annotations/signatures.
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Android components are referenced from AndroidManifest.xml; AGP supplies the standard rules.
# Keep the Application explicitly because it also contains reflective OEM compatibility code.
-keep class com.example.execute.KernelSUApplication { *; }

# Parcelable CREATOR fields may be accessed by the Android framework.
-keepclassmembers class * implements android.os.Parcelable {
    public static final android.os.Parcelable$Creator CREATOR;
}

# Enum helpers can be accessed by generated/library code.
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Commons Compress optional codecs are intentionally not bundled.
-dontwarn com.github.luben.zstd.**
-dontwarn org.tukaani.xz.**

# Hidden/OEM APIs are resolved reflectively and can legitimately be absent per device.
-dontwarn android.os.SystemProperties

# Upstream UI migration rules
# Protobuf
-shrinkunusedprotofields

# Commons-compress
-dontwarn com.github.luben.zstd.**
