## Unreleased changes
- The world border costs much less when it is too far away to see
- Post effects such as blur do less redundant work
- The End sky is drawn in one go, and the vignette is skipped while it is invisible
- SoundFix waits 5 seconds before it tries a broken audio device again, instead of retrying every tick
- Less work for each mob name check and each check for spectator mode
- Fix item physics (O-ItemPhysicLite) slowly using more memory with every dropped item
- New `postPassSavings`, `endSkyBatching`, `skipEmptyVignette`, `soundReloadBackoff`, `nameStripFastPath` and `playerInfoCaching` options in polydium.json, all on by default

## 1.4.47
- Lower input delay with an FPS limit: mouse and keyboard are read again right before each frame starts
- Less work per frame for sound position updates, the player wall check, the unused Twitch overlay, GUI scale, item and entity lighting, the tab list and empty particle passes
- New Polydium page in video settings to hide entities, block entities, the hand, the block outline, block breaking, the world border or the HUD
- New sliders on that page to update the lightmap, the fog color and the window size less often. They default to vanilla
- Fix no terrain drawing when another mod (like Rescale) sets the camera projection itself
- New `mainLoopSavings`, `lightingStateCache`, `tabListCaching`, `skipEmptyParticles` and `guiScaleCaching` options in polydium.json, all on by default

## 1.4.46
- HUD cache now only redraws the parts of the screen that have HUD on them, and turns itself off when it measures slower than drawing the HUD normally
- Glass HUD elements now show the HUD under them while F3 is open
- Argentum direct rendering is now on by default, except on macOS
- Faster sidebar scoreboard rendering
- Reduced memory allocations when ticking and rendering entities and the HUD
- Unknown keys in polydium.json are no longer removed on save
