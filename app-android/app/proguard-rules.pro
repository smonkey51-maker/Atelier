# ML Kit crea questi componenti per riflessione: senza costruttore lo scontorno smette di funzionare, senza errori.
-keep class * implements com.google.firebase.components.ComponentRegistrar { <init>(); }
