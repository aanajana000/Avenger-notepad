# ProGuard / R8 rules for Avengers Notepad (Cartoon.inc)

# Keep model classes (used in JSON backup/restore reflection-free serialization & Intent extras)
-keep class com.cartooninc.avengersnotepad.model.** { *; }

# Keep BroadcastReceivers
-keep class com.cartooninc.avengersnotepad.receiver.** { *; }

# Keep custom Views referenced in XML layouts
-keep class * extends android.view.View {
    public <init>(android.content.Context);
    public <init>(android.content.Context, android.util.AttributeSet);
    public <init>(android.content.Context, android.util.AttributeSet, int);
}

# Preserve line numbers for stack traces
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# AndroidX Biometric
-keep class androidx.biometric.** { *; }
