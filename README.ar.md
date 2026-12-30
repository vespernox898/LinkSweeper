<p align="center"><img src="docs/images/logo.svg" width="112" alt="LinkSweeper"></p>

<h1 align="center">LinkSweeper</h1>

<p align="center"><a href="README.md">English</a> | <a href="README.zh-CN.md">简体中文</a> | <a href="README.zh-Hant.md">繁體中文</a> | <a href="README.es.md">Español</a> | <a href="README.hi.md">हिन्दी</a> | العربية | <a href="README.ru.md">Русский</a> | <a href="README.ja.md">日本語</a> | <a href="README.vi.md">Tiếng Việt</a> | <a href="README.ko.md">한국어</a> | <a href="README.fa.md">فارسی</a> | <a href="README.my.md">မြန်မာ</a> | <a href="README.ku.md">Kurdî (Kurmancî)</a> | <a href="README.ug.md">ئۇيغۇرچە</a> | <a href="README.bo.md">བོད་ཡིག</a></p>

<p align="center">
  <a href="#المتطلبات"><img src="docs/images/badge-android.svg" alt="Android 12 أو أحدث"></a>
  <a href="LICENSE"><img src="docs/images/badge-license.svg" alt="الترخيص: GPL-3.0"></a>
  <a href="#الأنظمة-المدعومة"><img src="docs/images/badge-status.svg" alt="الحالة: تجريبي"></a>
  <a href="#الخصوصية"><img src="docs/images/badge-tracking.svg" alt="الإعلانات والتحليلات: لا يوجد"></a>
  <img src="docs/images/badge-languages.svg" alt="اللغات: 7">
</p>

<p align="center">
  <a href="https://github.com/vespernox898/LinkSweeper/releases"><img src="https://img.shields.io/github/v/release/vespernox898/LinkSweeper?style=flat&labelColor=3a3f47&include_prereleases&label=version&color=2b7a3d" alt="أحدث إصدار"></a>
  <a href="https://github.com/vespernox898/LinkSweeper/releases"><img src="https://img.shields.io/github/downloads/vespernox898/LinkSweeper/total?style=flat&labelColor=3a3f47&color=1f66c1" alt="التنزيلات"></a>
  <a href="https://github.com/vespernox898/LinkSweeper"><img src="https://img.shields.io/github/stars/vespernox898/LinkSweeper?style=flat&labelColor=3a3f47&color=b45309" alt="النجوم"></a>
</p>

<div dir="rtl">

*تُرجم هذا النص بالذكاء الاصطناعي ولم يراجعه متحدث أصلي بالعربية. نرحب بالتصحيحات.*

**يفحص LinkSweeper الروابط عند نسخها بحثًا عن بيانات التتبع، وبلمسة واحدة يستبدلها برابط نظيف.** مجاني ومفتوح المصدر، ويتم الفحص على هاتفك.

**مهم:** يزيل هذا التطبيق معاملات التتبع من الروابط فقط. لا يخفي هويتك أو عنوان IP الخاص بك، ولا يتجاوز حجب المواقع.

تضيف تطبيقات كثيرة معرّفًا إلى الروابط التي تشاركها، ويمكن للمنصة أن تعرف به من أرسل الرابط ومن فتحه. عند نسخ رابط كهذا تظهر بطاقة أعلى الشاشة تعرض المعاملات التي عُثر عليها والغرض المحتمل من كل منها. القرار لك.

</div>

```
Before  https://www.youtube.com/watch?v=aaaaaaaaaaa&si=example&utm_source=example&feature=shared
After   https://www.youtube.com/watch?v=aaaaaaaaaaa
```

<div dir="rtl">

<p>
  <img src="docs/images/popup.png" width="30%" alt="البطاقة التي تظهر بعد نسخ رابط">
  <img src="docs/images/stats.png" width="30%" alt="الإحصاءات">
  <img src="docs/images/styles.png" width="30%" alt="الأنماط">
</p>

<img src="docs/images/glass-follow.gif" width="75%" alt="الشريط الزجاجي">

