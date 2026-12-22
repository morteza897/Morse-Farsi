# راه‌اندازی محیط توسعه Morse Farsi

این پروژه با زنجیره ابزار زیر تنظیم شده است. نسخه‌ها را بدون هماهنگ‌کردن سایر اجزا به‌صورت جداگانه تغییر ندهید.

| جزء | نسخه تنظیم‌شده |
|---|---:|
| Android Gradle Plugin (AGP) | 8.7.3 |
| Gradle | 8.9 |
| Kotlin Android Gradle Plugin | 2.0.21 |
| JDK موردنیاز | 17 |
| Android compile SDK | 35 |
| Android build tools | 35.0.0 |
| حداقل Android SDK | 23 |
| Android target SDK | 35 |

## آماده‌سازی Android Studio

1. نسخه‌ای از Android Studio نصب کنید که از AGP 8.7.3 پشتیبانی کند (Android Studio Ladybug 2024.2.1 یا جدیدترِ سازگار).
2. پروژه را از مخزن GitHub باز کنید.
3. از مسیر **Settings > Build, Execution, Deployment > Build Tools > Gradle** مقدار **Gradle JDK** را روی JDK 17 قرار دهید. در صورت وجود، Embedded JDK نسخه 17 انتخاب مناسبی است.
4. Android SDK Platform 35 و Android SDK Build-Tools 35.0.0 را از SDK Manager نصب کنید.
5. اجازه دهید Gradle Sync انجام شود. تنظیم نسخه پلاگین‌ها در فایل‌های Gradle پروژه قرار دارد؛ نسخه‌های AGP و Kotlin را در Android Studio به‌صورت دستی و جداگانه override نکنید.
6. در صورت نیاز به اجرای بررسی محلی کامپایل، از ترمینال ریشه پروژه اجرا کنید:

   `gradle :app:compileDebugKotlin :app:compileDebugJavaWithJavac`

## محل تنظیمات در مخزن

- `build.gradle.kts`: نسخه‌های AGP و Kotlin
- `app/build.gradle.kts`: SDKها، هدف Java/Kotlin 17 و وابستگی‌های اپ
- `gradle.properties`: تنظیمات عمومی Gradle و AndroidX
- `.github/workflows/android-build.yml`: نسخه Gradle و JDK در CI

## سیاست ساخت خروجی

در این مرحله APK تولید نمی‌شود. CI فقط taskهای کامپایل Kotlin و Java را اجرا می‌کند. ساخت APK برای مرحله پایانی پروژه نگه داشته شده است.
