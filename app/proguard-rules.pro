# XML 里按类名反射实例化的控件
-keep class org.uikit.** { *; }
-keep public class * extends android.view.View

# JNI / core 的 Java 绑定（方法名与 native 一一对应，不能改名）
-keep class jp.hiroshiba.voicevoxcore.** { *; }

# 系统通过 intent 拉起的组件
-keep class com.styisme.voicevoxwear.tts.** { *; }
-keep class com.styisme.voicevoxwear.ui.** { *; }

-keepattributes *Annotation*
-dontwarn org.jetbrains.annotations.**

# core 的 Java 绑定带了 jakarta 校验/空标注，运行期不需要
-dontwarn jakarta.**
# Gson 反射读 metas 的字段名，别被裁掉
-keep class jp.hiroshiba.voicevoxcore.** { *; }
-keepclassmembers,allowobfuscation class * {
    @com.google.gson.annotations.SerializedName <fields>;
}
