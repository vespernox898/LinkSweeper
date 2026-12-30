<p align="center"><img src="docs/images/logo.svg" width="112" alt="LinkSweeper"></p>

<h1 align="center">LinkSweeper</h1>

<p align="center"><a href="README.md">English</a> | <a href="README.zh-CN.md">简体中文</a> | <a href="README.zh-Hant.md">繁體中文</a> | <a href="README.es.md">Español</a> | हिन्दी | <a href="README.ar.md">العربية</a> | <a href="README.ru.md">Русский</a> | <a href="README.ja.md">日本語</a> | <a href="README.vi.md">Tiếng Việt</a> | <a href="README.ko.md">한국어</a> | <a href="README.fa.md">فارسی</a> | <a href="README.my.md">မြန်မာ</a> | <a href="README.ku.md">Kurdî (Kurmancî)</a> | <a href="README.ug.md">ئۇيغۇرچە</a> | <a href="README.bo.md">བོད་ཡིག</a></p>

<p align="center">
  <a href="#ज़रूरतें"><img src="docs/images/badge-android.svg" alt="Android 12 या नया"></a>
  <a href="LICENSE"><img src="docs/images/badge-license.svg" alt="लाइसेंस: GPL-3.0"></a>
  <a href="#समर्थित-सिस्टम"><img src="docs/images/badge-status.svg" alt="स्थिति: बीटा"></a>
  <a href="#गोपनीयता"><img src="docs/images/badge-tracking.svg" alt="विज्ञापन और एनालिटिक्स: नहीं"></a>
  <img src="docs/images/badge-languages.svg" alt="भाषाएँ: 7">
</p>

<p align="center">
  <a href="https://github.com/vespernox898/LinkSweeper/releases"><img src="https://img.shields.io/github/v/release/vespernox898/LinkSweeper?style=flat&labelColor=3a3f47&include_prereleases&label=version&color=2b7a3d" alt="नवीनतम संस्करण"></a>
  <a href="https://github.com/vespernox898/LinkSweeper/releases"><img src="https://img.shields.io/github/downloads/vespernox898/LinkSweeper/total?style=flat&labelColor=3a3f47&color=1f66c1" alt="डाउनलोड"></a>
  <a href="https://github.com/vespernox898/LinkSweeper"><img src="https://img.shields.io/github/stars/vespernox898/LinkSweeper?style=flat&labelColor=3a3f47&color=b45309" alt="स्टार"></a>
</p>

*यह लेख AI से अनुवादित है और किसी मूल हिंदी भाषी ने इसकी जाँच नहीं की है। सुधारों का स्वागत है।*

**जब आप कोई लिंक कॉपी करते हैं, LinkSweeper जाँचता है कि उसमें ट्रैकिंग की जानकारी है या नहीं। एक टैप से उसकी जगह साफ़ लिंक आ जाता है।** मुफ़्त और ओपन सोर्स, और जाँच आपके फ़ोन पर ही होती है।

**ध्यान दें:** यह ऐप केवल लिंक से ट्रैकिंग पैरामीटर हटाता है। यह आपकी पहचान या IP पता नहीं छिपाता और ब्लॉक की गई वेबसाइटें नहीं खोलता।

कई ऐप शेयर किए गए लिंक में एक पहचान संख्या जोड़ देते हैं। इससे प्लेटफ़ॉर्म जान सकता है कि लिंक किसने भेजा और किसने खोला। ऐसा लिंक कॉपी करने पर स्क्रीन के ऊपर एक कार्ड दिखता है, जिसमें मिले हुए पैरामीटर और उनका संभावित काम लिखा होता है। लिंक बदलना है या नहीं, यह आप तय करते हैं।

```
पहले    https://www.youtube.com/watch?v=aaaaaaaaaaa&si=example&utm_source=example&feature=shared
बाद में  https://www.youtube.com/watch?v=aaaaaaaaaaa
```

<p>
  <img src="docs/images/popup.png" width="30%" alt="लिंक कॉपी करने के बाद दिखने वाला कार्ड">
  <img src="docs/images/stats.png" width="30%" alt="दिन, प्रकार और प्लेटफ़ॉर्म के अनुसार आँकड़े">
  <img src="docs/images/styles.png" width="30%" alt="उपलब्ध शैलियाँ">
</p>

<img src="docs/images/glass-follow.gif" width="75%" alt="लिक्विड ग्लास बार पर बूँद को खींचना">

**0.2.0 में नया:** साफ़ लिंक को QR कोड में बदलें, ताकि कोई और उसे स्कैन कर सके। यह विकल्प कार्ड और इतिहास में मिलता है। कोड आपके फ़ोन पर ही बनता है और उसे सहेजा या शेयर किया जा सकता है।

