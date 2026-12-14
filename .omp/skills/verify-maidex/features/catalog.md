# Inspect the offline catalog

About MaiDex lists the catalog totals for songs and charts.

## Sub-features

- `browse` shows chart results.
- `about` lists catalog information.

## How to get to it (user POV)

Open MaiDex, choose **Open navigation menu**, then **About MaiDex**.

## Driving it with ADB

Preconditions: Keep airplane mode on and do not sign in.

- **Compare.** Run Launch. Inspect `catalog.png` for actual chart rows. Compare `about-menu.png` with `about.png` and require **Songs**, **Charts** and **Offline catalog** with nonzero totals.

## Gotchas

The counts in About can include songs hidden by filters on the catalog screen. A missing cover is not an empty catalog.
