# ClearFrame 1.2.0

[Завантажити APK · Download APK](https://github.com/famous37/clearframe-android/releases/download/v1.2.0/ClearFrame-1.2.0.apk) · [Releases](https://github.com/famous37/clearframe-android/releases)

[Вебверсія · Web app](https://famous37.github.io/clearframe-android/) · **Dr. Vasyl Shlemko, MD, MMed**

**Android 10+ · Українська / English · Offline · No ads**

## Українською

Угорі можна змінити мову й відкрити довідку ⓘ. Поглиблене очищення охоплює всі підтримувані групи та перевіряє результат. У вибірковому режимі вкажіть потрібні групи.

Виберіть файли, перегляньте знайдені метадані й позначте групи для видалення. Натисніть **Очистити й зберегти копії**. Порівняйте звіти до й після обробки. Копії зберігаються в підпапці ClearFrame у Pictures, Movies або Download.

Для швидкого очищення увімкніть відповідний перемикач і виберіть **Поділитися → ClearFrame** у галереї. Застосунок створить копії й відкриє системне меню надсилання. Одержувача обираєте ви.

Згадки про генератори ШІ в метаданих є підказками. C2PA може походити й від камери. ClearFrame не перевіряє достовірність таких записів. Видалення метаданих може порушити чинність цифрових свідоцтв. Написи та обличчя у файлі залишаються видимими.

**Оновлення** — відкрийте «Оновлення на GitHub» і встановіть APK поверх попередньої версії. Застосунок не має дозволу на інтернет. Браузер відкривається окремо.

## English

Choose files to inspect recognized metadata. Select categories, save clean copies and compare before and after. Optional Quick clean accepts shared files and opens the Android share sheet after saving. Originals stay intact. The app has no internet permission. Updates open GitHub Releases in your browser for manual installation.

| Format | Scope and limitations |
| --- | --- |
| JPEG, PNG, WebP | Up to 32 MB per file, lower on low-memory devices. Compressed image data is copied. JPEG orientation may remain as minimal EXIF. Check rotation. Motion Photos and MPF are skipped. |
| HEIC | Standard single-extent EXIF and XMP data in mdat. Unsupported layouts are skipped. |
| MP4 | Common user metadata containers and timestamps. Individual tracks, subtitles and embedded telemetry may contain other information. |
| PDF | Document properties and catalog XMP. Signed and encrypted PDFs are skipped. Page annotations, attachments and visible content remain. |

Categories act on complete blocks. Location may occur in several groups. AI keyword matching covers selected metadata only. It does not authenticate provenance or predict platform labels. Keep originals. This is not a complete anonymization tool.

## Browser

Open the web app in a modern browser. Switch UA/EN in the header. Deep mode checks compressed PNG text, residual metadata and generator references. Use Custom for individual categories. Processing stays in the browser. Download each output before clearing the list. Maximum 100 MB per file. The web version bundles [pdf-lib 1.17.1](docs/pdf-lib-LICENSE.md).

## Build and verification

Linux, Bash, JDK 17, curl, unzip, zip, Android SDK Platform 35 and Build Tools 35.0.0. Export ANDROID_HOME and run `bash build.sh`. Use `KEYSTORE=/path/to/key.jks bash build.sh` to sign a personal build. A different signing key cannot update the distributed APK.

Includes [PdfBox-Android 2.0.27.0](https://github.com/TomRoush/PdfBox-Android) by Tom Roush, based on Apache PDFBox, under the [Apache License 2.0](licenses/Apache-2.0.txt). The build downloads the pinned AAR from Maven Central and checks its digest.

- Application ID — `ua.clearframe.local`, version code 3
- APK SHA-256 — `7ea07a196a946d7e65242232ef4e06668432e2a81870438bbd5da5c7825e7d51`
- Signing certificate SHA-256 — `9ac2b9ce4f7afac36c952adf7cf2ce832ed6a62e889b2c0fccd6759a90df30bc`
- Stable channel. File processing, browser workflows and APK signature checked. Android device testing pending.
