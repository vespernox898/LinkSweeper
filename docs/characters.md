# Drawing your own character

A character pack is a zip file. The app imports it under Settings > Style > Your own character. The character walks in on the home page, collects one block for each link cleaned today, and hangs from the camera hole when the popup appears.

[example-character.zip](example-character.zip) is a complete pack, and its parts are in [example-character](example-character). The easiest way to start is to replace its pictures.

## What is in the zip

| File | Needed | Shows |
| --- | --- | --- |
| `character.json` | yes | name and settings |
| `walk.png` | yes | walking, facing right |
| `work.png` | no | collecting blocks, facing right |
| `rest.png` | no | standing at the side |
| `hang.png` | no | hanging from the rope, seen from the front |

A missing picture is replaced: `hang` by `rest`, and everything else by `walk`. Other files in the zip are ignored.

## Pictures

- PNG with a transparent background, frames side by side, all of the same width.
- The feet stand on the bottom edge, in the middle of the frame. In `hang.png` the hand that holds the rope is at the middle of the top edge.
- 240 to 360 pixels high is enough. One file may have up to 1,000,000 pixels and 24 frames.
- The app mirrors the character when it walks to the left, so leave out writing and logos.

## character.json

```json
{
  "format": 1,
  "name": "Broom Bot",
  "by": "LinkSweeper",
  "height": 96,
  "fps": 8,
  "mouth": [32, 8],
  "frames": { "walk": 8, "work": 6, "rest": 8, "hang": 8 },
  "say": {
    "en": { "none": "Nothing to sweep yet", "done": "Beep. {n} swept today" }
  }
}
```

| Key | Meaning | Allowed |
| --- | --- | --- |
| `format` | version of this format | 1 |
| `name`, `by` | name of the character and of its author | 30 characters |
| `height` | height on the screen in dp | 40 to 140, normally 100 |
| `fps` | frames per second | 1 to 24, normally 8 |
| `mouth` | where the blocks go in: to the right of the feet, and above the ground, in dp | -120 to 120, 0 to 140 |
| `frames` | number of frames in each picture | 1 to 24, normally 1 |
| `say` | two lines for the home page, by language | 30 characters each; `done` needs `{n}` |

## Limits

The whole pack may have 40 files and 6 MB unpacked. A pack holds only pictures and text. It cannot run code, open links or go online, and it cannot change buttons, warnings or privacy texts.

Use only pictures you drew yourself or are allowed to pass on. Characters from films, games and brands usually belong to somebody.
