# Changelog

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
