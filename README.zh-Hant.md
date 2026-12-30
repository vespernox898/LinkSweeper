<p align="center"><img src="docs/images/logo.svg" width="112" alt="連結清道夫"></p>

<h1 align="center">連結清道夫</h1>

<p align="center"><a href="README.md">English</a> | <a href="README.zh-CN.md">简体中文</a> | 繁體中文 | <a href="README.es.md">Español</a> | <a href="README.hi.md">हिन्दी</a> | <a href="README.ar.md">العربية</a> | <a href="README.ru.md">Русский</a> | <a href="README.ja.md">日本語</a> | <a href="README.vi.md">Tiếng Việt</a> | <a href="README.ko.md">한국어</a> | <a href="README.fa.md">فارسی</a> | <a href="README.my.md">မြန်မာ</a> | <a href="README.ku.md">Kurdî (Kurmancî)</a> | <a href="README.ug.md">ئۇيغۇرچە</a> | <a href="README.bo.md">བོད་ཡིག</a></p>

<p align="center">
  <a href="#使用條件"><img src="docs/images/badge-android.svg" alt="Android 12 或以上"></a>
  <a href="LICENSE"><img src="docs/images/badge-license.svg" alt="授權條款：GPL-3.0"></a>
  <a href="#支援的系統"><img src="docs/images/badge-status.svg" alt="狀態：測試版"></a>
  <a href="README.md#privacy"><img src="docs/images/badge-tracking.svg" alt="廣告和統計：無"></a>
  <img src="docs/images/badge-languages.svg" alt="語言：7 種">
</p>

<p align="center">
  <a href="https://github.com/vespernox898/LinkSweeper/releases"><img src="https://img.shields.io/github/v/release/vespernox898/LinkSweeper?style=flat&labelColor=3a3f47&include_prereleases&label=version&color=2b7a3d" alt="最新版本"></a>
  <a href="https://github.com/vespernox898/LinkSweeper/releases"><img src="https://img.shields.io/github/downloads/vespernox898/LinkSweeper/total?style=flat&labelColor=3a3f47&color=1f66c1" alt="下載量"></a>
  <a href="https://github.com/vespernox898/LinkSweeper"><img src="https://img.shields.io/github/stars/vespernox898/LinkSweeper?style=flat&labelColor=3a3f47&color=b45309" alt="星標"></a>
</p>

**連結清道夫在複製連結時檢查其中的追蹤參數，點一下即可換成清理後的連結。** 免費開源，在手機上完成處理。

許多 App 會在分享連結中加入編號，平台可以藉此判斷連結由誰分享、由誰打開。複製這類連結時，連結清道夫會在螢幕頂端顯示一張卡片，列出找到的參數和可能的用途，由你決定是否替換。

```
清理前  https://www.youtube.com/watch?v=aaaaaaaaaaa&si=example&utm_source=example&feature=shared
清理後  https://www.youtube.com/watch?v=aaaaaaaaaaa
```

<p>
  <img src="docs/images/popup.png" width="30%" alt="複製連結後出現的卡片">
  <img src="docs/images/stats.png" width="30%" alt="依日期、類別和平台統計">
  <img src="docs/images/styles.png" width="30%" alt="可以選擇的樣式">
</p>

<img src="docs/images/glass-follow.gif" width="75%" alt="在液態玻璃底欄上拖動水滴">

**0.2.0 新功能：** 把乾淨連結變成 QR 碼，別人掃一下就能打開。入口在卡片和歷史記錄裡，QR 碼在手機上產生，可以儲存或分享。

<img src="docs/images/qr.png" width="75%" alt="把乾淨連結變成 QR 碼">

## 主要特點

- **複製時自動檢查。** 許多清理工具要從分享選單進入，或者把連結貼進去、清理後再複製出來。使用連結清道夫時，照常複製即可，卡片會自己出現。
- **平時不打擾。** 沒有連結，或者連結裡沒有追蹤參數，就不會跳出卡片。只有網址看起來有危險，或者遇到無法處理的口令時，才會另外提醒。
- **先說明，再替換。** 每個參數都寫明可能的用途，例如分享者編號、裝置資訊、廣告點擊編號。只有你點了按鈕，剪貼簿才會改變。也可以指定一些平台自動清理，並能當場還原。
- **整段分享文字也能處理。** 連結夾在文字中間，或者省略了 `https://`，同樣可以辨識，還可以保留前後的文字。
- **內容不離開手機。** 複製的文字不會上傳，沒有廣告、帳號和統計程式碼。打開本地模式後，所有連網功能都會關閉。

