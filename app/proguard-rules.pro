-keep class com.shibmagit.origintoggle.core.shizuku.ShellService { *; }
-keep class com.shibmagit.origintoggle.IShellService** { *; }
-keep class rikka.shizuku.** { *; }
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod

# Keep kotlinx.serialization models & generated serializers for release builds
-keepclassmembers class kotlinx.serialization.json.** { *; }
-keep,includedescriptorclasses class com.shibmagit.origintoggle.core.model.**$$serializer { *; }
-keepclassmembers class com.shibmagit.origintoggle.core.model.** {
    *** Companion;
}
-keepclasseswithmembers class com.shibmagit.origintoggle.core.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}
