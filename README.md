# ClearFrame for Android

[Завантажити APK 1.0 · Download APK](https://github.com/famous37/clearframe-android/raw/main/downloads/ClearFrame-1.0.apk)

**Android 10+ · Українська / English · JPEG, PNG, WebP · 32 MB per file**

## Українською

ClearFrame створює очищені копії фотографій без повторного стиснення. Застосунок працює на пристрої, не запитує доступу до інтернету й не містить реклами.

1. Натисніть **Вибрати й очистити** або відкрийте фото через **Поділитися → ClearFrame**.
2. Виберіть одне чи кілька зображень. Копії з’являться в папці **Pictures/ClearFrame**.
3. Перевірте копії перед надсиланням. Ориґінали залишаються без змін.

Застосунок видаляє поширені блоки EXIF, XMP, GPS та C2PA. Зберігає колірні профілі та орієнтацію JPEG. Перевіряйте поворот PNG і WebP. Написи, обличчя та інші дані в самих пікселях залишаються видимими. Додаткові дані HDR і рухомих фото можуть втрачатися.

## English

ClearFrame saves copies without recompressing the image. Select photos in the app or use **Share → ClearFrame**. Find the results in **Pictures/ClearFrame**. Originals stay unchanged. Processing is local, with no ads or internet permission.

The app removes common metadata blocks including EXIF location data, XMP and C2PA credentials. It preserves color profiles and JPEG orientation. Check PNG and WebP rotation. Visible text and faces remain. Auxiliary HDR and motion data may be lost. Metadata removal does not guarantee anonymity or change how a platform labels an image.

## Build

Use Bash, JDK 17, zip, Android SDK Platform 35 and Build Tools 35.0.0. Set ANDROID_HOME to your SDK directory. Run `bash build.sh` for build/unsigned.apk. To sign with your own key, run `KEYSTORE=/path/to/key.jks bash build.sh`. A differently signed build cannot update an existing installation.

## Version 1.0

The APK signature was verified. Decoded pixels matched before and after processing on 4K JPEG, PNG and WebP samples and an animated WebP sample. Android device testing is pending.

SHA-256 · ClearFrame-1.0.apk

`58bce853ccd7e8c6c38d4bb2f8d1f9a734394321ca70c829c3aba14e63dd9346`
