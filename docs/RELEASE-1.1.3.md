# MarsEvents 1.1.3

Spacing: missing vertical arrangements in composite page sections now use 12 dp gaps between buttons, text, graphs and cards. Related text inside formerly unspaced cards and altitude-chart captions uses 8 dp gaps. Export status is grouped with its button. More download headings and notes, community export groups, atlas introductions, NASA position refresh and equipment framing have explicit spacing. Existing button sizes and compact actions are preserved.

Startup: retain the Mars image and add prominent MarsEvents lettering, a decorative star field/orbit and credited MRO/MAVEN/Perseverance artist-concept panels and an Ingenuity flight-model photograph. Images are bundled offline. The native Android icon splash transitions into the branded screen, which dismisses automatically after 2.8 seconds, without a Close button. Saved recreation state avoids repeating it on rotation. Red night mode tints all imagery. Source URLs and credits are in SOURCE-NOTICES.txt.

IBSoft is omitted from the splash; About retains the owner details. Startup connectivity is silent when validated internet is available; offline or captive-portal states show a translated notice.

No scientific calculations, saved data or language behavior changed.

Second spacing pass: added gaps in city-search and time dialogs, reminder quiet-hour inputs, chip groups, compact editor action rows and source/atlas headers. Label/switch rows are vertically aligned; time input can scroll at large font sizes. Community dialog respects system bars.

Verification so far: three existing atlas/display tests passed, including file save and graph rendering; online splash shows no toast; offline emulator launch shows the no-connection toast and networking was restored. Screenshots reviewed for chart captions and the final four-mission splash.

Final verification: release assemble/lint passed (zero errors), corrected equipment UI test passed (18.357 seconds); three atlas/display tests passed (54.571 seconds). The equipment test was updated to scroll the lazy list to its offscreen entry before clicking. Installed in place on Xiaomi, versionCode 9 / 1.1.3, non-debuggable; installed SHA-256 matches 602139246f7c349be1426a1906a3ed754515a145af26b69261a80b6fea22105b.
