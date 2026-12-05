# Keep model classes for Firestore serialization/deserialization
-keep class com.example.proyectofinal.model.** { *; }

# Keep Firebase / Firestore attributes
-keepattributes Signature
-keepattributes *Annotation*
-dontwarn com.google.firebase.**
