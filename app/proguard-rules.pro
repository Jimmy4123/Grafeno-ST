# Keep line numbers & source file metadata for clearer crash reports
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Preserve annotations used by Firebase Firestore, Room, and Serialization
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Keep @Keep annotated classes and members (Firestore POJOs/DTOs)
-keep class androidx.annotation.Keep
-keep @androidx.annotation.Keep class * {
    <fields>;
    <methods>;
}
-keepclassmembers @androidx.annotation.Keep class * {
    *;
}

# Firestore DTOs and domain models
-keepclassmembers class com.example.data.remote.firebase.** {
    *;
}
-keep class com.example.data.remote.firebase.** { *; }
-keep class com.example.domain.model.** { *; }

# Firebase Firestore / Auth / Common
-keep class com.google.firebase.firestore.** { *; }
-keep class com.google.firebase.auth.** { *; }
-dontwarn com.google.firebase.**

# Jetpack Credential Manager & Google Sign-In
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }
-dontwarn androidx.credentials.**

# Kotlinx Serialization (Navigation Compose routes & data models)
-keepattributes *Annotation*,InnerClasses
-dontnote kotlinx.serialization.Annotations.**
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.example.ui.navigation.**$$serializer { *; }
-keepclassmembers class com.example.ui.navigation.** {
    *** Companion;
}
-keepclasseswithmembers class com.example.ui.navigation.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.example.domain.model.**$$serializer { *; }
-keepclassmembers class com.example.domain.model.** {
    *** Companion;
}
-keepclasseswithmembers class com.example.domain.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Room Database generated impls & entities
-keep class * extends androidx.room.RoomDatabase { <init>(); }
-keep @androidx.room.Entity class * { *; }
-dontwarn androidx.room.paging.**

# Media3 relies on its bundled consumer rules; suppress optional dependency warnings
-dontwarn androidx.media3.**

# Coil decoders (GIF / ImageDecoder)
-keep class coil.decode.** { <init>(...); }
-dontwarn coil.**

# Keep Android WebView JavaScript/message interfaces if used
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# OkHttp / Conscrypt / WebView
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

