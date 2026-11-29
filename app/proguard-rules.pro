-keep class com.fredsystems.aetheris.engine.NativeEngine { *; }
-keepclasseswithmembernames class * {
    native <methods>;
}
-keep class com.fredsystems.komarochess.data.** { *; }
-keep class com.github.bhlangonijr.chesslib.** { *; }
-dontwarn kotlinx.coroutines.**
