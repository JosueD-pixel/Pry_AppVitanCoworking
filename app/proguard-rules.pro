# Reglas de ofuscado (R8) - VITAN Coworking

# Anotaciones y firmas: Retrofit las lee para saber a que PHP llamar
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod

# Serializers que genera kotlinx-serialization
-keepclassmembers class **$$serializer { *; }

# Clases que llegan o salen como JSON (Cls_Reserva, dataSala, LoginResponse...)
-keep class com.example.pry_appvitancoworking.Modelo.** { *; }

# Interfaz de Retrofit (ApiService)
-keep interface com.example.pry_appvitancoworking.InterfaceApi.** { *; }

# Silenciar advertencias de las librerias
-dontwarn okhttp3.**
-dontwarn retrofit2.**
