# Socket.IO & Gson keep rules
-keep class com.rummy.classic.model.** { *; }
-keepattributes *Annotation*
-keepclassmembers class * {
    @com.google.gson.annotations.SerializedName <fields>;
}
-keep class io.socket.** { *; }
-keep class org.webrtc.** { *; }
