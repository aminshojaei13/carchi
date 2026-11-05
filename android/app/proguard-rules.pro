# ProGuard / R8 rules for Carchi App

# Preserve KotlinX Serialization generated serializers and annotations
-keepattributes *Annotation*,ElementValueAttribute,InnerClasses,Signature,EnclosingMethod

-keepclassmembers class * {
    @kotlinx.serialization.SerialName <fields>;
}

-keepclasseswithmembers class * {
    kotlinx.serialization.KSerializer serializer(...);
}

# Preserve data model classes in app.carchi
-keepclassmembers class app.carchi.** {
    *;
}
