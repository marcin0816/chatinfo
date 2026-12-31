# Changelog

## [2.0-fix / v2.0-fix-language](https://github.com/marcin0816/chatinfo/releases/tag/v2.0-fix-language) — 2026-12-31

### Full localization of MOTD features (English, Polish, Brazilian Portuguese)

- Add the missing Brazilian Portuguese (`pt-BR`) translations for the MOTD editor (`/chatinfo motd`), `/chatinfo` help entries (`motd`, `version`), chat prompts and MOTD GUI labels. In 2.0 these strings fell back to English through the language default settings.
- Localize `/chatinfo version` labels and the compatibility `/motdx` command feedback, help, permission messages and info/preview labels in all three languages (`en`, `pl`, `pt-BR`).
- Verify full non-example language-key parity across `en.yml`, `pl.yml` and `pt-BR.yml` (107 shared keys) and test all three languages for the MOTD GUI card labels, `/chatinfo version`, `/motdx info` and localized cancel keywords (`cancel`, `anuluj`, `cancelar`).

**Supported versions: Paper 1.21.4–26.4 (inclusive).** Java 21 bytecode; Paper 26.1+ requires Java 25+. Tested on Paper 26.4.1 build 90 with Java 25 and PlaceholderAPI 2.12.3.

[Full comparison with 2.0](https://github.com/marcin0816/chatinfo/compare/v2.0...v2.0-fix-language)

## [2.0](https://github.com/marcin0816/chatinfo/releases/tag/v2.0) — 2026-12-31

### ChatInfo and MotdX in one plugin

- Merge the **MotdX** functionality into **ChatInfo**: animated server-list MOTD, icon cycling, ActionBar animations, time-based schedules, full/whitelist/low-player/maintenance conditions and AuthMe premium detection now live in ChatInfo.
- Use one JAR (`ChatInfo-2.0.jar`) and one configuration file (`plugins/ChatInfo/config.yml`): ChatInfo `commands:` and the MOTD sections (`motds`, `animation`, `icons`, `actionbar`, `schedules`, `conditions`, `premium-check`) are kept together.
- Add an in-game MOTD frame editor with `/chatinfo motd`: browse and preview frames, add frames (line 1 and line 2 in chat), edit line 1 with left-click, edit line 2 with right-click, move with Shift-click, delete with `Q`, and save with the emerald. The GUI strings are translated in English and Polish.
- Keep the legacy `/motdx` subcommands (`reload`, `maintenance`, `preview`, `info`, `set`) working alongside `/chatinfo`. `/motdx` remains available after `/chatinfo reload`.
- Add `/chatinfo version` showing the plugin version, MOTD frame count and animation mode.
- Register two PlaceholderAPI expansions: `chatinfo` (for example `%chatinfo_line1%`, `%chatinfo_line2%`, `%chatinfo_mode%`, `%chatinfo_maintenance%`, `%chatinfo_frames%`) and the legacy `motdx` alias with the same tokens.

### Fixes and Paper compatibility

- Register `/chatinfo` and `/motdx` programmatically. Paper plugins ignore YAML `commands` declarations in `paper-plugin.yml` and reject `JavaPlugin#getCommand` during startup; the previous MOTD startup check could throw `UnsupportedOperationException` and abort MOTD initialization.
- Preserve legacy `&` colors typed in the GUI chat input on Paper. `AsyncChatEvent` delivers an already styled Adventure `Component` where `&4` is a dark-red style, so `PlainTextComponentSerializer` dropped it before saving. Input is now serialized back to legacy codes and renders with the color intact.
- Support legacy `&` codes and MiniMessage tags on the same line and use the shared color renderer for the server-list MOTD, MOTD preview and ActionBar.
- Remove deprecated Bukkit `permissionMessage` and `setPermission` calls. Permissions and cooldowns are enforced inside the command handlers.
- Fix update checker comparisons so an older GitHub release (such as `1.4`) is never announced as a newer version than `2.0`.
- Move PlaceholderAPI builds to the official `https://repo.helpch.at/releases/` repository.

### Migration and compatibility

Stop Paper and back up your configurations **before upgrading**. Remove the standalone `MotdX` JAR (`motdx-*.jar`) from `plugins/` — ChatInfo 2.0 replaces both plugins.

1. Put `ChatInfo-2.0.jar` in `plugins/` (replacing the previous `ChatInfo` JAR) and start the server.
2. Existing ChatInfo `commands` keep working from `plugins/ChatInfo/config.yml`.
3. If your ChatInfo config does not yet contain `motds`, legacy settings from `plugins/MotdX/config.yml` are copied into it automatically (`update-checker` is pointed at the ChatInfo repository). Icons and `premium-used.txt` from `plugins/MotdX` are also copied into `plugins/ChatInfo` when not already present.

**Supported versions: Paper 1.21.4–26.4 (inclusive).** ChatInfo targets Java 21 bytecode and the Paper 1.21.4 API. Use Java 21 for Paper 1.21.4–1.21.11. **Paper 26.1+ requires Java 25 or newer.**

Tested on **Paper 26.4.1 build 90** with **Java 25** and **PlaceholderAPI 2.12.3** (startup, command execution, reloads and PlaceholderAPI expansion registration verified on a live Paper server, plus unit tests for both GUI editors and legacy color input). PlaceholderAPI is optional.

[Full comparison with 1.4](https://github.com/marcin0816/chatinfo/compare/v1.4...v2.0)

## [1.4](https://github.com/marcin0816/chatinfo/releases/tag/v1.4) — 2026-12-13

### In-game previews

- Hover over a paper item to see a formatted line and its editing shortcuts.
- Hover over the spyglass to preview the draft with your own placeholder values. Browse nine lines at a time without saving or starting a cooldown.
- Use `%player_name%` and `%server_online%` without extra expansions. PlaceholderAPI still takes precedence when available.

### Languages

- Switch between English (`en`, default), Polish (`pl`) and Brazilian Portuguese (`pt-BR`) with `language` and `/chatinfo reload`.
- Translate the editor, help, prompts, feedback, logs and unmodified example messages while keeping custom commands intact.
- Cancel chat input with `cancel`, `anuluj` in Polish or `cancelar` in Portuguese.
- Try the [Brazilian Portuguese configuration](https://github.com/marcin0816/chatinfo/blob/v1.4/src/main/resources/examples/config-pt-BR.yml) with `/servidor`, `/regras` and `/vip`.

### Command handling and editor fixes

- Preserve other plugins' commands and aliases. Use `/chatinfo list` to find alternatives such as `/chatinfo:info`.
- Keep the previous configuration and permissions active if a reload fails validation.
- Share cooldowns across aliases and keep active cooldowns through reloads. Add a configurable per-player request limit.
- Recheck permissions before saving, reject stale edits and expire unanswered chat prompts after two minutes.
- Treat placeholder results as text with legacy colors so expansions cannot inject MiniMessage click actions.

### Updating from 1.3

Stop Paper, back up `plugins/ChatInfo/config.yml`, replace the previous JAR in `plugins/` with
`ChatInfo-1.4.jar` and start the server. Existing configurations work without migration.
These optional top-level settings show the defaults:

```yaml
language: en
max-commands-per-second: 10
```

Run `/chatinfo reload` after changing the settings. Set the request limit to `0` to disable it.

**Supported versions: Paper 1.21.4–26.4 (inclusive).** ChatInfo targets Java 21 bytecode
and the Paper 1.21.4 API. Use Java 21 for Paper 1.21.4–1.21.11.
**Paper 26.1+ requires Java 25 or newer.** See the [PaperMC requirements](https://docs.papermc.io/paper/getting-started/#requirements).

Tested on Paper 26.4 build 67 (alpha) with Java 25 and PlaceholderAPI 2.12.3. PlaceholderAPI is optional.

[Full comparison with 1.3](https://github.com/marcin0816/chatinfo/compare/v1.3...v1.4)

## [1.3](https://github.com/marcin0816/chatinfo/releases/tag/v1.3)

Introduced the inventory editor, MiniMessage formatting, PlaceholderAPI integration,
command aliases, cooldowns and configuration reloads.
