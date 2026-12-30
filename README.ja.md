<p align="center"><img src="docs/images/logo.svg" width="112" alt="LinkSweeper"></p>

<h1 align="center">LinkSweeper</h1>

<p align="center"><a href="README.md">English</a> | <a href="README.zh-CN.md">简体中文</a> | <a href="README.zh-Hant.md">繁體中文</a> | <a href="README.es.md">Español</a> | <a href="README.hi.md">हिन्दी</a> | <a href="README.ar.md">العربية</a> | <a href="README.ru.md">Русский</a> | 日本語 | <a href="README.vi.md">Tiếng Việt</a> | <a href="README.ko.md">한국어</a> | <a href="README.fa.md">فارسی</a> | <a href="README.my.md">မြန်မာ</a> | <a href="README.ku.md">Kurdî (Kurmancî)</a> | <a href="README.ug.md">ئۇيغۇرچە</a> | <a href="README.bo.md">བོད་ཡིག</a></p>

<p align="center">
  <a href="#必要なもの"><img src="docs/images/badge-android.svg" alt="Android 12 以降"></a>
  <a href="LICENSE"><img src="docs/images/badge-license.svg" alt="ライセンス：GPL-3.0"></a>
  <a href="#対応システム"><img src="docs/images/badge-status.svg" alt="状況：ベータ版"></a>
  <a href="README.md#privacy"><img src="docs/images/badge-tracking.svg" alt="広告と解析：なし"></a>
  <img src="docs/images/badge-languages.svg" alt="言語：7">
</p>

<p align="center">
  <a href="https://github.com/vespernox898/LinkSweeper/releases"><img src="https://img.shields.io/github/v/release/vespernox898/LinkSweeper?style=flat&labelColor=3a3f47&include_prereleases&label=version&color=2b7a3d" alt="最新バージョン"></a>
  <a href="https://github.com/vespernox898/LinkSweeper/releases"><img src="https://img.shields.io/github/downloads/vespernox898/LinkSweeper/total?style=flat&labelColor=3a3f47&color=1f66c1" alt="ダウンロード数"></a>
  <a href="https://github.com/vespernox898/LinkSweeper"><img src="https://img.shields.io/github/stars/vespernox898/LinkSweeper?style=flat&labelColor=3a3f47&color=b45309" alt="スター"></a>
</p>

*この文章は機械翻訳を含み、日本語を母語とする人の確認を受けていません。修正の提案を歓迎します。*

**LinkSweeper は、リンクをコピーしたときに追跡用のパラメータを調べます。1 回タップすると、取り除いたリンクに置き換えます。** 無料のオープンソースで、処理は端末内で行います。

共有されるリンクには、誰が共有し、誰が開いたかをサービス側が知るための番号が付いていることがよくあります。そのようなリンクをコピーすると、画面の上にカードが表示され、見つかったパラメータと考えられる用途を示します。置き換えるかどうかは自分で決められます。

```
処理前  https://www.youtube.com/watch?v=aaaaaaaaaaa&si=example&utm_source=example&feature=shared
処理後  https://www.youtube.com/watch?v=aaaaaaaaaaa
```

<p>
  <img src="docs/images/popup.png" width="30%" alt="リンクをコピーした後に表示されるカード">
  <img src="docs/images/stats.png" width="30%" alt="日付、種類、サービスごとの統計">
  <img src="docs/images/styles.png" width="30%" alt="選べるスタイル">
</p>

<img src="docs/images/glass-follow.gif" width="75%" alt="リキッドグラスのバーでしずくをドラッグする様子">

**0.2.0 の新機能：** きれいなリンクを QR コードにして、ほかの人に読み取ってもらえます。カードと履歴から使えます。コードは端末で作成し、保存や共有ができます。

<img src="docs/images/qr.png" width="75%" alt="きれいなリンクの QR コード">

## 特長

