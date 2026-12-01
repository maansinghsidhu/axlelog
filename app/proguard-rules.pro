# R8 keep rules for AxleLog
-dontwarn kotlin.annotations.jvm.**
-dontwarn com.google.errorprone.annotations.**
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keep class io.appfactory.axlelog.domain.model.** { *; }
-keep class io.appfactory.axlelog.domain.backup.** { *; }
