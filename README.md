# BWU Script Skeleton

A minimal starting point for a [BotWithUs](https://botwithus.net) script,
with a ready-made image-based GUI: nav buttons, an animated ambient
particle overlay, a Mini UI mode, and graceful fallbacks to plain ImGui
widgets for anything you haven't added art for yet.

## What's here

- `SkeletonScript.java` -- a `LoopingScript` with just the scaffolding
  every script needs: a `running` flag, a couple of example settings
  fields, some stat counters, and a humanized delay loop. No actual
  game logic -- that's for you to add.
- `SkeletonGraphicsContext.java` -- the GUI. Settings / Statistics /
  Console tabs, a Start/Stop button, a Mini UI toggle, and an animated
  dust/motes/twinkles/runesparks + fire particle overlay.
- `src/main/resources/images/` -- a full art set: logo, background,
  particles, fire, and nav buttons. Sized to their real pixel
  dimensions in `SkeletonGraphicsContext.java` (`WINDOW_W`/`WINDOW_H`
  roughly match `background.png`'s native 525x640; `LOGO_W`/`LOGO_H`
  match `logo.png`'s real 3:2 aspect ratio). Swap any of these out
  for your own art and update the matching constants to fit.

## Using this as a template

1. Rename `SkeletonScript` / `SkeletonGraphicsContext` (both the
   filenames and the class names) to your script's name.
2. Update `settings.gradle.kts` (`rootProject.name`),
   `build.gradle.kts` (`archiveFileName`), and
   `src/main/resources/script.ini` (`name`, `scriptClass`, `author`,
   `description`) to match.
3. Replace the fields under `// SETTINGS` in `SkeletonScript.java`
   with your own, and the body of `onLoop()` with your actual logic.
4. Update `drawSettingsPanel()` / `drawStatisticsPanel()` in
   `SkeletonGraphicsContext.java` to expose your new fields.
5. Swap `logo.png` / `background.png` under
   `src/main/resources/images/` for your own art if you want a
   different look. Size `LOGO_W` / `LOGO_H` in
   `SkeletonGraphicsContext.java` to your logo's *actual* aspect
   ratio (width/height) rather than guessing, or it'll render
   stretched. If your logo is much higher resolution than its
   on-screen size, consider pre-resizing it yourself with a quality
   filter (e.g. Lanczos) before adding it -- letting the engine
   crush a huge source image down at runtime tends to look muddy.

## Building

```
./gradlew build
```

Requires JDK 20 (the project compiles with `--release 20
--enable-preview`, matching the BotWithUs API's own target).

## Notes on the GUI architecture

- Every texture is loaded once (cached by a `-1L` sentinel meaning
  "not loaded yet") via `ScriptGraphicsContext.prepareImage(byte[])`,
  reading from classpath resources under `images/`.
- If you add `PushStyleColor`/`PushStyleVar` calls anywhere, make
  sure every one has a matching `Pop` in the *same method scope*,
  including on every early-return branch. An unbalanced push/pop
  stack is what makes a script's UI bleed into BotWithUs' own chrome.
- The content area is wrapped in a scrollable child region
  (`ImGui.BeginChild(..., AlwaysVerticalScrollbar)`) rather than
  drawn straight into the window, so a long settings panel or
  console log scrolls and clips inside that region instead of
  spilling out past the window's edge.

## License

Add your own license here before publishing.