- **コピーしたときに自動で調べます。** 多くのツールは、共有メニューから呼び出すか、リンクを貼り付けて再びコピーする必要があります。LinkSweeper では、いつもどおりコピーするだけです。
- **普段は何も表示しません。** リンクがないとき、取り除くものがないときは、カードは出ません。例外は、アドレスが危険と思われるときと、読み取れない共有コードのときだけです。
- **何を取り除くかがわかります。** それぞれのパラメータの考えられる用途を表示します。クリップボードが変わるのは、ボタンをタップしたときだけです。選んだサービスだけを確認なしで処理し、その場で元に戻すこともできます。
- **共有用の文章にも対応します。** 文章の途中にあるリンクや、`https://` のないリンクも見つけます。
- **内容は端末の外に出ません。** コピーした文章は送信しません。広告、アカウント、解析はありません。ローカルモードでは、すべての通信を止められます。

32 のサービスに専用のルールがあり、ほかに 150 以上のサイトを [ClearURLs](https://github.com/ClearURLs/Rules) のルールで扱います。[一覧](docs/PLATFORMS.md)

**できないこと：** すべての追跡を見つけられるとは限りません。また、パラメータを取り除くと開けなくなるリンクもまれにあります。コピーのあとに「Shell」に貼り付けたという Android の通知が出ることがありますが、これは LinkSweeper の監視機能がリンクを調べているものです。

## 対応システム

| システム | 状況 | ダウンロード |
| --- | --- | --- |
| Android 12 以降 | 対応（ベータ版） | [Releases](https://github.com/vespernox898/LinkSweeper/releases) の APK |
| LineageOS（Android 12 以降がベース） | 対応（ベータ版） | 同じ APK |
| Windows | 計画中、未対応 | なし |
| iPhone と iPad | 計画中、未対応 | なし |
| HarmonyOS | 計画中、未対応 | なし |

Android はメーカーごとに違いがあり、一部の動作が異なることがあります。問題があれば issue でお知らせください。

## 必要なもの

- Android 12 以降。
- [Shizuku](https://shizuku.rikka.app/) または互換のサービス。Android では、通常のアプリがバックグラウンドでクリップボードを読めないためです。Shizuku は無料で、root は不要です。root のない端末では、再起動のたびに、通常は Shizuku を起動し直す必要があります。すでに root 化した端末では、代わりに root も使えます。
- 利用への同意と、「他のアプリの上に重ねて表示」の権限。

くわしい説明は[英語版](README.md)と[機能の説明（英語）](docs/FEATURES.md)にあります。

| 項目（英語） | 内容 |
| --- | --- |
| [The card](docs/FEATURES.md#the-card) | カードの表示内容と、表示されない場合 |
| [Platforms](docs/FEATURES.md#platforms) | 対応サービスと、ルールごとの削除項目 |
| [Short links](docs/FEATURES.md#short-links) | 短縮リンク |
| [Risky links](docs/FEATURES.md#risky-links) | 危険なリンク |
| [Statistics and history](docs/FEATURES.md#statistics-and-history) | グラフ、サービス別ランキング、共有用の画像 |
| [Rules you can check](docs/FEATURES.md#rules-you-can-check) | ルールの配信元、SHA-256、自分のルール |
| [Local mode](docs/FEATURES.md#local-mode) | 完全オフライン |
| [How it works](docs/FEATURES.md#how-it-works) | しくみと権限 |

## インストールと確認

このリポジトリからのみインストールし、`apksigner verify --print-certs` で署名を確認してください。正規の証明書の SHA-256 は次のとおりです。

```
f061a8320dbebfbdb7d85bb310b8006aee6ec3f76ffbf768ff0621298bf6ff1e
```

本ソフトウェアは現状のまま提供され、いかなる保証もありません。[DISCLAIMER.md](DISCLAIMER.md) をご覧ください。ライセンスは GPL-3.0-only です。[LICENSE](LICENSE)
