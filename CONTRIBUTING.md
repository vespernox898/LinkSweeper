# Contributing

Bug reports, rules, translations and code are all welcome. English and Chinese are both fine.

## Before you post

Issues and pull requests are public. **Do not paste a real link that still has its tracking.** It can identify you or the person who sent it. Keep the parameter names and replace the values, for example `https://example.com/video/123?share_id=XXXX`. Check screenshots for names, faces and notifications too.

Weaknesses that could harm users go through [SECURITY.md](SECURITY.md), not a public issue.

## Rules for links

You can suggest one with the "Link or rule" issue form. A good suggestion says which app the link came from, which parameters should go, and that the link still opens without them.

## Code

- Send code as a pull request, not as text or a file in an issue.
- Keep one topic per pull request. For a larger change, open an issue first.
- Send source only. Compiled files, such as APK, EXE, DEX or JAR, are not accepted. Releases are built by the maintainer.
- Send only what you wrote yourself, or say where it comes from and under which licence. It must be compatible with GPL-3.0.
- A new connection, permission or dependency needs a reason. Nothing that is copied may leave the phone.
- Run `gradle :core:test` first, and add a test when you change how links are cleaned.

## Licence

By sending a contribution you agree that it is published under the licence of this project, GPL-3.0-only, and confirm that you have the right to do so. You keep your copyright, and your name stays in the history.

## Changed copies

The licence lets you publish your own version. Please give it another name, icon and package name, so that people can tell it from this one.
