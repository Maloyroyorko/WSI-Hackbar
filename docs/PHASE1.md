# Phase 1 — M00–M04

| Milestone | Source status | Verification and remaining work |
|---|---|---|
| M00 | Local Git repository, CC0 original code, requirements and credit | Repository: Maloyroyorko/WSI-Hackbar; existing CC0 license retained |
| M01 | Gradle project, CI workflow, Android manifest and hybrid design | Android build/lint and CI execution pending available SDK/remote |
| M02 | Original monochrome UI, WSI logo, hamburger menu and separate screens | Requires emulator/device visual review |
| M03 | HTTPS browser, bookmarks, find, bundled practice, local source and imported link viewing | Device integration testing pending; remote source/link inspection excluded from Phase 1 |
| M04 | Swipeable editor title, horizontal chips, previous/next and local editors | Device gesture and rotation testing pending |

The project is a source checkpoint, not an installable release. Final Phase 1 acceptance requires Gradle compilation, lint and a device smoke test.

## Manual smoke test

1. Install the verified debug APK, launch and confirm the WSI logo, name and top-right menu.
2. Open the bundled practice page. Find "Demo", open source and view the local link label.
3. Navigate to an HTTPS page; check back, forward, reload, save/remove bookmark.
4. Open HackBar, enter a local draft, switch categories with swipe or previous/next, return and confirm the draft.
5. Open Encoder, format a JSON sample, test invalid input; check dark/light.
6. Import a small HTML file; ensure source is selectable text and link labels are not executed.
7. Open a future module and confirm that its screen identifies it as not implemented.
8. Rotate and reopen; confirm layout, bounded workspace state and no crashes.
