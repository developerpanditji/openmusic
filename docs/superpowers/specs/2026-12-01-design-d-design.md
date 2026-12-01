# OpenBeat 1.1: Design D (spec)

## Intent

Make OpenBeat much better to look at and use, based on mockup **D** (A "Glow" look combined
with B "Crate" shortcuts). Friends use it as an APK, and the project may be shown on GitHub.

## Decided by the owner

- Design D layout: Home, Search with a song menu, Player with the queue.
- **Light mode uses the Lilac colours. Dark mode uses the Ember colours.**

## Proposed in this plan (change any of these before approving)

- The app follows the phone's light/dark setting. The Home settings button lets you pick
  System, Light or Dark.
- Player and mini player use the scheme colours. They are **not** tinted from album art.
- **Lyrics is not in 1.1.** It needs its own service (LRCLIB) and gets a separate plan, so no
  Lyrics button is shown yet.
- Resume position and 15-second skip (design C) are not included.
- "Library" tab holds Liked songs only.
- Home tiles: Liked songs, up to 3 most-played songs, up to 2 most-played artists.

## Screens

| Screen | Contents |
|---|---|
| Home | Greeting, settings button, chips (Bhajan, Punjabi, Lo-fi, Workout), up to 6 tiles, Recently played (up to 20). First run shows the Liked songs tile and "Songs you play will appear here." |
| Search | Search field, recent searches (up to 8), results with a three-dot menu, Load more, errors with Retry |
| Song menu | Play now, Play next, Add to queue, Like / Remove like, More by this artist |
| Library | Liked songs, same rows and menu |
| Player | Close, source label, song menu, artwork, title, like, seek bar, previous / play / next, Sleep and Share, Up next preview |
| Queue sheet | Swipe up or tap Up next: all songs, tap to jump, drag to reorder, remove |
| Sleep timer | Off, 15, 30, 60 minutes, End of song |
| Bars | Floating mini player (with progress line) above a floating Home / Search / Library bar |

## Goals

- Everything that works in 1.0 still works, and liked songs survive the update.
- Readable in both modes: text contrast at least 4.5:1, touch targets at least 44 dp.
- Usable on small screens and with large font sizes.

## Non-goals

Lyrics, downloads, playlists, radio auto-queue, trending, equalizer.

## Approaches considered

1. **Rebuild screen by screen on the current code (chosen).** The player, search and storage
   already work on a real phone; each step stays installable.
2. Rewrite the UI with a navigation library and a database. More moving parts than a
   three-tab app needs.
3. Colours and bars only, features later. Quicker, but Home and the queue are most of D.

## Visual reference

Mockups (local, not committed): `design-mockups/project/` — `Mix*.dc.html` for layout,
`Lilac*.dc.html` and `Ember*.dc.html` for colours.
