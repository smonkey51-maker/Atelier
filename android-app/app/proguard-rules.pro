# Regole per la minimizzazione (R8).
# La libreria androidbrowserhelper usa i nomi delle sue classi (LauncherActivity attiva e disattiva
# componenti per nome): se R8 li rinomina l'app va in crash all'avvio.
-keep class com.google.androidbrowserhelper.** { *; }
-keepattributes SourceFile, LineNumberTable
-keep class app.atelier.wardrobe.** { *; }
