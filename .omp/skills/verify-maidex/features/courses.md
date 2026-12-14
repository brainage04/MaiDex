# Open Dan courses offline

The Dan guide opens without an account and Back returns to chart search.

## Sub-features

- `open` loads the guide.
- `back` restores search.

## How to get to it (user POV)

Choose **Open navigation menu**, then **Dan courses**. Press Back.

## Driving it with ADB

Preconditions: Use the bundled catalog without a profile.

- **Navigate.** Run Launch. Check `courses-menu.png`, then the **Dan courses** title and `Open Dan course source` in `courses.xml`. Require **Search** in `back.xml`.

## Gotchas

The source icon opens an external page. The check only reads its accessible name.
