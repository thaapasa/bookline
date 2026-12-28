# Brilliant design

This folder is a [Brilliant](https://brilliant.design) project. To edit it, open the folder in the
Brilliant app. Each `.bl` file is one canvas. Edit the canvases in the app, not as text, because the
app overwrites the files.

## Structure

- `Styles/default.ds`: the theme. It holds the design tokens for colors, in light and dark, and for
  spacing, shapes, strokes, opacity, and typography.
- `Components/`: the master components:
  - `Icons` holds the Material icons that the app uses.
  - `Primitives` holds the buttons, chips, and other parts that have no component of their own in the
    code, such as the Material 3 components that the app uses as they are. It also holds the status
    bar and the gesture bar of the phone.
  - `Navigation` holds the top bars and the bottom bar from `ui/navigation`.
  - `Components` holds the components in `ui/components`.
  - `Screen parts` holds the parts of the screens, from the packages of `ui/`, such as the dialogs
    in Book Detail. A few of them, such as `BookHeader`, are on two screens.
- `Screens/`: one canvas per screen in the packages of `ui/`, such as `Timeline` for
  `TimelineScreen`.
- `Store/`: the framed screenshots for the Play Store listing, one canvas for each language. They hold
  instances of the screens, so they follow changes to them. The Finnish canvas replaces the texts
  with the ones in `app/src/main/res/values-fi/strings.xml`, so translate a changed text there too.
  Export each one 1080 pixels wide. Google Play doesn't take images with an alpha channel, so remove
  it from the PNG files.
- `Assets/`: the images that the canvases use, copied from the resources of the app.
- `Explorations/`: design explorations, such as alternatives for a new feature. They are not kept in
  sync with the code and aren't a source for it.

## Screens and phone sizes

The master component of each screen shows it on a Google Pixel 8 Pro in light mode. Its other
versions are instances of it, so a change to the master reaches them all. The name of an instance
tells what differs, such as `Timeline · dark`, `Timeline · Galaxy A15`, or `Timeline · sync error`.

| Phone              | Size in dp | Used for                                     |
| ------------------ | ---------- | -------------------------------------------- |
| Google Pixel 8 Pro | 448 × 997  | The master, its dark version, and all states |
| Samsung Galaxy A15 | 384 × 832  | The small-screen version, in light and dark  |

One unit on a canvas is 1 dp.

## Images

The pictures in the `screenshots` folder of the repository are exports of the master screens at scale
2. Export them again when a screen changes.

To replace an image in `Assets/`, save it under a new name. Brilliant caches images by path, so a
new file under an old name keeps showing the old image.

## Keeping the design and the code in sync

The design follows the code by name:

- The token `color.X` is the color role `MaterialTheme.colorScheme.X`, with the light and dark values
  of the color schemes in `ui/theme`. A role that the schemes don't set has its Material 3 default.
  `color.shadow`, `color.coverPlaceholder`, and `color.coverPlaceholderIcon` are not color roles.
- On Android 12 and later, the app takes its colors from the user's wallpaper instead. The design
  shows only the fixed color schemes, so use the color roles and never a fixed color.
- The token `space.N` is `N.dp` in the code.
- The tokens `shape.X` and `typography.X` are `MaterialTheme.shapes.X` and
  `MaterialTheme.typography.X`.
- A master component has the same name as its composable in the code, if it has one. Its variant axes
  match the parameters or the states that change how it looks.
- The sample books are invented. They come from `PreviewData` in `ui/common`. _Crown of
  Thornspire_ has no cover, to show how such a book looks.
- The sample texts are the texts of the app, from `app/src/main/res/values/strings.xml`.

When you change a color, a component, or a screen in the code, change the design to match, and the
other way round.
