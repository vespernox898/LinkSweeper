# What LinkSweeper does, and why it works that way

English | [简体中文](FEATURES.zh-CN.md)

A tour of every feature, with the thinking behind it. For a short overview see the [README](../README.md).

## The idea in one picture

```
before  https://www.youtube.com/watch?v=aaaaaaaaaaa&si=example&utm_source=example&feature=shared
after   https://www.youtube.com/watch?v=aaaaaaaaaaa
```

Many share buttons add an ID to the link. Whoever runs the site can use it to tell who shared the link and who opened it. LinkSweeper removes that part at the moment you copy, before you paste it anywhere.

## The card

**It comes to you.** Copy a link in any app and a small card appears. There is no share menu to go through and no app to open first.

**It explains itself.** Each parameter is listed with what it is for: sharer ID, device details, ad click ID, affiliate and so on. You also see the cleaned link before you take it, and the app the text came from.

**It asks first.** The clipboard changes only when you tap a button, so you always know what was changed.

**It can stop asking, if you say so.** Platforms you pick can be cleaned without asking. The clean link then replaces the copied one at once, and a short note says so and lets you undo it. The words around the link stay as they are. You are still asked when a link looks dangerous, is a short link, or can only be cleaned in part. Every platform starts switched off.

**It stays quiet otherwise.** Text without a link is ignored, and so is a link with nothing to remove, unless the address itself is dangerous.

**It understands share text.** Many apps copy a whole paragraph with the link somewhere inside, sometimes without `https://`. LinkSweeper finds it, and lets you take the link alone or the full text with the link cleaned.

**It is honest about limits.** Some parameters are needed to open the page; they are kept, and the card says so. Some passphrases hold no link at all; they are left alone, and the card says that too.

The card can open from an island at the camera, as a capsule at the top, or at the bottom. An optional mode lets it grow out of the camera hole. That needs an accessibility service, so it is off by default, and the page that turns it on lists the drawbacks as plainly as the benefits.

## Platforms

