# Assets

Source files for media that the app ships in a processed form. The app never loads these files
directly.

## App icon

`icon/app-icon.svg` is a vector version of the app icon, at 512 × 512. It was redrawn from the
Google Play icon, `app/src/main/ic_launcher-playstore.png`, so small details differ from the icon
that the app ships.

Each path has a class that names its role, such as `c-fur` or `c-sparkle`. To get the owl on a
transparent background, remove the `c-background` path and the `c-ground-shadow` ellipse.

The launcher icons in `app/src/main/res/mipmap-*` don't come from this file. To replace them with
the vector version, export the SVG as a PNG and import it with Image Asset Studio in Android Studio.
