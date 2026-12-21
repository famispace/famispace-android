# Proguard rules for FamiSpace
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod

# Keep Gson / Retrofit DTOs and enums
-keep class com.famispace.app.data.model.** { *; }
-keepclassmembers class * {
    @com.google.gson.annotations.SerializedName <fields>;
}

# Keep WebView JavaScript bridge methods (YouTubeIFrameWebView)
-keepattributes JavascriptInterface
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# Preserve Retrofit service interfaces
-keep,allowobfuscation,allowshrinking interface retrofit2.Call
-keep,allowobfuscation,allowshrinking class retrofit2.Response
-keep,allowobfuscation,allowshrinking class kotlin.coroutines.Continuation

# Keep line numbers for crash deobfuscation
-keepattributes SourceFile,LineNumberTable
