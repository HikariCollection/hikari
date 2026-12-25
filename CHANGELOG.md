# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [0.0.8] - 2026-12-25

### Added

- **Backup contents** preview summary card on the Restore backup screen showing decoded entry, chapter, bookmark, note, category, hidden manga, source, settings, and extension store counts before restoring.
- Live search in the Browse **Sources** and **Migrate** tabs matching source name, language, and ID.
- Reader **Go to page** dialog triggered by tapping page numbers in the chapter navigator slider.
- Category management title counts per category, non-empty category delete warnings, and persisted sorting (`Title (A-Z)`, `Title (Z-A)`, `Most titles`, `Fewest titles`).
- Migration manga picker live search, selection-mode toolbar (`Search`, `Select all`, `Select inverse`), source title count badge, and sort options (`Title (A-Z)`, `Title (Z-A)`, `Date added (newest)`, `Date added (oldest)`).
- Download Queue live search, failed download indicators and recovery actions (per-item **Retry**, plus **Retry failed** and **Clear failed** in the overflow menu), and a confirmation dialog before **Cancel all**.
- Live search (`SearchToolbar`) and single-selection chapter bookmark note editing on the Updates screen.
- History date-range (`All`, `Today`, `7 days`, `30 days`) and `In library` filter chips below the History toolbar.
- Manga chapter list quick-scroll action in `ChapterHeader` (jumps to the next unread chapter or falls back to the last read chapter) and a **Chapter notes** tri-state filter persisted with chapter settings.
- Library **Notes** tri-state filter in the Library filter sheet, plus **Not started**, **Downloaded**, and **Completed** filter chips in the Random Manga Picker.
- Expanded Statistics with a **Bookmarks & notes** summary card, a **Status** breakdown card, and **7-day / 30-day** reading totals with daily average pace in **Reading activity**.
- In-reader series notes via the Reader top bar overflow menu (`Notes`), plus chapter bookmark note editing directly from the in-reader chapter list while keeping filters and scroll position intact.
- In-reader chapter list in Pager and Webtoon modes. Open it from the bottom bar to find the current chapter, search, filter by unread or bookmarked, optionally show skipped chapters, and toggle bookmarks. The list shows reading progress, bookmark notes, and download status. Jumping to an unread chapter resumes saved progress; jumping to a read chapter starts at page one.

### Changed

- Bookmarks & Notes and Hidden Manga use the same fast-scrolling lists as History. Bookmarks filters sit below the toolbar and hide during selection. Hidden Manga can invert selection within the current filter.
- Statistics remembers the chart range and selected bar, uses local date ordering, and labels chapter counts. History and Bookmarks exports now remember the selected format across rotation.
- The metadata editor explains why a blank title cannot be saved. Long chapter note titles leave room for editing, and tapping a Random Manga Picker cover opens details.
- Source Browse keeps **Show hidden** beside **Filter** instead of repeating it in the filter dialog.
- External deep links now open through allowlisted intents. Updated application-scoped dependencies, WebView compatibility checks, fast-scroller accessibility, count plurals, Android backup rules, and lint error checks.

### Fixed

- Edit notes header jumping on launch when the soft keyboard opens.

## [0.0.7] - 2026-12-03

### Added

- `Hidden manga` overflow shortcuts in Sources and Source Browse toolbars, plus a direct `Show hidden` filter chip in Source Browse and Global Search.
- `Hide` / `Unhide` overflow action with `Undo` snackbar on the Manga detail screen.
- Long-press Hide/Unhide toggle with haptic feedback and `Undo` snackbar in Global Search.
- Tap-to-open Manga detail, `Undo` snackbar on unhide, source filter chips, and sort menu (`Newest first`, `Oldest first`, `Title (A-Z)`) in the Hidden manga screen.

### Changed

- Replaced the bottom-expanding chapter search field in the Manga detail chapter header with an inline left-aligned search input matching the Library search bar.

### Fixed

- Preserved bookmark notes on duplicate chapter entries during backup restore.

### Removed

- WebGPU reader viewer (`webgpuviewer` dependency, `Use high quality renderer` toggle, WGSL filter/sampler shader settings, `DownloadStream` progressive streaming, and WebGPU cover viewer), returning exclusively to the standard `PagerViewer` and `WebtoonViewer` while retaining `imagedecoder` for AVIF/JXL/HEIF image decoding.

## [0.0.6] - 2026-11-25

### Added

- Chapter bookmark notes (memos) allowing users to attach custom text notes to bookmarked chapters, previewed directly on the chapter item badge, editable from the chapter selection bottom bar, note badge tap, or Reader top bar, and preserved across source syncs and chapter re-uploads.
- Inline expandable chapter search in the Manga detail chapter header matching chapter titles, numbers, scanlators, and bookmark notes.
- Interactive Random Manga Picker dialog in the Library overflow menu with cover preview, non-repeating re-roll, quick filter chips (`Unread`, `Started`, `All categories`), and direct Resume/Start reading launch.
- Cross-library Bookmarks & Notes Hub accessible from More and the Library overflow menu with search, category/note/library filters, recent/title sorting, inline note editing, multi-select unbookmarking with optional note cleanup, and Markdown/JSON export.
- Reading history export to RFC-4180 compliant CSV or structured JSON via system share sheet from the History screen top bar.

### Changed

- Enhanced library search query parsing with lenient whitespace tolerance around comparison operators and key-value colons.

