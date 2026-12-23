<div align="center">
  <img src="docs/icon.svg" width="88" height="88" alt="ClearFrame">
  <h1>ClearFrame</h1>
  <p><strong>Захист приватности перед публікацією в соцмережах</strong><br>
  Remove metadata from photos, videos and PDFs before sharing.</p>
  <p><strong><a href="https://play.google.com/store/apps/details?id=ua.clearframe.local">Google Play</a></strong>　·　<strong><a href="https://famous37.github.io/clearframe-android/">Вебверсія · Web app</a></strong>　·　<strong><a href="https://github.com/famous37/clearframe-android/releases/latest">Android APK</a></strong></p>
  <p>Android 10+　·　Українська / English　·　Без реклами та реєстрації</p>
</div>

---

## Що може розповісти ваш файл?

Навіть якщо на фото немає адреси, у файлі можуть залишитися точні координати місця зйомки. Фотографії, відео й документи також можуть містити дату створення, модель пристрою, ім’я автора та назву редактора.

**ClearFrame** показує знайдені метадані й створює очищену копію на вашому пристрої. Оригінал залишається без змін.

### Як скористатися

1. **Виберіть файли.** Перегляньте фото й відкрийте звіт про знайдені дані.
2. **Оберіть режим.** Поглиблений видаляє всі підтримувані групи метаданих. У вибірковому ви самі визначаєте, що прибрати.
3. **Збережіть копії.** Порівняйте звіти до й після очищення. Перевірте вигляд файлу перед надсиланням.

На Android можна почати з галереї через **Поділитися → ClearFrame**. На iPhone, iPad або комп’ютері відкрийте [вебверсію](https://famous37.github.io/clearframe-android/) і завантажте потрібні копії перед очищенням історії.

### Які дані можна прибрати

| Файли | Підтримувані дані та обмеження |
| --- | --- |
| JPEG, PNG, WebP | EXIF, GPS, XMP, IPTC, коментарі та відомості про походження C2PA/JUMBF залежно від формату. У JPEG може зберігатися орієнтація кадру. |
| HEIC | EXIF і XMP у підтримуваних структурах файлу. |
| MP4 | Дати й поширені теги. Окремі доріжки, субтитри й телеметрія можуть містити додаткові дані. |
| PDF | Властивості документа та XMP каталогу. Анотації, вкладення й текст сторінок залишаються. |

**Важливо.** Обличчя, написи й водяні знаки залишаються видимими. Видалення метаданих може порушити чинність цифрових свідоцтв. Згадки про ШІ у звіті не доводять походження файлу, а очищення не гарантує анонімности чи відсутности позначок у соцмережах.

### Приватність і оновлення

- **[Google Play](https://play.google.com/store/apps/details?id=ua.clearframe.local)** — автономна версія без дозволу на інтернет. Оновлення через магазин.
- **[GitHub APK](https://github.com/famous37/clearframe-android/releases/latest)** — ручна перевірка оновлень або сповіщення про нові випуски через GitHub.
- **[Браузер](https://famous37.github.io/clearframe-android/)** — файли обробляються локально у вкладці. Після очищення історії збережені на пристрої копії залишаються.

[Політика конфіденційности Google Play](https://famous37.github.io/clearframe-android/privacy.html) · [Повідомити про помилку](https://github.com/famous37/clearframe-android/issues)

## English

ClearFrame helps you check what a file reveals before posting it online. Inspect a single photo or a batch, remove supported metadata and compare the results. Your files stay on your device. Originals are preserved.

Choose **Deep** to remove all supported metadata groups or **Custom** to select individual categories. Save the cleaned copies and check the visible content before sharing. On Android, use **Share → ClearFrame** directly from your gallery.

The [Google Play edition](https://play.google.com/store/apps/details?id=ua.clearframe.local) works offline and updates through the store. The [GitHub APK](https://github.com/famous37/clearframe-android/releases/latest) offers optional update checks through GitHub. On iPhone, iPad and desktop, use the [web app](https://famous37.github.io/clearframe-android/) and download your copies before clearing history.

<details>
<summary>Supported formats and limitations</summary>

| Format | Scope and limitations |
| --- | --- |
| JPEG, PNG, WebP | No fixed image size cap. Android uses buffered file operations. Compressed image data is copied. JPEG orientation may remain as minimal EXIF. Check rotation. Motion Photos and MPF are skipped. |
| HEIC | Standard single-extent EXIF and XMP data in mdat. Unsupported layouts are skipped. |
| MP4 | Common user metadata containers and timestamps. Individual tracks, subtitles and embedded telemetry may contain other information. |
| PDF | Document properties and catalog XMP. Signed and encrypted PDFs are skipped. Page annotations, attachments and visible content remain. |

Categories act on complete blocks. Location may occur in several groups. AI keyword matching covers selected metadata only. It does not authenticate provenance or predict platform labels. Keep originals. This is not a complete anonymization tool.

Image size depends on available memory and storage. The browser limits PDFs to 100 MB and uses [pdf-lib 1.17.1](docs/pdf-lib-LICENSE.md).

</details>

<details>
<summary>Build and verify the GitHub APK</summary>

Linux, Bash, JDK 17, curl, unzip, zip, Android SDK Platform 35 and Build Tools 35.0.0. Export ANDROID_HOME and run `bash build.sh`. Use `KEYSTORE=/path/to/key.jks bash build.sh` to sign a personal build. A different signing key cannot update the distributed APK.

Includes [PdfBox-Android 2.0.27.0](https://github.com/TomRoush/PdfBox-Android) by Tom Roush, based on Apache PDFBox, under the [Apache License 2.0](licenses/Apache-2.0.txt). The build downloads the pinned AAR from Maven Central and checks its digest.

- Application ID — `ua.clearframe.local`, version code 6
- APK SHA-256 — `2628db968057fe7cd8d586c16e619d5773f6256c5040baff7608c2388529f71b`
- Signing certificate SHA-256 — `9ac2b9ce4f7afac36c952adf7cf2ce832ed6a62e889b2c0fccd6759a90df30bc`

</details>

---

**Василь Шлемко · Vasyl Shlemko**　·　[Privacy policy](https://famous37.github.io/clearframe-android/privacy.html#en)　·　[Report an issue](https://github.com/famous37/clearframe-android/issues)
