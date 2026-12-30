<p align="center"><img src="docs/images/logo.svg" width="112" alt="LinkSweeper"></p>

<h1 align="center">LinkSweeper</h1>

<p align="center"><a href="README.md">English</a> | <a href="README.zh-CN.md">简体中文</a> | <a href="README.zh-Hant.md">繁體中文</a> | <a href="README.es.md">Español</a> | <a href="README.hi.md">हिन्दी</a> | <a href="README.ar.md">العربية</a> | <a href="README.ru.md">Русский</a> | <a href="README.ja.md">日本語</a> | <a href="README.vi.md">Tiếng Việt</a> | 한국어 | <a href="README.fa.md">فارسی</a> | <a href="README.my.md">မြန်မာ</a> | <a href="README.ku.md">Kurdî (Kurmancî)</a> | <a href="README.ug.md">ئۇيغۇرچە</a> | <a href="README.bo.md">བོད་ཡིག</a></p>

<p align="center">
  <a href="#필요한-것"><img src="docs/images/badge-android.svg" alt="Android 12 이상"></a>
  <a href="LICENSE"><img src="docs/images/badge-license.svg" alt="라이선스: GPL-3.0"></a>
  <a href="#지원-시스템"><img src="docs/images/badge-status.svg" alt="상태: 베타"></a>
  <a href="#개인정보"><img src="docs/images/badge-tracking.svg" alt="광고와 분석: 없음"></a>
  <img src="docs/images/badge-languages.svg" alt="언어: 7개">
</p>

<p align="center">
  <a href="https://github.com/vespernox898/LinkSweeper/releases"><img src="https://img.shields.io/github/v/release/vespernox898/LinkSweeper?style=flat&labelColor=3a3f47&include_prereleases&label=version&color=2b7a3d" alt="최신 버전"></a>
  <a href="https://github.com/vespernox898/LinkSweeper/releases"><img src="https://img.shields.io/github/downloads/vespernox898/LinkSweeper/total?style=flat&labelColor=3a3f47&color=1f66c1" alt="다운로드 수"></a>
  <a href="https://github.com/vespernox898/LinkSweeper"><img src="https://img.shields.io/github/stars/vespernox898/LinkSweeper?style=flat&labelColor=3a3f47&color=b45309" alt="스타"></a>
</p>

*이 글은 기계 번역이며 원어민의 검토를 받지 않았습니다. 수정 제안을 환영합니다.*

**LinkSweeper는 링크를 복사할 때 추적 항목이 있는지 확인합니다. 한 번 누르면 깨끗한 링크로 바꿉니다.** 무료 오픈 소스이며, 확인은 휴대전화 안에서 이루어집니다.

많은 앱이 공유 링크에 번호를 붙입니다. 서비스는 이 번호로 누가 링크를 공유했고 누가 열었는지 알 수 있습니다. 이런 링크를 복사하면 화면 위쪽에 카드가 나타나 찾은 항목과 예상되는 용도를 보여 줍니다. 바꿀지는 직접 결정합니다.

```
정리 전  https://www.youtube.com/watch?v=aaaaaaaaaaa&si=example&utm_source=example&feature=shared
정리 후  https://www.youtube.com/watch?v=aaaaaaaaaaa
```

<p>
  <img src="docs/images/popup.png" width="30%" alt="링크를 복사한 뒤 나타나는 카드">
  <img src="docs/images/stats.png" width="30%" alt="날짜, 종류, 서비스별 통계">
  <img src="docs/images/styles.png" width="30%" alt="선택할 수 있는 스타일">
</p>

<img src="docs/images/glass-follow.gif" width="75%" alt="리퀴드 글라스 막대에서 물방울을 끄는 모습">

**0.2.0의 새 기능:** 깨끗한 링크를 QR 코드로 만들어 다른 사람이 스캔하게 할 수 있습니다. 카드와 기록에서 사용할 수 있으며, 코드는 휴대전화에서 만들어지고 저장하거나 공유할 수 있습니다.

<img src="docs/images/qr.png" width="75%" alt="깨끗한 링크의 QR 코드">

