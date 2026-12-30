<p align="center"><img src="docs/images/logo.svg" width="112" alt="LinkSweeper"></p>

<h1 align="center">LinkSweeper</h1>

<p align="center"><a href="README.md">English</a> | <a href="README.zh-CN.md">简体中文</a> | <a href="README.zh-Hant.md">繁體中文</a> | <a href="README.es.md">Español</a> | <a href="README.hi.md">हिन्दी</a> | <a href="README.ar.md">العربية</a> | <a href="README.ru.md">Русский</a> | <a href="README.ja.md">日本語</a> | <a href="README.vi.md">Tiếng Việt</a> | <a href="README.ko.md">한국어</a> | فارسی | <a href="README.my.md">မြန်မာ</a> | <a href="README.ku.md">Kurdî (Kurmancî)</a> | <a href="README.ug.md">ئۇيغۇرچە</a> | <a href="README.bo.md">བོད་ཡིག</a></p>

<p align="center">
  <a href="#نیازمندی-ها"><img src="docs/images/badge-android.svg" alt="Android 12 یا بالاتر"></a>
  <a href="LICENSE"><img src="docs/images/badge-license.svg" alt="مجوز: GPL-3.0"></a>
  <a href="#سیستم-های-پشتیبانی-شده"><img src="docs/images/badge-status.svg" alt="وضعیت: بتا"></a>
  <a href="#حریم-خصوصی"><img src="docs/images/badge-tracking.svg" alt="تبلیغات و آمارگیری: ندارد"></a>
  <img src="docs/images/badge-languages.svg" alt="زبان‌ها: 7">
</p>

<p align="center">
  <a href="https://github.com/vespernox898/LinkSweeper/releases"><img src="https://img.shields.io/github/v/release/vespernox898/LinkSweeper?style=flat&labelColor=3a3f47&include_prereleases&label=version&color=2b7a3d" alt="آخرین نسخه"></a>
  <a href="https://github.com/vespernox898/LinkSweeper/releases"><img src="https://img.shields.io/github/downloads/vespernox898/LinkSweeper/total?style=flat&labelColor=3a3f47&color=1f66c1" alt="دانلودها"></a>
  <a href="https://github.com/vespernox898/LinkSweeper"><img src="https://img.shields.io/github/stars/vespernox898/LinkSweeper?style=flat&labelColor=3a3f47&color=b45309" alt="ستاره‌ها"></a>
</p>

<div dir="rtl">

*این متن با هوش مصنوعی ترجمه شده و فارسی‌زبانی آن را بازبینی نکرده است. از اصلاحات استقبال می‌کنیم.*

**LinkSweeper هنگام کپی کردن لینک بررسی می‌کند که آیا اطلاعات ردیابی در آن هست یا نه. با یک لمس، لینک پاک جای آن را می‌گیرد.** رایگان و متن‌باز است و بررسی روی گوشی شما انجام می‌شود.

**مهم:** این برنامه فقط پارامترهای ردیابی را از لینک‌ها حذف می‌کند. هویت یا نشانی IP شما را پنهان نمی‌کند و راهی برای دور زدن فیلترینگ نیست.

بسیاری از برنامه‌ها به لینک‌های اشتراکی شناسه‌ای اضافه می‌کنند که با آن می‌توان فهمید چه کسی لینک را فرستاده و چه کسی آن را باز کرده است. وقتی چنین لینکی را کپی کنید، کارتی در بالای صفحه نشان می‌دهد چه پارامترهایی پیدا شده و احتمالاً برای چیست. تصمیم با شماست.

</div>

```
Before  https://www.youtube.com/watch?v=aaaaaaaaaaa&si=example&utm_source=example&feature=shared
After   https://www.youtube.com/watch?v=aaaaaaaaaaa
```

<div dir="rtl">

<p>
  <img src="docs/images/popup.png" width="30%" alt="کارتی که پس از کپی لینک ظاهر می‌شود">
  <img src="docs/images/stats.png" width="30%" alt="آمار">
  <img src="docs/images/styles.png" width="30%" alt="سبک‌ها">
</p>

<img src="docs/images/glass-follow.gif" width="75%" alt="نوار شیشه‌ای">

**تازه در 0.2.0:** لینک پاک را از روی کارت یا تاریخچه به کد QR تبدیل کنید تا دیگران آن را اسکن کنند. کد روی گوشی شما ساخته می‌شود و می‌توانید آن را ذخیره یا هم‌رسانی کنید.

