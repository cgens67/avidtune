# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.kts.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
#-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile

## Kotlin Serialization
# Keep `Companion` object fields of serializable classes.
# This avoids serializer lookup through `getDeclaredClasses` as done for named companion objects.
-if @kotlinx.serialization.Serializable class **
-keepclasseswithmembers class <1> {
    static <1>$Companion Companion;
}

# Keep `serializer()` on companion objects (both default and named) of serializable classes.
-if @kotlinx.serialization.Serializable class ** {
    static **$* *;
}
-keepclasseswithmembers class <2>$<3> {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep `INSTANCE.serializer()` of serializable objects.
-if @kotlinx.serialization.Serializable class ** {
    public static ** INSTANCE;
}
-keepclasseswithmembers class <1> {
    public static <1> INSTANCE;
    kotlinx.serialization.KSerializer serializer(...);
}

# @Serializable and @Polymorphic are used at runtime for polymorphic serialization.
-keepattributes RuntimeVisibleAnnotations,AnnotationDefault

-dontwarn javax.servlet.ServletContainerInitializer
-dontwarn org.bouncycastle.jsse.BCSSLParameters
-dontwarn org.bouncycastle.jsse.BCSSLSocket
-dontwarn org.bouncycastle.jsse.provider.BouncyCastleJsseProvider
-dontwarn org.conscrypt.Conscrypt$Version
-dontwarn org.conscrypt.Conscrypt
-dontwarn org.conscrypt.ConscryptHostnameVerifier
-dontwarn org.openjsse.javax.net.ssl.SSLParameters
-dontwarn org.openjsse.javax.net.ssl.SSLSocket
-dontwarn org.openjsse.net.ssl.OpenJSSE
-dontwarn org.slf4j.impl.StaticLoggerBinder


## Logging (does not affect Timber)
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    ## Leave in release builds
    #public static int i(...);
    #public static int w(...);
    #public static int e(...);
}

# Generated automatically by the Android Gradle plugin.
-dontwarn java.beans.BeanDescriptor
-dontwarn java.beans.BeanInfo
-dontwarn java.beans.IntrospectionException
-dontwarn java.beans.Introspector
-dontwarn java.beans.PropertyDescriptor
-dontwarn okhttp3.internal.Util


## Rules for PipePipeExtractor
-keep class project.pipepipe.extractor.** { *; }
-keep class project.pipepipe.shared.** { *; }

## Netty rules (used by PipePipeExtractor dependencies)
-dontwarn io.netty.**
-dontwarn org.apache.log4j.**
-dontwarn org.apache.logging.log4j.**
-dontwarn reactor.blockhound.**
-dontwarn io.micrometer.context.**
-dontwarn javax.enterprise.inject.**

## Lettuce (Redis client used by PipePipeExtractor)
-dontwarn io.lettuce.core.**

## Reactor
-dontwarn reactor.util.context.**

## Keep Wire protobuf classes
-keep class com.squareup.wire.** { *; }

## Rules for Ktor
-dontwarn java.lang.management.**

## Prevent R8 from unboxing/flattening PlayerV2 parameter holder classes into a 60+
## parameter method signature that triggers an ART VerifyError in release builds.
-keep class com.cgens67.avidtune.ui.player.PlayerV2Colors { *; }
-keep class com.cgens67.avidtune.ui.player.PlayerV2Preferences { *; }
-keep class com.cgens67.avidtune.ui.player.PlayerV2LyricsState { *; }
-keep class com.cgens67.avidtune.ui.player.PlayerV2VideoActions { *; }
-keep class com.cgens67.avidtune.ui.player.PlayerV2PlaybackState { *; }
-keepclassmembers class com.cgens67.avidtune.ui.player.PlayerV2Kt {
    *** PlayerV2Portrait(...);
    *** PlayerV2Landscape(...);
    *** PlayerV2Portrait$default(...);
    *** PlayerV2Landscape$default(...);
    *** PlayerV2Portrait$lambda*(...);
    *** PlayerV2Landscape$lambda*(...);
}