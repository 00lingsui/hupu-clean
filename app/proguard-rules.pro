# ============================================================
#  libxposed API 102 · ProGuard/R8 规则
# ============================================================

# 编译期依赖，运行期由框架提供
-dontwarn io.github.libxposed.**
-dontwarn androidx.annotation.**

# HupuModule 必须保留原始全限定名：
# META-INF/xposed/java_init.list 中写的就是这个名字
-keep class com.hupu.clean.HupuModule { public <init>(); }
-keep,allowoptimization public class * extends io.github.libxposed.api.XposedModule { public <init>(); }
-adaptresourcefilecontents META-INF/xposed/java_init.list

# 资源名反射（按 id 名判断广告位）依赖资源表，保留资源字符串
-keepclassmembers class **.R$* { public static <fields>; }

# ============================================================
#  体积优化：目标 APK <= 200KB
# ============================================================
-repackageclasses 'o'
-allowaccessmodification
-overloadaggressively
-dontusemixedcaseclassnames
