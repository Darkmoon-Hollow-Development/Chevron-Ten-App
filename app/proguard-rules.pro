# OkHttp, Coil and WorkManager ship their own rules. Nothing in this app uses reflection.
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
# Ktor refers to JVM classes Android doesn't have; they're never used on a phone.
-dontwarn org.slf4j.**
-dontwarn java.lang.management.**
-dontwarn io.ktor.util.debug.**
