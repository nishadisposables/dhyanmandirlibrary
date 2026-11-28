# Add project specific ProGuard rules here.
# Keep Room entities and generated code
-keep class com.dhyanmandir.library.data.local.entity.** { *; }
# Keep service account JSON fields parsed via org.json
-keepattributes Signature, InnerClasses, EnclosingMethod, *Annotation*
