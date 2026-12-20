# Qtide R8 rules (release builds). R8 shrinks code and resources; these keep the
# reflection/serialization entry points used by kotlinx.serialization and Chaquopy.

-keepattributes *Annotation*,InnerClasses,EnclosingMethod,Signature

# kotlinx.serialization: generated serializers and Companion lookups for @Serializable models.
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.qtide.**$$serializer { *; }
-keepclassmembers class com.qtide.** {
    *** Companion;
}
-keepclasseswithmembers class com.qtide.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Chaquopy: the Python bridge is reached through JNI/reflection.
-keep class com.chaquo.python.** { *; }
-keep class com.qtide.app.server.ChaquopyAppleEngine { *; }

# Optional platform integrations referenced by OkHttp/BouncyCastle but not bundled.
-dontwarn org.bouncycastle.**
-dontwarn org.conscrypt.**
-dontwarn org.openjsse.**
-dontwarn org.codehaus.mojo.animal_sniffer.**
-dontwarn org.slf4j.**

# jaudiotagger (audio tag/cover/lyrics embedding): keep the tag readers/writers and ignore
# desktop-only image/sound classes that are never touched on Android.
-keep class org.jaudiotagger.** { *; }
-dontwarn java.awt.**
-dontwarn javax.imageio.**
-dontwarn javax.sound.**
-dontwarn javax.swing.**