32 個平台有專用規則，包括 YouTube、X、Instagram、Threads、Facebook、TikTok、小紅書、淘寶等。另有 150 多個網站由 [ClearURLs](https://github.com/ClearURLs/Rules) 規則涵蓋，見[完整列表](docs/PLATFORMS.md)。

**做不到的事：** 任何規則都不能保證找出所有追蹤參數，少數連結去掉參數後可能無法打開。每次複製後，Android 可能會提示內容已貼到「Shell」，這是連結清道夫的監聽程式在檢查連結；可以在系統的隱私權控制項裡關閉這類通知，但會對所有 App 生效。

## 支援的系統

| 系統 | 狀態 | 下載 |
| --- | --- | --- |
| Android 12 或以上 | 支援（測試版） | 在 [Releases](https://github.com/vespernox898/LinkSweeper/releases) 下載 APK |
| LineageOS（基於 Android 12 或以上） | 支援（測試版） | 同一個 APK |
| Windows | 計畫中，暫不支援 | 暫無 |
| iPhone 和 iPad | 計畫中，暫不支援 | 暫無 |
| 華為鴻蒙 | 計畫中，暫不支援 | 暫無 |

不同品牌的 Android 系統有差異，部分功能的表現可能不同。遇到問題，請提 issue。

## 使用條件

- Android 12 或以上。
- [Shizuku](https://shizuku.rikka.app/) 或相容的服務。Android 不允許一般 App 在背景讀取剪貼簿，因此需要它的協助。Shizuku 免費，不需要 root；沒有 root 的手機，每次重新開機後通常需要重新啟動 Shizuku。已經 root 的手機可以改用 root。
- 你的同意，以及「顯示在其他應用程式上層」權限。

## 其他功能

- 短連結只在你點按按鈕後查詢一次。
- 辨識 QR 碼，提示仿冒網站和 IP 記錄連結，均在手機上完成。沒有提示不代表連結安全。
- 可以編寫自己的規則並分享給他人，也可以逐條查看後匯入他人的規則。
- 在快速設定裡點一下，即可取回最近清理過的連結。
- 十套外觀，也可以匯入[自己畫的角色](docs/characters.md)（說明為英文）。
- 支援英語、簡體中文、繁體中文、日語、韓語、西班牙語和俄語。日語、韓語、西班牙語和俄語為機器翻譯，尚未經母語者審校。

## 功能詳解

詳細說明目前有[英文](docs/FEATURES.md)和[簡體中文](docs/FEATURES.zh-CN.md)兩種，下面的連結開啟簡體中文版。App 本身支援繁體中文。

| 部分 | 內容 |
| --- | --- |
| [弹窗](docs/FEATURES.zh-CN.md#弹窗) | 彈窗：顯示什麼、出現在哪裡、什麼時候不出現 |
| [支持的平台](docs/FEATURES.zh-CN.md#支持的平台) | 支援的平台：每條規則去掉哪些參數 |
| [短链接](docs/FEATURES.zh-CN.md#短链接) | 短連結：為什麼需要連網一次 |
| [有风险的链接](docs/FEATURES.zh-CN.md#有风险的链接) | 有風險的連結：仿冒網站和 IP 記錄連結 |
| [统计和清理记录](docs/FEATURES.zh-CN.md#统计和清理记录) | 統計：走勢圖、平台排行和可以分享的圖片 |
| [规则](docs/FEATURES.zh-CN.md#规则) | 規則：來源、SHA-256、自訂規則和他人的規則 |
| [本地模式](docs/FEATURES.zh-CN.md#本地模式) | 本地模式：完全不連網 |
| [十套外观](docs/FEATURES.zh-CN.md#十套外观) | 十套外觀 |
| [工作原理](docs/FEATURES.zh-CN.md#工作原理) | 運作方式與權限 |

## 安裝和核對

請只從本儲存庫安裝，並以 `apksigner verify --print-certs` 核對簽章。正版憑證的 SHA-256 是：

```
f061a8320dbebfbdb7d85bb310b8006aee6ec3f76ffbf768ff0621298bf6ff1e
```

本軟體按現狀提供，不附帶任何保證，詳見 [DISCLAIMER.md](DISCLAIMER.md)。授權條款為 GPL-3.0-only，見 [LICENSE](LICENSE)。