## 주요 기능

- **복사할 때 바로 확인합니다.** 공유 메뉴를 열거나 링크를 붙여 넣을 필요 없이 평소처럼 복사하면 카드가 나타납니다.
- **평소에는 조용합니다.** 링크가 없거나 제거할 항목이 없으면 아무것도 표시하지 않습니다. 주소가 위험해 보이거나 공유 코드를 읽을 수 없을 때는 예외입니다.
- **바꾸기 전에 설명합니다.** 항목마다 예상되는 용도를 보여 줍니다. 클립보드는 버튼을 눌렀을 때만 바뀝니다. 선택한 서비스는 묻지 않고 정리하게 할 수 있으며, 바로 되돌릴 수 있습니다.
- **글 속의 링크도 찾습니다.** 문장 가운데에 있거나 `https://`가 없어도 찾습니다.
- **내용은 휴대전화 밖으로 나가지 않습니다.** 복사한 글을 전송하지 않습니다. 광고, 계정, 분석 도구가 없으며, 로컬 모드를 켜면 모든 연결이 차단됩니다.

YouTube, X, Instagram, TikTok, Reddit, Amazon을 포함한 32개 서비스에는 전용 규칙이 있습니다. 그 밖의 150개가 넘는 사이트에는 [ClearURLs](https://github.com/ClearURLs/Rules) 규칙을 사용합니다. [전체 목록(영어)](docs/PLATFORMS.md)

**할 수 없는 것:** 모든 추적을 찾아내지는 못하며, 일부 링크는 항목을 제거하면 열리지 않을 수 있습니다.

## 지원 시스템

| 시스템 | 상태 | 다운로드 |
| --- | --- | --- |
| Android 12 이상 | 지원(베타) | [Releases](https://github.com/vespernox898/LinkSweeper/releases)의 APK |
| Android 12 이상 기반 LineageOS | 지원(베타) | 같은 APK |
| Windows | 계획 중, 아직 사용할 수 없음 | 없음 |
| iPhone 및 iPad | 계획 중, 아직 사용할 수 없음 | 없음 |
| HarmonyOS | 계획 중, 아직 지원하지 않음 | 없음 |

제조사마다 Android가 달라 일부 기능이 다르게 작동할 수 있습니다. 문제가 있으면 issue로 알려 주세요.

## 필요한 것

- Android 12 이상
- [Shizuku](https://shizuku.rikka.app/) 또는 호환 서비스. Android에서는 일반 앱이 백그라운드에서 클립보드를 읽을 수 없기 때문입니다. Shizuku는 무료이고 root가 필요 없지만, 휴대전화를 다시 시작하면 보통 다시 실행해야 합니다. 이미 루팅한 휴대전화에서는 root를 대신 사용할 수 있습니다.
- 처음 실행할 때의 동의와 다른 앱 위에 표시하는 권한

앱 화면도 한국어를 지원합니다. 이 번역 역시 기계 번역이므로 수정 제안을 환영합니다.

## 개인정보

앱은 새 버전 확인이나 짧은 링크 펼치기처럼 직접 버튼을 눌렀을 때, 또는 직접 켠 규칙 업데이트 시간이 되었을 때만 연결합니다. 모든 연결 주소는 [영어 문서](README.md#privacy)에 있습니다.

복사한 뒤 Android가 “Shell”에 붙여 넣었다고 알릴 수 있습니다. LinkSweeper가 링크가 있는지 확인하는 것입니다.

[모든 기능 설명(영어)](docs/FEATURES.md)

## 설치와 확인

이 저장소에서만 설치하고 `apksigner verify --print-certs`로 서명을 확인하세요. 정식 인증서의 SHA-256은 다음과 같습니다.

```
f061a8320dbebfbdb7d85bb310b8006aee6ec3f76ffbf768ff0621298bf6ff1e
```

이 소프트웨어는 어떠한 보증도 없이 있는 그대로 제공됩니다. [DISCLAIMER.md](DISCLAIMER.md) 라이선스: GPL-3.0-only, [LICENSE](LICENSE)
