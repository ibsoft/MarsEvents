# MarsEvents polar atlas and moon science

Version 1.1.0 adds offline Polar caps and Moons sections under Explore Mars. The home keeps Mars now before Tonight. Existing locale selection and language behavior are unchanged.

## User functions

- Polar atlas: north/south selection, current hemisphere season and Ls, zoom/pan/reset, map-point selection and searchable ROI cards. Five point locations: Chasma Boreale, Olympia Undae, Chasma Australe, Promethei Lingula and the HiRISE PSP_003180_0945 spring-fan observation centre.
- Four seasonal guides for each hemisphere distinguish telescope targets from orbital details. Eight searchable chapters cover observing practice, cap materials, layered deposits, fans/araneiforms, atmosphere, disputed radar interpretations and residual-cap pits.
- Six moon chapters cover Phobos, Deimos, descriptive orbital parameters, origins/exploration, observing and Phobos grooves. Existing JPL moon planning remains separate from the rounded educational values.
- Seven credited historical images across both galleries, with full-screen zoom/pan, metadata, source links and original bundled JPEG downloads.
- Each section exports its complete ZIP archive and Markdown/JSON guide. Polar downloads include both annotated PNG maps and point-coordinate CSV/JSON; ZIPs retain image/source metadata and notices. No automatic network requests or location transmission are added.

## Scientific map derivation

NASA Mars Global Surveyor MOLA colour shaded relief is retrieved from ASU's public dataset: https://mars.asu.edu/data/mola_color/ . Each retrieved 30-degree tile is 7680 pixels square. Twelve north and twelve south tiles cover 60–90 degrees. The source distribution page's general resolution description differs from these PNG dimensions; processing uses the actual tile dimensions and the documented geographic tile extents.

Each original tile is averaged to 960 square pixels, producing a 32-pixel-per-degree geographic strip. A spherical polar stereographic projection samples that strip into a 1200-pixel view. Radius 516 pixels corresponds to 60 degrees latitude. 90E points right in both hemispheres; 0E points down in the north and up in the south. The source lacks populated data above 88 degrees, explicitly masked grey. No synthetic terrain is inserted. Maps are terrain context, not live cap outlines, visible-light images or a calibrated elevation-measurement tool.

USGS Gazetteer feature centres use the modern MOLA planetocentric east-positive block, rather than the older MDIM coordinates or west-positive alternate display. NASA supplies the fan observation's centre. Point markers are deliberately not feature polygons or predicted active-region boundaries. The exported CSV uses Mars coordinates, not Earth GPS.

`app/src/main/assets/atlas/map-provenance.json` records tile URLs, hashes and transformation. `tools/generate-polar-maps.py INPUT_TILE_DIRECTORY OUTPUT_DIRECTORY` reproduces the raster maps with Python, Pillow and NumPy after the listed source tiles have been retrieved. Kotlin `PolarProjection` supplies marker coordinates; independent cardinal/hemisphere tests protect east/west conventions.

## Data, rights and limitations

Image IDs, exact source/download URLs, dates, credits and SHA-256 values are in `atlas-images.json`; the delivered JPEGs preserve their source bytes. NASA/JPL media policy and USGS public-domain metadata are linked in `NOTICE.txt` and the app's general source notices. No NASA affiliation or endorsement is implied. Hubble and all instrument teams retain their credits.

Image dates are historical. Seasonal notes are tendencies, not forecasts. Hoods can obscure ice; apparent cap size depends on geometry. Small channels, pits, dunes, layers and moon surface features are spacecraft-scale targets. Strong radar returns do not uniquely identify liquid water. Moon origins and groove mechanisms are explicitly uncertain. New prose is English, following the owner's instruction not to change language behavior. This is a curated guide, not every published scientific result.

## Validation

Core suite: 68 tests, zero failures/errors, four optional HTTP skips. This includes the new polar projection checks. Release Kotlin compilation passed. Final release/device verification is recorded in RELEASE-1.1.md after the maps are packaged.

## More-page polish

All primary More actions, including downloads, import, source notices and the language selector trigger, share a full-width 80dp action row scaled with the system font size, matching icons, padding and rounded borders. The language choices and persistence behavior are unchanged. About is the final More item and uses a soft-orange highlight in normal mode, with a red-only equivalent in night mode. Settings are grouped in a card.
