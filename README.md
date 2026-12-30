<p align="center"><img src="docs/images/logo.svg" width="112" alt="LinkSweeper"></p>

<h1 align="center">LinkSweeper</h1>

<p align="center">English | <a href="README.zh-CN.md">简体中文</a> | <a href="README.zh-Hant.md">繁體中文</a> | <a href="README.es.md">Español</a> | <a href="README.hi.md">हिन्दी</a> | <a href="README.ar.md">العربية</a> | <a href="README.ru.md">Русский</a> | <a href="README.ja.md">日本語</a> | <a href="README.vi.md">Tiếng Việt</a> | <a href="README.ko.md">한국어</a> | <a href="README.fa.md">فارسی</a> | <a href="README.my.md">မြန်မာ</a> | <a href="README.ku.md">Kurdî (Kurmancî)</a> | <a href="README.ug.md">ئۇيغۇرچە</a> | <a href="README.bo.md">བོད་ཡིག</a></p>

<p align="center">
  <a href="#requirements"><img src="docs/images/badge-android.svg" alt="Android 12 or later"></a>
  <a href="LICENSE"><img src="docs/images/badge-license.svg" alt="Licence: GPL-3.0"></a>
  <a href="#supported-systems"><img src="docs/images/badge-status.svg" alt="Status: beta"></a>
  <a href="#privacy"><img src="docs/images/badge-tracking.svg" alt="Ads and analytics: none"></a>
  <img src="docs/images/badge-languages.svg" alt="Languages: 7">
</p>

<p align="center">
  <a href="https://github.com/vespernox898/LinkSweeper/releases"><img src="https://img.shields.io/github/v/release/vespernox898/LinkSweeper?style=flat&labelColor=3a3f47&include_prereleases&label=version&color=2b7a3d" alt="Latest version"></a>
  <a href="https://github.com/vespernox898/LinkSweeper/releases"><img src="https://img.shields.io/github/downloads/vespernox898/LinkSweeper/total?style=flat&labelColor=3a3f47&color=1f66c1" alt="Downloads"></a>
  <a href="https://github.com/vespernox898/LinkSweeper"><img src="https://img.shields.io/github/stars/vespernox898/LinkSweeper?style=flat&labelColor=3a3f47&color=b45309" alt="Stars"></a>
</p>

**LinkSweeper checks links for tracking as you copy them. One tap replaces the link with a clean one.** Free, open source, and done on your phone.

Many apps add an ID to the links you share. The platform can use it to tell who sent a link and who opened it. When you copy such a link, LinkSweeper shows a card at the top of the screen with the parameters it found and what each is probably for. You decide whether to replace the link.

```
Before  https://www.youtube.com/watch?v=aaaaaaaaaaa&si=example&utm_source=example&feature=shared
After   https://www.youtube.com/watch?v=aaaaaaaaaaa
```

<p>
  <img src="docs/images/popup.png" width="30%" alt="The card after copying a link">
  <img src="docs/images/stats.png" width="30%" alt="Statistics by day, kind and platform">
  <img src="docs/images/styles.png" width="30%" alt="The styles to choose from">
</p>

<img src="docs/images/glass-follow.gif" width="75%" alt="Dragging the drop on the liquid glass bar">

**New in 0.2.0:** Turn a clean link into a QR code, from the card or the history, for someone else to scan. It is made on your phone, and you can save or share it.

<img src="docs/images/qr.png" width="75%" alt="A clean link turned into a QR code">

## What it does

- **Works while you copy.** Many link cleaners are used from the share menu, or need the link pasted in and copied out again. With LinkSweeper you copy as usual and the card appears by itself.
- **Quiet the rest of the time.** No link, or nothing to remove? Then nothing appears. You only hear from it otherwise when an address looks dangerous or a share code cannot be read.
- **Explains before it changes anything.** Each parameter is listed with its likely purpose, such as sharer ID, device information or ad click ID. Your clipboard changes only when you tap, unless you choose platforms that are cleaned without asking. That can be undone on the spot.
- **Works on real share text.** It finds the link in the middle of a Douyin or Xiaohongshu message, even without `https://`, and can keep the words around it.
- **Stays on your phone.** Copied text is never uploaded. There are no ads, accounts or analytics, and one switch turns every connection off.

