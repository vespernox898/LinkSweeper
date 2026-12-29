# LinkScrub

English | [简体中文](README.zh-CN.md)

LinkScrub notices when you copy a link on Android, shows which tracking parameters it carries, and copies a clean version with one tap.

- Works automatically after a copy, also when the link sits inside share text or has no `https://`.
- Lists every parameter it would remove and what it is for.
- Never changes the clipboard on its own. Text without a link is ignored.
- Short links can be looked up once, only when you tap the button.
- Local mode turns off every network feature.
- Reads QR codes from the camera or a picture, and points out risky addresses, all on the device. The camera permission is optional.
- Eight looks (glass, Material, minimal, Xiaomi-like, code storm, gravity box, the Sweeper, Christmas), light and dark.
- English, Simplified and Traditional Chinese, and Japanese. Follows the system language, or pick one in the settings (Android 13 or later). The Japanese text is machine translated and has not been reviewed by a native speaker.
- Custom rules, extra rule sources, and a list of apps that are never checked.

Every feature is explained in [What LinkScrub does, and why it works that way](docs/FEATURES.md). The sites it knows are in [Supported platforms](docs/PLATFORMS.md).

## Requirements

- Android 12 or later.
- [Shizuku](https://shizuku.rikka.app/) or a compatible service. Android does not let normal apps read the clipboard in the background, so a small listener runs as the shell user.
- Your consent, asked on first start. You can decline or withdraw it later; the listener then stays off.
- Permission to display over other apps, for the card.

## Privacy

Copied text is checked on the device and is never uploaded. The app connects only to:

| When | Where |
| --- | --- |
| You tap "Update now", or a schedule you turned on is due | The rule sources listed in the update center |
| You tap "Look up once" on a short link | That short link and the pages it redirects to |
| You tap "Load the ranking" in the wish list | `api.github.com` |

Checking a link with VirusTotal, Google or Kaspersky opens your browser after a warning; the app itself sends nothing to them.

Nothing connects in local mode. The app keeps cleaned links, the names of removed parameters, and counts per day and platform, only on the device. History can be turned off, and both can be cleared. The listener passes on text only when it may contain a link, and skips content that apps mark as sensitive.

## Rules

Platform rules are in `core/src/main/resources/site-rules.json`. General rules come from [ClearURLs](https://github.com/ClearURLs/Rules). Each ClearURLs update is compared with the SHA-256 the project publishes and refused if it differs. The hash shows that the file was not altered on the way; it does not vouch for its content. Extra sources can only remove parameters. They cannot point a link to another site. Patterns that could keep the app busy without end are refused, and if a source still blocks it, all added sources are switched off.

## Limits

- Hints about risky links come from the address alone. No hint does not mean a link is safe.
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

To report a weakness, use "Report a vulnerability" on the Security tab instead of a public issue.

## Disclaimer

Provided as is, without warranty. See [DISCLAIMER.md](DISCLAIMER.md).

## Build

JDK 21 and the Android SDK (platform 37) are needed.

```
gradle :core:test :app:assembleRelease
```

To sign, create `keystore.properties` in the root folder with `storeFile`, `storePassword`, `keyAlias` and `keyPassword`.

## Licence

GPL-3.0-only. See [LICENSE](LICENSE) and [THIRD_PARTY.md](THIRD_PARTY.md).
