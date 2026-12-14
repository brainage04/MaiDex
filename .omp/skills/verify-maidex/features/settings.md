# Find the theme controls

Settings exposes the theme options separately from song filters.

## Sub-features

- `theme` opens the theme choices.
- `return` restores the catalog.

## How to get to it (user POV)

Choose **Open navigation menu**, then **Settings**. Press Back.

## Driving it with ADB

Preconditions: Return to the catalog after the guide.

- **Inspect.** Run Launch. Compare `settings-menu.png` to `settings.png`. Require **Theme** in `settings.xml` and **Search** in `returned.xml`.

## Gotchas

The drive opens the choices without changing the selected theme. It does not test persistence.