**جديد في 0.2.0:** حوّل الرابط النظيف إلى رمز QR من البطاقة أو من السجل ليمسحه شخص آخر. يُنشأ الرمز على هاتفك ويمكنك حفظه أو مشاركته.

<img src="docs/images/qr.png" width="75%" alt="رابط نظيف على شكل رمز QR">

## المزايا

- **يعمل أثناء النسخ.** انسخ كالمعتاد وستظهر البطاقة تلقائيًا.
- **لا يزعجك.** إذا لم يوجد رابط أو لم يوجد ما يُزال فلن يظهر شيء، إلا إذا بدا العنوان خطيرًا أو تعذرت قراءة رمز المشاركة.
- **يشرح قبل أن يغيّر.** لا تتغير الحافظة إلا عندما تلمس الزر. ويمكنك اختيار منصات تُنظَّف روابطها دون سؤال، مع إمكانية التراجع فورًا.
- **يجد الروابط داخل النص.**
- **كل شيء يبقى على هاتفك.** لا يُرسل النص المنسوخ إلى أي مكان، ولا توجد إعلانات أو حسابات أو تحليلات.

لدى 32 منصة قواعد خاصة بها، وتغطي قواعد [ClearURLs](https://github.com/ClearURLs/Rules) أكثر من 150 موقعًا آخر. [القائمة الكاملة (بالإنجليزية)](docs/PLATFORMS.md)

**ما لا يستطيع فعله:** لا توجد قواعد تكشف كل أنواع التتبع، وقد لا تُفتح بعض الروابط بعد إزالة معاملاتها.

## الأنظمة المدعومة

| النظام | الحالة | التنزيل |
| --- | --- | --- |
| Android 12 أو أحدث | مدعوم (تجريبي) | ملف APK من [Releases](https://github.com/vespernox898/LinkSweeper/releases) |
| LineageOS المبني على Android 12 أو أحدث | مدعوم (تجريبي) | ملف APK نفسه |
| Windows | مخطط له، غير متوفر بعد | لا يوجد |
| iPhone وiPad | مخطط له، غير متوفر بعد | لا يوجد |
| HarmonyOS | مخطط له، غير مدعوم بعد | لا يوجد |

إذا لم يعمل شيء ما، فافتح issue من فضلك.

## المتطلبات

- Android 12 أو أحدث.
- [Shizuku](https://shizuku.rikka.app/) أو خدمة متوافقة، لأن Android لا يسمح للتطبيقات العادية بقراءة الحافظة في الخلفية. Shizuku مجاني ولا يحتاج إلى root، لكن يجب عادةً تشغيله من جديد بعد إعادة تشغيل الهاتف. وإذا كان الهاتف يملك صلاحية root مسبقًا فيمكن استخدامها بدلًا منه.
- موافقتك عند التشغيل الأول، وإذن العرض فوق التطبيقات الأخرى.

واجهة التطبيق غير متوفرة بالعربية بعد، ويمكنك استخدام الإنجليزية.

## الخصوصية

لا يتصل التطبيق بالإنترنت إلا عندما تلمس زرًا، أو في موعد تحديث القواعد الذي فعّلته بنفسك. جميع العناوين مذكورة في [النسخة الإنجليزية](README.md#privacy).

بعد النسخ قد يخبرك Android بأن نصًا قد لُصق في «Shell». هذا هو LinkSweeper وهو يتحقق من وجود رابط.

[شرح جميع المزايا (بالإنجليزية)](docs/FEATURES.md)

## التثبيت والتحقق

ثبّت التطبيق من هذا المستودع فقط، وتحقق من التوقيع بالأمر `apksigner verify --print-certs`. بصمة SHA-256 للشهادة الأصلية:

</div>

```
f061a8320dbebfbdb7d85bb310b8006aee6ec3f76ffbf768ff0621298bf6ff1e
```

<div dir="rtl">

يُقدَّم البرنامج كما هو دون أي ضمان: [DISCLAIMER.md](DISCLAIMER.md). الترخيص: GPL-3.0-only، [LICENSE](LICENSE).

</div>
