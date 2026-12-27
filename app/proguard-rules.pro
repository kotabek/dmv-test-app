# kotlinx.serialization keeps generated serializers reachable via reflection on the
# companion; R8 needs these rules for @Serializable classes in a minified release build.
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**

-keepclassmembers class **$$serializer { *; }
-keepclasseswithmembers class com.camototest.** {
    public static ** Companion;
}
-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <1> {
    static <1>$Companion Companion;
    static **$* *;
}