<img src="docs/images/qr.png" width="75%" alt="لینک پاک به شکل کد QR">

## امکانات

- **هنگام کپی کار می‌کند.** مثل همیشه کپی کنید؛ کارت خودش ظاهر می‌شود.
- **مزاحم نمی‌شود.** اگر لینکی نباشد یا چیزی برای حذف نباشد، چیزی نمایش داده نمی‌شود، مگر آن‌که نشانی خطرناک به نظر برسد یا کد اشتراک‌گذاری خوانده نشود.
- **پیش از تغییر توضیح می‌دهد.** کلیپ‌بورد فقط با لمس دکمه تغییر می‌کند. می‌توانید برای سرویس‌های دلخواه، پاک‌سازی بدون پرسش را روشن کنید و آن را بی‌درنگ برگردانید.
- **لینک را در میان متن هم پیدا می‌کند.**
- **همه چیز روی گوشی می‌ماند.** متن کپی‌شده جایی فرستاده نمی‌شود. تبلیغات، حساب کاربری و آمارگیری وجود ندارد.

برای 32 سرویس قانون اختصاصی وجود دارد و بیش از 150 سایت دیگر با قوانین [ClearURLs](https://github.com/ClearURLs/Rules) پوشش داده می‌شوند. [فهرست کامل (انگلیسی)](docs/PLATFORMS.md)

**محدودیت‌ها:** هیچ مجموعه قانونی همه ردیاب‌ها را پیدا نمی‌کند و ممکن است برخی لینک‌ها بدون پارامترهایشان باز نشوند.

## سیستم های پشتیبانی شده

| سیستم | وضعیت | دانلود |
| --- | --- | --- |
| Android 12 یا بالاتر | پشتیبانی می‌شود (بتا) | APK در [Releases](https://github.com/vespernox898/LinkSweeper/releases) |
| LineageOS بر پایه Android 12 یا بالاتر | پشتیبانی می‌شود (بتا) | همان APK |
| Windows | در برنامه، هنوز در دسترس نیست | ندارد |
| iPhone و iPad | در برنامه، هنوز در دسترس نیست | ندارد |
| HarmonyOS | در برنامه، هنوز پشتیبانی نمی‌شود | ندارد |

اگر چیزی کار نکرد، لطفاً یک issue باز کنید.

## نیازمندی ها

- Android 12 یا بالاتر.
- [Shizuku](https://shizuku.rikka.app/) یا سرویسی سازگار، چون Android به برنامه‌های معمولی اجازه نمی‌دهد کلیپ‌بورد را در پس‌زمینه بخوانند. Shizuku رایگان است و به root نیاز ندارد، اما معمولاً پس از هر بار روشن شدن دوباره گوشی باید آن را از نو اجرا کرد. اگر گوشی از قبل root شده باشد، می‌توان از root استفاده کرد.
- رضایت شما در اولین اجرا و مجوز نمایش روی برنامه‌های دیگر.

رابط برنامه هنوز فارسی ندارد؛ می‌توانید از انگلیسی استفاده کنید.

## حریم خصوصی

برنامه فقط وقتی به اینترنت وصل می‌شود که دکمه‌ای را لمس کنید یا زمان به‌روزرسانی قوانینی که خودتان روشن کرده‌اید برسد. همه نشانی‌ها در [نسخه انگلیسی](README.md#privacy) آمده است.

ممکن است Android پس از کپی اعلام کند که متنی در «Shell» جای‌گذاری شده است. این LinkSweeper است که وجود لینک را بررسی می‌کند.

[شرح همه امکانات (انگلیسی)](docs/FEATURES.md)

## نصب و بررسی

برنامه را فقط از همین مخزن نصب کنید و امضا را با `apksigner verify --print-certs` بررسی کنید. SHA-256 گواهی اصلی:

</div>

```
f061a8320dbebfbdb7d85bb310b8006aee6ec3f76ffbf768ff0621298bf6ff1e
```

<div dir="rtl">

این نرم‌افزار همان‌گونه که هست و بدون هیچ ضمانتی ارائه می‌شود: [DISCLAIMER.md](DISCLAIMER.md). مجوز: GPL-3.0-only، [LICENSE](LICENSE).

</div>
