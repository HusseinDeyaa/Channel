# تشغيل المشروع على تطبيق Code on the Go

تم تجهيز إعدادات Gradle والذاكرة لتعمل بشكل أفضل على الهاتف داخل **Code on the Go** (ذاكرة `Xmx2g`، عدد العمال `2`، ترجمة Kotlin داخل العملية `in-process`، تعطيل الكاش غير المتوافق مع الهاتف، وإزالة الإضافات غير المستخدمة مثل `KSP` و`Firebase BOM` و`foojay`).

## خطوات التشغيل بعد التنزيل من GitHub

1. **إنشاء ملف `debug.keystore` (ضروري للبناء):**
   ملف `debug.keystore` مستبعد من GitHub عبر `.gitignore`، لكن النسخة المشفرة موجودة في جذر المشروع (`debug.keystore.base64`). افتح الطرفية داخل جذر المشروع ونفّذ:
   ```bash
   base64 -d debug.keystore.base64 > debug.keystore
   ```
   *(أو أنشئ مفتاحاً جديداً بالأمر `keytool` عند الحاجة).*

2. **ضبط إصدار JDK داخل Code on the Go:**
   من إعدادات البرنامج اختر **JDK 17** أو **JDK 21** (`Settings → Build & Run → JDK Version`).

3. **إذا لم يتوفر SDK 37 على هاتفك:**
   افتح `app/build.gradle.kts` وعدّل هذين السطرين مؤقتاً إلى الإصدار المثبت لديك (مثل `36` أو `35`):
   ```kotlin
   compileSdk = 36
   targetSdk = 36
   ```

4. **نصيحة لتسريع البناء وتقليل حجم الـ APK على الهاتف:**
   مكتبة `libvlc-all` تتضمن ملفات لجميع معماريات المعالجات. إن أردت بناءً أسرع وحجماً أصغر على هاتفك فقط، أضف داخل `defaultConfig` في `app/build.gradle.kts`:
   ```kotlin
   ndk {
     abiFilters += "arm64-v8a"
   }
   ```

## التوافق المعتمد
- **Gradle Wrapper:** `9.3.1`
- **AGP:** `9.1.1`
- **Kotlin:** `2.4.21` (ترجمة `in-process`)
- **Compose BOM:** `2026.06.01`
- **LibVLC:** `3.7.8` | **Media3:** `1.11.1` | **Coil + SVG:** `2.7.0`
