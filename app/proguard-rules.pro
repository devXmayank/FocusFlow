# Keep Kotlinx Serialization classes & serializers
-keepattributes *Annotation*, InnerClasses, Signature
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.focusflow.app.data.**$$serializer { *; }
-keep class com.focusflow.app.data.** { *; }

# Keep WebView JavascriptInterface bridge methods for YouTube Study Mode
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
-keepattributes JavascriptInterface

# Keep Android service/receiver/activity entry points
-keep public class com.focusflow.app.service.** { *; }
-keep public class com.focusflow.app.ui.BlockedActivity { *; }
