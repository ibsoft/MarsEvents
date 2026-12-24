# MarsEvents branding artwork

Generated with the built-in image_gen tool on 24 December 2026. Project copy: app/src/main/res/drawable-nodpi/mars_brand.png. This is illustrative branding for the splash screen and launcher icon, not an observational image or scientific surface map. The observing simulator continues to use its separately attributed scientific geometry and licensed texture.

## Final prompt

Use case: logo-brand. Asset type: premium Android app icon and splash-screen planet artwork for MarsEvents. Create one exquisite, highly detailed, photorealistic-looking Mars globe, isolated on a genuinely transparent background. Square composition. The complete circular planet is centered and occupies about 76 percent of the square width, with generous clear space around every edge. Recognizable rusty orange Mars, intricate natural dusty terrain, dark charcoal-brown albedo markings, a restrained small pale polar cap, realistic spherical shading. Warm sunlight from upper left; about 85 percent illuminated, a softly receding dark lower-right limb. Rich copper highlights and deep burgundy shadows, crisp silhouette, tactile geological detail that remains recognizable at small icon sizes. Elegant and cinematic but credible, not a cartoon. This is branding artwork, not a scientific map. No text, letters, logos, stars, orbital rings, spacecraft, added planets, borders, badge, square background, lens flare, or watermark. Preserve true transparency outside the globe and a very restrained soft edge.

## Native integration

AndroidX core-splashscreen 1.2.0, Apache-2.0; publisher POM evidence is recorded in runtime-dependencies.json. Native starting theme shows the Mars image while local preferences load. The exit fades for 220 ms only when system animations are enabled. Adaptive launcher icons have a Mars image and an Android 13 monochrome variant. Red observing mode has a tinted launch drawable and tinted in-app brand art. Generated branding is kept separate from the licensed scientific surface texture.

## Verification

Build and lint passed (zero errors, 48 existing/style/localization/dependency warnings); 58 core tests, zero failures/errors, three optional HTTP simulation skips. Portrait, landscape, 150% font scale and red-mode screenshots inspected on API 35. Native splash image observed. APK v2 signature verified. Installed on Xiaomi 2412DPC0AG / API 37 with explicit user authorization; MainActivity launched successfully in 989 ms (single cold-launch sample, not a performance percentile). No app data cleared. Complete application/release gates remain in SITE-PARITY.md.
