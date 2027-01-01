# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Fixed

- Fixed a black screen on Vulkan when the graphics driver refuses the game's window. The game now says so and uses OpenGL from the next start, until the driver changes or you set the graphics API to OpenGL and back to Vulkan

## [1.6.1] - 2026-12-31

### Changed

- The Vulkan renderer copies the frame less on macOS, which helps most with High DPI on

## [1.6.0] - 2026-12-30

### Added

- New options from awruff's FPS mod, all off by default. They are in the video settings:
  - Display Decoupler, with shown frames, input polls and ten "on shown frames" options
  - No Pause Between Frames, Read the Clock Once and Only Send Changes
  - Rates for lighting setup, debug screen updates, tab list sorting and sidebar sorting
  - Toggles for sky, clouds, weather, particles and name tags, and an FPS counter

### Changed

- Less work per tick for particles and mobs that are moving

### Fixed

- Fixed a memory leak on Vulkan each time shaders were loaded again, for example after changing resource packs

## [1.5.1] - 2026-12-29

### Changed

- Vulkan sends every frame to the display again and leaves it to the driver to drop any

## [1.5.0] - 2026-12-28

### Added

- Experimental Vulkan renderer that runs the game's OpenGL calls through Vulkan. It is picked on its own on Apple silicon and on computers with a dedicated graphics card, and the game goes back to OpenGL if Vulkan can't start
- New Graphics API, Early Swapchain Acquire and Vulkan Frames In Flight options on the Polydium page in video settings
- New `-Dpolydium.disable` launch argument that turns off single features or mixins by name
- API: `PolydiumVulkan` and `PolydiumVulkanHooks` let other mods record Vulkan commands into the frame
- New `postPassSavings`, `endSkyBatching`, `skipEmptyVignette`, `soundReloadBackoff` and `nameStripFastPath` options in polydium.json, all on by default
- New Entity Distance slider on the Polydium page to draw entities only up to 8 to 120 blocks away. It defaults to vanilla

### Changed

- Raised the minimum Fabric Loader version to 0.19.5
- Fabric Language Kotlin is now required
- Pylon 0.3.2 or newer is now required, and Legacy LWJGL3 no longer works
- Lunar Client is not supported, and the game now stops at startup there with a message that says so
- The world border costs much less when it is too far away to see
- Post effects such as blur do less redundant work
- The End sky is drawn in one go when no shader pack is on, and the vignette is skipped while it is invisible
- SoundFix waits 5 seconds before it tries a broken audio device again, instead of retrying every tick
- Less work for each mob name check
- Vulkan no longer sends every single frame to the display where that is slow, which held back the FPS on some computers. It still sends more frames than the display can show

### Removed

- Removed the `glStateMirror` option

### Fixed

- Fixed OverflowParticles' no-clip option not working

## [1.4.47] - 2026-12-21

### Added

- New Polydium page in video settings to hide entities, block entities, the hand, the block outline, block breaking, the world border or the HUD
- New sliders on that page to update the lightmap, the fog color and the window size less often. They default to vanilla
- New `mainLoopSavings`, `lightingStateCache`, `tabListCaching`, `skipEmptyParticles` and `guiScaleCaching` options in polydium.json, all on by default

### Changed

- Lower input delay with an FPS limit: mouse and keyboard are read again right before each frame starts
- Less work per frame for sound position updates, the player wall check, the unused Twitch overlay, GUI scale, item and entity lighting, the tab list and empty particle passes

### Fixed

- Fixed no terrain drawing when another mod (like Rescale) sets the camera projection itself

## [1.4.46] - 2026-12-17

### Changed

- HUD cache now only redraws the parts of the screen that have HUD on them, and turns itself off when it measures slower than drawing the HUD normally
- Argentum direct rendering is now on by default, except on macOS
- Faster sidebar scoreboard rendering
- Reduced memory allocations when ticking and rendering entities and the HUD

### Fixed

- Glass HUD elements now show the HUD under them while F3 is open
- Unknown keys in polydium.json are no longer removed on save

## [1.4.30] - 2026-12-05

### Fixed

- Fixed the F3 screen flickering over the pause menu when the HUD cache is on

## [1.4.23] - 2026-11-25

### Added

- Initial release
