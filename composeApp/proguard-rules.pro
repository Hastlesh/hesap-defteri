# Hesap Defteri — R8 kuralları (yayın derlemesi)
# Ayarlar JSON olarak saklanır: serileştirilen sınıflar ve alan adları korunur (eski kayıtlar okunabilsin)
-keep,includedescriptorclasses class com.celikgames.hesapdefteri.**$$serializer { *; }
-keepclassmembers class com.celikgames.hesapdefteri.** {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}
-keep @kotlinx.serialization.Serializable class com.celikgames.hesapdefteri.** { *; }
# Çökme raporlarında satır numaraları okunabilsin
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