Built-in rules cover Douyin, Kuaishou, Bilibili, Xiaohongshu, Weibo, Zhihu, Taobao, JD.com, Pinduoduo, NetEase Music, Douban, SMZDM, Amap, X (Twitter), TikTok, Instagram, Threads, Facebook, YouTube, Reddit, Pornhub, Pinterest, LinkedIn, Spotify, Netflix, Amazon, AliExpress and Google. General rules from [ClearURLs](https://github.com/ClearURLs/Rules) cover many other sites. Links that hide the real address inside a redirect are unwrapped.

The app lists every supported platform with its icon and a search field. The list is made from the rules in use, so it changes with each update, and what the last update touched is marked. Installed apps show their own icon; the others can be downloaded with one tap and are kept on the device. No brand icons ship with the app. Tap any platform to see which parameters its rules remove and keep, its short links, what was removed from links you copied, and how its rules changed.

[The list for the bundled rules](PLATFORMS.md) is also in this repository.

## Short links

A short link hides its tracking behind a redirect, and only the platform knows where it leads. Asking means that the platform sees your IP address. So LinkSweeper tells you this and asks only when you tap, once per tap.

## Risky links

- **Imitated sites and IP loggers** bring up a warning even when there is no tracking to remove. The card shows where the link really leads. If a site is fine, one tap stops warnings for it, and the settings can bring them back.
- **Try a link** lists other hints too: mixed alphabets, text before an `@`, installable files, bare IP addresses, short links and unencrypted connections.
- **A second opinion** from VirusTotal, Google or Kaspersky is one tap away. It opens in the browser, after a note about what that service will see.

All hints are worked out on the device from the address alone. Finding nothing does not mean that a link is safe, and the app says so.

## QR codes

Scan with the camera or pick a picture. You see the content before anything opens. Codes are read on the device, pictures are not saved, and everything else works without the camera permission.

A clean link can also be turned into a QR code, from the card or the history, for someone else to scan. The code is made on the device and holds only the link. It can be saved, or shared without adding a picture to the gallery. Links with a warning do not offer it on the card.

<img src="images/qr.png" width="640" alt="A clean link turned into a QR code">

## Clipboard care

Many apps look at the clipboard when they open. LinkSweeper can clear the links you copied from it after one or five minutes, or at once. The timer checks first that the content is still its own, so something you copied later is not lost.

## Pick words

Takes a text apart into words, or single characters, so that you can pick the pieces you need by tapping or sliding. It opens from the text selection menu of other apps, from the share sheet, or from the home page. Useful when a chat lets you copy only a whole message.

## Statistics and history

- Items removed today, in 7 days, in 30 days, or in total, with a chart over time, the kinds of tracking, and the share of each platform. The chart over time can be bars, a line or an area, and the shares a ring or bars. Tap a platform to change its colour.
- Platforms ranked by the average number of items hidden in each link. The numbers can be turned into a picture to save or share. It shows counts only, never a link, and any platform can be left out.
- The history can be searched and filtered by platform. A tile in the quick settings opens your last five clean links on top of any app, ready to copy again.
- The history keeps cleaned links and the names of the removed parameters. Their values, the original link and all other text are never stored. It can be turned off, deleted, or set to delete itself.
- Both stay on the device, and system backup is off for this app.

## Backup and restore

- Settings, custom rules, rule sources, excluded apps, trusted sites and statistics fit into one JSON file that you store where you like. History is left out unless you include it. The file is not encrypted, and the app never uploads it.
- Before a restore the app lists what the file contains, including every rule source and trusted site. A damaged or altered value refuses the whole file, and nothing changes.
- A restore can be undone for 24 hours. Consent and permissions are never part of a backup, and a restore never switches local mode off.

## Local mode

One switch blocks every connection. All cleaning keeps working; what stops is updating rules, looking up short links, loading the wish list or icons, and checking for a new version, and the app says what that costs.

## Rules you can check

- **Update center:** each rule set shows where it came from, when it changed and its SHA-256. The ClearURLs file is compared with the value its project publishes and refused if it differs. If an update fails, the previous rules stay in use.
- **A hint, not a nag:** the button on the home page turns to full colour only when the rules are more than 14 days old, when an update failed, or when there are changes to read. It beats three times when you open the app and then keeps still.
- **What changed:** each update lists the rules added and removed, not just a version number.
- **Schedule:** off, daily, weekly or monthly, at a time you choose, with a notification if you want one.
- **Your own rules:** one line each, such as `example.com: a, b*` to remove, or `example.com: keep id` to remove everything else. They come before the built-in rules.
- **Rules from others:** pass your rules on as a text file or a message, and add what others share. Every rule is shown in words before you use it, you choose which ones to take, and each author's rules can be switched off or deleted. Shared rules are not reviewed. They can only remove parameters: they cannot send a link elsewhere, protect a tracker, or remove what a built-in rule knows a page needs.
- **More sources:** add any rule set in ClearURLs format. Added rules can remove parameters but cannot send a link to another site.
- **Apps not checked:** text from the apps you list is skipped. Text that an app marks as sensitive, as password managers do, is always skipped.

## Ten looks

| Look | What makes it different |
| --- | --- |
| Liquid glass | A bar of frosted glass with a drop that follows your thumb, bends what lies under it and settles on the nearest tab. The background can be plain, or softly coloured balls that drift and bounce |
| Native | Material shapes in the colours of your wallpaper |
| Minimal | Black, white and one accent |
| Xiaomi look | The calm cards and spacing known from Xiaomi phones |
| Samsung look | Large titles set low, within reach of the thumb, and very round cards |
| Microsoft look | Thin borders, small corners, and a line under the open tab |
| Code storm | A terminal: a prompt that types itself, a status bar, and removed parameters shown as a diff. The history reads like a log, the falling words are names of real tracking parameters, and the screen glows green, amber or cool white |
| Gravity box | One block falls for each link cleaned today, with the icon of its app. The blocks pile up, roll when you tilt or shake the phone, and hop when you press the button below them |
| The Sweeper | A cleaner with a vacuum on the back walks in and sucks up today's blocks. After a copy he hangs from the camera hole on a rope, swings as you tilt the phone, and speaks in a bubble that moves to the roomier side. The wording is livelier too, except in warnings and privacy texts |
| Christmas | Santa flies in with sleigh and reindeer and collects the blocks in his sack. After a copy the camera hole becomes a chimney: he climbs out boots first and swings on a string of lights beside his speech bubble. Available all year |

The bar of the liquid glass look, recorded on a phone:

| | |
| --- | --- |
| Press and hold: the drop swells and lights up<br><img src="images/glass-press.gif" width="360" alt="Press and hold: the drop swells and lights up"> | Drag: it bends the icons it passes<br><img src="images/glass-drag.gif" width="360" alt="Drag: it bends the icons it passes"> |
| The same in dark mode<br><img src="images/glass-dark.gif" width="360" alt="The same in dark mode"> | Flick across: it stretches, overshoots and springs back (half speed)<br><img src="images/glass-flick.gif" width="360" alt="Flick across: it stretches, overshoots and springs back (half speed)"> |
| Let go early: it returns to the nearest tab<br><img src="images/glass-snap-back.gif" width="360" alt="Let go early: it returns to the nearest tab"> | Let go further on: it settles on the next tab<br><img src="images/glass-snap-on.gif" width="360" alt="Let go further on: it settles on the next tab"> |
| Scroll: the page blurs behind the glass<br><img src="images/glass-scroll.gif" width="360" alt="Scroll: the page blurs behind the glass"> |  |

The two characters, recorded on a phone:

| | |
| --- | --- |
| The Sweeper drops in after a copy and speaks<br><img src="images/sweeper-drop.gif" width="360" alt="The Sweeper drops in after a copy and speaks"> | Santa comes down the chimney after a copy<br><img src="images/santa-drop.gif" width="360" alt="Santa comes down the chimney after a copy"> |
| The Sweeper climbs back up (slowed down)<br><img src="images/sweeper-leave.gif" width="360" alt="The Sweeper climbs back up (slowed down)"> | Santa climbs back up (slowed down)<br><img src="images/santa-leave.gif" width="360" alt="Santa climbs back up (slowed down)"> |
| The Sweeper vacuums up today's blocks<br><img src="images/sweeper-collect.gif" width="360" alt="The Sweeper vacuums up today's blocks"> | Santa collects today's blocks in his sack<br><img src="images/santa-collect.gif" width="360" alt="Santa collects today's blocks in his sack"> |

**Your own character:** a zip file with a few pictures, a name and two short lines adds a character of your own, which collects the blocks and hangs from the camera hole. A pack cannot run anything, connect to anything or change buttons and warnings. [How to make one](characters.md), with an example.

All but Code storm come in light and dark. Moving backgrounds stop when they are out of sight, in battery saver, and when system animations are off.

Small things: buttons, switches and the bar can be felt under the finger, at a strength you choose. The status light on the home page beats like a resting heart, 60 times a minute. There are six app icons to choose from, and nine commemorative ones that a supporter code unlocks. The code is checked on the phone, without going online.

## Consent first

LinkSweeper reads the clipboard in the background, which is a lot to ask. On first start it explains this and does nothing until you agree. You can decline and still look around, and you can withdraw later.

## Background check

Background apps get stopped for many reasons, and the usual result is that nothing happens and nobody knows why. One page lists what LinkSweeper needs, such as Shizuku and permission to show the card, and what may get in the way: background limits, battery optimisation, and how often it was stopped by force in the last seven days. Each line says what it means in practice. The page only looks. Buttons lead to the system settings, where you decide.

The page also explains the notice Android may show after each copy, saying that something was pasted to “Shell”: that is the listener of LinkSweeper checking for links.

## Wish list

The app shows which features people want most, ranked by votes. The ranking is loaded from GitHub only when you tap the button. Votes and new wishes are made in the browser with your own GitHub account, so the app never asks you to sign in.

## How it works

Android does not let ordinary apps read the clipboard in the background. A small listener therefore runs with shell rights through [Shizuku](https://shizuku.rikka.app/). It passes on only text that contains a link or a passphrase; everything else is dropped there and never reaches the app. Root is not needed.

On a phone that is already rooted, root can start the listener instead of Shizuku. This is off by default and explained before you turn it on. The listener gives root up at once and keeps the same shell rights as with Shizuku.

The cleaning itself is a plain Java module without Android code, in `core`, with its own tests. So are the word splitter, the link hints and the physics of the blocks.