### Fixed

- Hardened library search AST parser against force-unwrap crashes, unmatched parenthesis recovery, trailing OR simplification, and empty query normalization.

### Removed

- Reader vertical edge swipe brightness gesture and brightness HUD.

## [0.0.3] - 2026-11-18

### Added

- Opt-in toggle on the restore backup screen to run a library update after restore completes.
- Notification and detail log (`hikari_update_skipped.txt`) listing library manga skipped during updates grouped by reason.

### Changed

- Improved Global Search source filter chips (`Pinned` / `All`) to preserve fetched results in memory and apply against the active query without submitting unsubmitted search-bar edits.

### Fixed

- Preserved duplicate-read status and latest removed `dateFetch` in `SyncChaptersWithSource`, and avoided skipping the first chapter in `GetNextChapters` when the anchor chapter is missing.
- Guarded download store queue restoration against mismatched chapter-manga entries and malformed JSON payloads in `DownloadStore`.
- Decoupled `DownloadStore` and `Downloader` initialization coroutines for pure JVM unit testability.
- Deduplicated incoming category names in `CategoriesRestorer` and category assignments in `MangaRestorer` during backup restore.
- Decoupled WorkManager task scheduling in `PreferenceRestorer` for pure JVM unit testability.
- Hardened JSON metadata (`memo`) deserialization in `ByteArray.toJsonObject()` against corrupt, malformed, or empty payloads with safe fallback to `JsonObjectEmpty`.
- Deduplicated favorite and read non-favorite candidates by ID during backup creation in `BackupCreator`.
- Guarded `TrustExtension.isTrusted` against empty signature lists and `ExtensionStoreService` against cyclic `index_v2` redirects and missing store extension lists.
- Fixed continuous read prefix calculation in `AddTracks` when unnumbered/special chapters exist, and persisted updated progress to local storage.
- Hardened tracker interactors (`TrackChapter`, `RefreshTracks`) and `DelayedTrackingStore` against unsafe conversions, background task scheduling coupling, and malformed queue entries.

## [0.0.2] - 2026-11-12

### Added

- Standalone extension repository support compiling against `app.hikari:source-api:1.1`.
- Official Hikari extension repository integration with pre-trusted signer verification.
- Direct navigation shortcut from empty sources screen to extensions tab.
- Safeguarded `DelegateLastClassLoader` delegation for extension loading.
- Customizable reader page transition animations (`Book curl`, `Depth`, `Fade`, `Cube`) for `PagerViewer`.
- Reader vertical edge swipe brightness gesture (`Left`, `Right`, or `Off`) with a Material 3 brightness HUD.
- Source browsing multi-selection mode on long-press with Favorite and Hide/Unhide actions, `Show hidden items` source filter, Global Search filtering, and a `Hidden manga` management screen in Browse settings.
- Hidden manga backup and restore in `.hkbackup` files with dedicated options toggles, additive merge handling, and source metadata preservation.

### Changed

- Migrated extension library versioning to Hikari-native 1.1 format.
- Re-enabled the in-app updater for `HikariCollection/hikari` releases with 6-hour check throttling and fixed semantic version comparison.

### Removed

- In-app built-in sources (`source-builtin`) in favor of official signed extensions.
- Chapter release prediction and the Upcoming releases screen.
- Legacy app themes and remaining Firebase/Crashlytics leftovers.

## [0.0.1] - 2026-11-05

### Added

- Initial release of Hikari.
- Dedicated `.hkbackup` backup creation format.
- Backward-compatible restore support for legacy `.tachibk` backups.
- Material 3 dynamic Monet theming alongside standard default theme.
- Native ComicInfo metadata schema tags for Hikari (`hk:PublishingStatusHikari`, `hk:Categories`, `hk:SourceHikari`).
- Support for stripping `Hikari: ` prefix in extension titles alongside legacy `Tachiyomi: `.

### Changed

- Rebranded and refactored codebase from Mihon into `app.hikari`.
- Relocated database schema persistence to `hikari.db`.
- Standardized extension source API under `app.hikari.source`.
- Streamlined theme selection to Default and Dynamic (Monet) color schemes.
- Migrated default theme and color scheme tokens to `HikariColorScheme` (`@color/hikari_*`).
- Replaced legacy `Widget.Tachiyomi.*` styles with `Widget.Hikari.*`.
- Updated Samsung S-Pen Air Action action identifiers from `tachiyomi_*` to `hikari_*`.
- Switched `DirectionalViewPager`, `unifile`, and `subsampling-scale-image-view` dependencies to `HikariCollection` forks.
- Transferred repository URLs and remote endpoints to `HikariCollection/hikari`.
- Replaced legacy Tachiyomi class references in ART Ahead-of-Time baseline and startup profiles with `app.hikari`.
- Configured dedicated AniList OAuth application client credentials.
- Increased More screen branding logo header size.

### Removed

- Upstream telemetry, Firebase analytics, and proprietary crash reporting.
- Built-in updater mechanisms and background update polling services.
- Fastlane automations and upstream CI workflow configurations.
- Unused color themes (Catppuccin, Tokyo Night, Green Apple, Lavender, Midnight Dusk, Monochrome, Nord, Strawberry Daiquiri, Tako, Teal Turquoise, Tidal Wave, Yin & Yang, and Yotsuba).
- Legacy Tachiyomi XML tags and fallback deserialization from ComicInfo.