32 platforms have rules of their own, among them YouTube, X, Instagram, TikTok, Reddit, Amazon, Douyin, Bilibili, Xiaohongshu and Taobao. More than 150 other sites are covered by [ClearURLs](https://github.com/ClearURLs/Rules) rules. [See the full list](docs/PLATFORMS.md).

**What it cannot do:** no rule set finds every kind of tracking, and a few links may stop working without their parameters. See [Limits](#limits).

**Before you install:** Android stops normal apps from reading the clipboard in the background, so LinkSweeper needs [Shizuku](https://shizuku.rikka.app/). It is free and works without root. Without root, it usually has to be started again after the phone restarts. On a phone that is already rooted, root can take its place.

## Also inside

- Look up a short link once, only when you ask.
- Read QR codes, turn a clean link into one, and get a warning for imitated sites and IP loggers, all on the device.
- Write your own rules, share them, and add rules from others after seeing what each one does.
- Your last clean links, one tap away in the quick settings.
- Ten looks, from liquid glass to a cleaner who hangs from the camera hole on a rope, plus [characters you draw yourself](docs/characters.md).
- English, Simplified and Traditional Chinese, Japanese, Korean, Spanish and Russian. The Japanese, Korean, Spanish and Russian texts are machine translated and have not been reviewed by native speakers. Corrections are welcome.

## Every feature in detail

The short version ends here. For the rest, open [What LinkSweeper does, and why it works that way](docs/FEATURES.md) or go straight to a part:

| Part | What you will find |
| --- | --- |
| [The card](docs/FEATURES.md#the-card) | What it shows, where it appears, and when it stays away |
| [Platforms](docs/FEATURES.md#platforms) | 32 platforms with own rules, more than 150 other sites, and every parameter each rule removes |
| [Short links](docs/FEATURES.md#short-links) | Why they need one request, and what the platform sees |
| [Risky links](docs/FEATURES.md#risky-links) | Imitated sites, IP loggers and disguised addresses |
| [QR codes](docs/FEATURES.md#qr-codes) | Read from the camera or a picture, checked before you open them. Clean links can be turned into one |
| [Clipboard care](docs/FEATURES.md#clipboard-care) | Clear the clipboard after a while |
| [Pick words](docs/FEATURES.md#pick-words) | Take single words out of a long text |
| [Statistics and history](docs/FEATURES.md#statistics-and-history) | Charts, a history you can search, a ranking of platforms, and a picture to share |
| [Backup and restore](docs/FEATURES.md#backup-and-restore) | One readable file with your settings and rules |
| [Local mode](docs/FEATURES.md#local-mode) | No connection at all |
| [Rules you can check](docs/FEATURES.md#rules-you-can-check) | Sources, SHA-256, every change, your own rules and those of others |
| [Ten looks](docs/FEATURES.md#ten-looks) | From liquid glass to a cleaner on a rope |
| [Background check](docs/FEATURES.md#background-check) | Why listening may stop, and what to do |
| [How it works](docs/FEATURES.md#how-it-works) | What runs where, and with which rights |

## Supported systems

| System | Status | Download |
| --- | --- | --- |
| Android 12 or later | Supported (beta) | APK from [Releases](https://github.com/vespernox898/LinkSweeper/releases) |
| LineageOS based on Android 12 or later | Supported (beta) | The same APK |
| Windows | Planned, not available yet | None yet |
| iPhone and iPad | Planned, not available yet | None yet |
| HarmonyOS | Planned, not supported yet | None yet |

Phone makers change Android in different ways, so some things may behave differently on yours. If something does not work, please open an issue.

## Requirements

- Android 12 or later.
- [Shizuku](https://shizuku.rikka.app/) or a compatible service, or root if the phone already has it. Android does not let normal apps read the clipboard in the background, so a small listener runs as the shell user.
- Your consent, asked on first start. You can decline or withdraw it later; the listener then stays off.
- Permission to display over other apps, for the card.

## Privacy

Copied text is checked on the device and is never uploaded. The app connects only to:

| When | Where |
| --- | --- |
| You tap "Check for a new version" | `api.github.com` |
| You tap "Update now", or a schedule you turned on is due | The rule sources listed in the update center |
| You tap "Look up once" on a short link | That short link and the pages it redirects to |
| You tap "Load the ranking" in the wish list | `api.github.com` |
| You tap "Load icons" in the platform list, or rules are updated (can be switched off) | `icons.duckduckgo.com`, and for a few platforms their own site. The whole public list is asked for, never a site because you copied its link, and never one from your own or shared rules |

Checking a link with VirusTotal, Google or Kaspersky opens your browser after a warning; the app itself sends nothing to them.

Nothing connects in local mode. The app keeps cleaned links, the names of removed parameters, and counts per day and platform, only on the device. History can be turned off, and both can be cleared. The listener passes on text only when it may contain a link, and skips content that apps mark as sensitive.

## Rules

Platform rules are in `core/src/main/resources/site-rules.json`. General rules come from [ClearURLs](https://github.com/ClearURLs/Rules). Each ClearURLs update is compared with the SHA-256 the project publishes and refused if it differs. The hash shows that the file was not altered on the way; it does not vouch for its content. Extra sources can only remove parameters. They cannot point a link to another site. Patterns that could keep the app busy without end are refused, and if a source still blocks it, all added sources are switched off.

## Limits

- Hints about risky links come from the address alone. No hint does not mean a link is safe.
- After each copy, Android may say that something was pasted to “Shell”. That is the listener of LinkSweeper, which runs with shell rights, checking for links. The notice can be turned off in the system privacy controls, but only for all apps at once.
- Some passphrases contain no link. The app says so and leaves them alone.
- A few parameters are needed to open the page. They are kept, and the card says so.
- A site can change its link format before the rules catch up.

## Changes

See [CHANGELOG.md](CHANGELOG.md).

## Security

The source is public, so there is nothing to find by taking the app apart: it holds no keys, accounts or server addresses of its own. Anyone can build a changed copy, though. Install it only from this repository, and check the signature with `apksigner verify --print-certs`. The certificate SHA-256 of genuine builds is:

```
f061a8320dbebfbdb7d85bb310b8006aee6ec3f76ffbf768ff0621298bf6ff1e
```

To report a weakness, use "Report a vulnerability" on the Security tab instead of a public issue. See [SECURITY.md](SECURITY.md).

## Disclaimer

Provided as is, without warranty. See [DISCLAIMER.md](DISCLAIMER.md).

## About this project

LinkSweeper is a personal project, made in spare time. It started with a simple wish: sharing a link should not mean sharing information about yourself.

It is free and open source, with no ads, and every feature is open to everyone. If tips are opened one day, supporters will get a code that unlocks a few commemorative icons and nothing else.

If it helps you, a star, a new rule, a bug report or telling a friend is a great support. [CONTRIBUTING.md](CONTRIBUTING.md) explains how to send rules and code, and what to leave out of a public post.

## Build

JDK 21 and the Android SDK (platform 37) are needed.

```
gradle :core:test :app:assembleRelease
```

To sign, create `keystore.properties` in the root folder with `storeFile`, `storePassword`, `keyAlias` and `keyPassword`.

## Licence

GPL-3.0-only. See [LICENSE](LICENSE) and [THIRD_PARTY.md](THIRD_PARTY.md).
