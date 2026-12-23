# آماده‌سازی ترجمه آفلاین

پروژه از Foxlet 0.5.0 (موتور Bergamot/Mozilla) و مدل جهت فارسی به انگلیسی Mozilla استفاده می‌کند.

برای ساخت محلی، در ریشه مخزن اجرا کنید:

```bash
bash scripts/prepare-offline-translation.sh
```

این اسکریپت AAR موتور و سه فایل مدل را با SHA-256 ثابت بررسی و در مسیرهای build-only قرار می‌دهد. GitHub Actions همین اسکریپت را پیش از کامپایل اجرا می‌کند. فایل‌ها در مخزن commit نمی‌شوند، اما در APK نهایی به‌عنوان assets قرار می‌گیرند؛ بنابراین کاربر نهایی برای ترجمه به اینترنت نیاز ندارد.

مدل:
- pair: `fa → en`
- model version: `1.0`
- model: 17,141,051 bytes
- lexical shortlist: 3,896,420 bytes
- SentencePiece vocabulary: 843,153 bytes
- model license: Mozilla Public License 2.0

موتور:
- Foxlet Translate 0.5.0 / Bergamot
- AAR: حدود 2.81 MB
- min Android: API 28 (Android 9)
- ABI: arm64-v8a

در دستگاه‌های دارای RAM دو گیگابایت، مصرف حافظه و زمان ترجمه باید روی سخت‌افزار واقعی آزمایش شود. در این پروژه برای کاهش فشار حافظه، یک thread و آزادسازی مدل پس از هر درخواست تنظیم شده است.