<img src="docs/images/qr.png" width="75%" alt="साफ़ लिंक का QR कोड">

## सुविधाएँ

- **कॉपी करते ही काम करता है।** हमेशा की तरह कॉपी करें, कार्ड अपने आप दिखेगा।
- **बेवजह परेशान नहीं करता।** लिंक न हो या हटाने लायक कुछ न हो, तो कुछ नहीं दिखता। केवल तब सूचना मिलती है जब पता ख़तरनाक लगे या शेयर कोड पढ़ा न जा सके।
- **बदलने से पहले बताता है।** क्लिपबोर्ड तभी बदलता है जब आप बटन दबाते हैं। चुने हुए प्लेटफ़ॉर्म के लिंक बिना पूछे भी साफ़ किए जा सकते हैं, और इसे तुरंत वापस लिया जा सकता है।
- **संदेश के बीच में मौजूद लिंक भी ढूँढ लेता है**, भले ही उसमें `https://` न हो।
- **सब कुछ फ़ोन पर ही रहता है।** कॉपी किया गया टेक्स्ट कहीं नहीं भेजा जाता। कोई विज्ञापन, खाता या एनालिटिक्स नहीं है।

32 प्लेटफ़ॉर्म के लिए अपने नियम हैं, जिनमें YouTube, Instagram, X, Reddit और Amazon शामिल हैं। 150 से अधिक अन्य साइटों के लिए [ClearURLs](https://github.com/ClearURLs/Rules) के नियम इस्तेमाल होते हैं। [पूरी सूची (अंग्रेज़ी)](docs/PLATFORMS.md)

**सीमाएँ:** कोई भी नियम हर तरह की ट्रैकिंग नहीं पकड़ सकता, और कुछ लिंक पैरामीटर हटाने के बाद शायद न खुलें।

## समर्थित सिस्टम

| सिस्टम | स्थिति | डाउनलोड |
| --- | --- | --- |
| Android 12 या नया | समर्थित (बीटा) | [Releases](https://github.com/vespernox898/LinkSweeper/releases) में APK |
| Android 12 या नए पर आधारित LineageOS | समर्थित (बीटा) | वही APK |
| Windows | योजना में है, अभी उपलब्ध नहीं | नहीं |
| iPhone और iPad | योजना में है, अभी उपलब्ध नहीं | नहीं |
| HarmonyOS | योजना में है, अभी समर्थित नहीं | नहीं |

अगर कुछ काम न करे, तो कृपया issue खोलें।

## ज़रूरतें

- Android 12 या नया।
- [Shizuku](https://shizuku.rikka.app/) या कोई संगत सेवा, क्योंकि Android सामान्य ऐप्स को बैकग्राउंड में क्लिपबोर्ड पढ़ने नहीं देता। Shizuku मुफ़्त है और इसके लिए root ज़रूरी नहीं, लेकिन फ़ोन रीस्टार्ट होने के बाद इसे आम तौर पर फिर से चालू करना पड़ता है। अगर फ़ोन में पहले से root है, तो उसका इस्तेमाल किया जा सकता है।
- पहली बार खोलने पर आपकी सहमति और दूसरे ऐप्स के ऊपर दिखने की अनुमति।

ऐप में अभी हिंदी नहीं है, आप अंग्रेज़ी का इस्तेमाल कर सकते हैं।

## गोपनीयता

ऐप इंटरनेट से तभी जुड़ता है जब आप कोई बटन दबाते हैं, या जब आपके चालू किए हुए नियम अपडेट का समय आता है। सभी पते [अंग्रेज़ी संस्करण](README.md#privacy) में दिए गए हैं।

कॉपी करने के बाद Android बता सकता है कि “Shell” में कुछ पेस्ट हुआ है। यह LinkSweeper है, जो देख रहा है कि उसमें कोई लिंक है या नहीं।

[सभी सुविधाओं का विवरण (अंग्रेज़ी)](docs/FEATURES.md)

## इंस्टॉल और जाँच

ऐप केवल इसी रिपॉज़िटरी से इंस्टॉल करें और `apksigner verify --print-certs` से हस्ताक्षर जाँचें। असली सर्टिफ़िकेट का SHA-256:

```
f061a8320dbebfbdb7d85bb310b8006aee6ec3f76ffbf768ff0621298bf6ff1e
```

यह सॉफ़्टवेयर जैसा है वैसा ही, बिना किसी वारंटी के दिया जाता है: [DISCLAIMER.md](DISCLAIMER.md)। लाइसेंस: GPL-3.0-only, [LICENSE](LICENSE)।
