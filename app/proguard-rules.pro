# Regras do R8. Room e Compose já trazem as suas.
# Receivers e Application são declarados no manifesto, então o R8 os mantém.

# O widget (Glance) roda pelo WorkManager e não carrega se o R8 remover ou renomear essas classes.
-keep class androidx.glance.** { *; }
-keep class com.wenes.suplementos.widget.** { *; }
-keep class androidx.work.** { *; }
-keep class androidx.startup.** { *; }
-keep class * extends androidx.work.ListenableWorker { <init>(...); }
