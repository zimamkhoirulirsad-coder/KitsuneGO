# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Preserve line numbers for stack traces without revealing original file names
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Keep Firestore & Curriculum data models intact for R8 minification
-keepclassmembers class com.example.data.firebase.** { *; }
-keep class com.example.data.firebase.** { *; }
-keep class com.example.data.curriculum.** { *; }

