# Reglas de R8/ProGuard para la app Coca-cola / MiSaldo
#
# Room genera implementaciones por reflexión: hay que conservar la base de datos
# y sus implementaciones generadas.
-keep class * extends androidx.room.RoomDatabase { *; }
-keep class com.example.data.database.AppDatabase_Impl { *; }
-keep class com.example.data.model.** { *; }

# El receptor de alarmas se instancia desde el sistema (AndroidManifest).
-keep class com.example.reminder.** { *; }

# La actividad principal se lanza desde el launcher.
-keep class com.example.MainActivity { *; }

# Conservar nombres de clases anotadas (@Keep de androidx.annotation).
-keep,allowobfuscation @interface androidx.annotation.Keep
-keep @androidx.annotation.Keep class * { *; }

# Información útil en los reportes de fallos de Google Play / logcat.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
