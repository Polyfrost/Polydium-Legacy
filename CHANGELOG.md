# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Changed

- Raised the minimum Fabric Loader version to 0.19.5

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
