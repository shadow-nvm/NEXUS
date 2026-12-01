# Firebase / Firestore
-keepattributes Signature
-keepattributes *Annotation*
-keep class com.google.firebase.** { *; }
-keep class com.google.android.gms.** { *; }
-dontwarn com.google.firebase.**
-dontwarn com.google.android.gms.**

# App models are mapped manually, but keep them safe if serialization is added later.
-keepclassmembers class com.agcst.nexus.data.model.** { *; }
