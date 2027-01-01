# ==== Aturan R8 untuk AmberLauncher ====
# Tujuan: memangkas kode pustaka yang tidak terpakai (terutama ribuan ikon
# material-icons-extended) supaya APK lebih kecil dan aplikasi lebih ringan dimuat.
# Kode aplikasi sendiri TIDAK diubah/dibuang/diganti namanya, karena kode native
# (JNI) memanggil Java lewat nama dan Gson membaca field lewat refleksi.

# Nama kelas & metode tidak diacak (JNI mencarinya lewat nama; log crash tetap terbaca).
-dontobfuscate
-dontwarn **
-allowaccessmodification
-optimizationpasses 5
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
}

# Info yang dibutuhkan refleksi (Gson, enum, kelas dalam) dan stack trace yang terbaca.
-keepattributes Signature,InnerClasses,EnclosingMethod,*Annotation*,SourceFile,LineNumberTable,Exceptions

# Seluruh kode aplikasi dibiarkan utuh (model JSON Gson, jembatan JNI, refleksi).
-keep class com.aistudio.novacraft.launcher.** { *; }

# Kelas Java yang dipanggil dari pustaka native (libpojavexec, SDL, bytehook, dll.).
-keep class com.movtery.** { *; }
-keep class org.lwjgl.** { *; }
-keep class org.libsdl.** { *; }
-keep class com.oracle.** { *; }
-keep class com.bytedance.** { *; }
-keep class androidx.graphics.path.** { *; }

# Klien proxy TouchController hanya dipanggil lewat refleksi; tanpa ini R8 membuangnya.
-keep class top.fifthlight.touchcontroller.** { *; }

# Mesin Rust (Horizon): hanya pertahankan kelas & entry point JNI / NativeActivity yang dipakai libhorizon_android.so.
-keep class dev.horizon.android.HorizonActivity {
    public <init>();
    native <methods>;
    public void onCreate(android.os.Bundle);
    public void onNewIntent(android.content.Intent);
    public void onActivityResult(int, int, android.content.Intent);
    public void onTrimMemory(int);
    public java.io.File getFilesDir();
    public java.io.File getCacheDir();
    public void startActivity(android.content.Intent);
    public void startActivity(android.content.Intent, android.os.Bundle);
    public void startActivityForResult(android.content.Intent, int, android.os.Bundle);
}

# Perlindungan R8 Full Mode untuk Gson, OkHttp, dan Coroutines agar tidak memangkas target refleksi/ServiceLoader.
-keep class * extends com.google.gson.TypeToken
-keep class * extends com.google.gson.TypeAdapterFactory
-keepclassmembers,allowobfuscation class * {
    @com.google.gson.annotations.SerializedName <fields>;
}
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-dontnote okhttp3.**
-dontnote okio.**

# Semua metode native tidak boleh dihapus atau diganti namanya.
-keepclasseswithmembernames,includedescriptorclasses class * {
    native <methods>;
}
