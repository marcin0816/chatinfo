<p align="center">
  <a href="docs/images/chatinfo.png"><img src="docs/images/banner-en.webp" width="100%" alt="ChatInfo — Custom chat commands for Paper. Edit in-game and preview colors and placeholders before saving."></a>
</p>
<p align="center">
  <strong><a href="https://github.com/marcin0816/chatinfo/releases/download/v1.4/ChatInfo-1.4.jar">Download ChatInfo 1.4</a></strong> &nbsp;|&nbsp;
  <a href="#create-your-first-command">How to use</a> &nbsp;|&nbsp;
  <a href="CHANGELOG.md">What's new</a> &nbsp;|&nbsp;
  <a href="https://github.com/marcin0816/chatinfo/releases/tag/v1.3">Previous release (1.3)</a>
</p>
<p align="center">
  <a href="https://github.com/marcin0816/chatinfo/releases/latest"><img alt="Latest release" src="https://img.shields.io/github/v/release/marcin0816/chatinfo?label=release&amp;color=038aba"></a>
  <a href="#compatibility"><img alt="Paper 1.21.4–26.4" src="https://img.shields.io/badge/Paper-1.21.4%E2%80%9326.4-0b859f"></a>
  <a href="#compatibility"><img alt="Plugin bytecode: Java 21" src="https://img.shields.io/badge/Bytecode-Java_21-7065c2"></a>
  <a href="https://docs.papermc.io/paper/getting-started/#requirements"><img alt="Paper 26.1+ requires Java 25 or newer" src="https://img.shields.io/badge/Paper_26.1%2B-Java_25%2B-e76f34"></a>
  <a href="#formatting-and-placeholders"><img alt="Optional PlaceholderAPI" src="https://img.shields.io/badge/PlaceholderAPI-optional-6254c2"></a>
  <a href="#license"><img alt="MIT License" src="https://img.shields.io/badge/License-MIT-468b50"></a>
</p>
<p align="center">
  <strong>English</strong> &nbsp;|&nbsp; <a href="README.pl.md">Polski</a> &nbsp;|&nbsp; <a href="README.pt-BR.md">Português (BR)</a>
</p>
<p align="center">
  <a href="#screenshots">Screenshots</a> · <a href="#install-or-upgrade">Installation</a> · <a href="#languages">Languages</a> · <a href="#commands">Commands</a> · <a href="#configure-a-command">Configuration</a> · <a href="#build-from-source">Build</a> · <a href="https://github.com/marcin0816/chatinfo/issues/new">Report a bug</a>
</p>

## Screenshots

**ChatInfo** lets you create commands like `/rules`, `/discord` and `/vip` on a Minecraft Paper
server. Here's the [example `/community` command](#configure-a-command) in the editor and in chat,
captured in Minecraft 26.4.

![Spyglass preview with a player name, online count, Discord link and rules](docs/images/en/preview.webp)

| Edit an individual line | Run the command in chat |
|:---:|:---:|
| ![Paper item showing edit, delete and move controls](docs/images/en/editor.webp) | ![The formatted output of /community](docs/images/en/chat.webp) |

## Install or upgrade

1. Stop the server. If upgrading, back up `plugins/ChatInfo/config.yml`.
2. Put `ChatInfo-1.4.jar` directly in `plugins/`, replacing the previous ChatInfo JAR.
3. Start the server and run `/chatinfo list` as an operator.

**Upgrading from 1.3?** Keep your configuration. The new settings default to English
and 10 commands per player per second. To change either, add the following at the top
level of `plugins/ChatInfo/config.yml` and run `/chatinfo reload`:

```yaml
language: en
max-commands-per-second: 10
```

### Compatibility

| Component | Requirement |
|---|---|
| Supported server versions | **Paper 1.21.4–26.4** (inclusive). Built against the Paper 1.21.4 API. |
| Plugin bytecode | ChatInfo targets Java 21. |
| Server runtime | Use Java 21 for Paper 1.21.4–1.21.11. **Paper 26.1+ requires Java 25 or newer.** See the [PaperMC requirements](https://docs.papermc.io/paper/getting-started/#requirements). |
| PlaceholderAPI | Optional. Install it and the relevant expansions for additional placeholders. |

ChatInfo 1.4 was tested on **Paper 26.4 build 67 (alpha)** with **Java 25** and **PlaceholderAPI 2.12.3**.

## Create your first command

1. Run `/chatinfo create welcome` in-game.
2. Click the **feather**, then type `<gold>Welcome, <yellow>%player_name%</yellow>!` in chat.
3. Hover over the **spyglass**. You'll see your name and the formatted greeting.
4. Click the **emerald** to save, then try `/welcome`.

The preview uses the same formatting as the live command. It never saves the draft,
sends it to other players or starts a cooldown.

| Editor control | Action |
|---|---|
| Feather | Add a line via chat |
| Paper | Hover to preview one line. Left-click to edit, right-click to delete. |
| Shift + click on paper | Left moves the line up, right moves it down. |
| Spyglass | Click to refresh. For drafts longer than nine lines, left-click for the next preview page and right-click for the previous one. |
| Arrows | Browse editor pages of 27 lines, independently of the preview. |
| Emerald | Save changes and close |
| Barrier or Esc | Discard the draft |

Chat input expires after two minutes. If another admin edits the same messages first,
ChatInfo asks you to reopen the editor so you don't overwrite their changes.

## Languages

Set `language` in `plugins/ChatInfo/config.yml` and run `/chatinfo reload`.
The setting applies to the whole server, including help, menus, chat prompts and ChatInfo logs.

| Language | Setting | Cancel chat input |
|---|---|---|
| English (default) | `language: en` | `cancel` |
| Polski | `language: pl` | `anuluj` |
| Português (Brasil) | `language: pt-BR` | `cancelar` |

`cancel` works in every language. Missing or unsupported language codes fall back to English.
The original descriptions and messages for `/info`, `/rules` and `/vip` follow the selected
language. Once you customize a message list, ChatInfo keeps that entire list as written.
Custom `reload-message`, `no-permission-message` and `cooldown-message` values take precedence
over translations. Use `{time}` for the remaining seconds in a custom cooldown message.

See the [default configuration](src/main/resources/config.yml) and the [Brazilian Portuguese example](src/main/resources/examples/config-pt-BR.yml) with `/servidor`, `/regras` and `/vip`.

## Commands

Operators have access by default. Grant `chatinformator.admin` to other administrators.

| Command | Action |
|---|---|
| `/chatinfo` | Show help |
| `/chatinfo list` | Show registered names, aliases, descriptions, permissions and cooldowns |
| `/chatinfo create <name>` | Open a new draft in-game |
| `/chatinfo edit <name>` | Edit an existing command in-game |
| `/chatinfo delete <name>` | Delete a command and its aliases |
| `/chatinfo setperm <name> [permission]` | Require a permission, or omit it to make the command public |
| `/chatinfo reload` | Reload the configuration and language without restarting Paper |

Players can use the commands defined in the configuration. If another plugin already owns
`/info`, use `/chatinfo:info`. Check `/chatinfo list` for the registered name.

<details>
<summary>View the in-game help screen</summary>

![ChatInfo admin commands and descriptions in chat](docs/images/en/help.webp)

</details>

## Configure a command

Add `community` under the existing `commands:` section and run `/chatinfo reload`.
Replace the example URL with your own invite.

```yaml
commands:
  community:
    description: "Community links"
    aliases: [discord]
    cooldown: 5
    permission: ""
    messages:
      - "<gradient:#43F3D0:#39AFFF><bold>━━━  ChatInfo  ━━━</bold></gradient>"
      - "<white>Welcome, <yellow>%player_name%</yellow>!"
      - "<gray>Players online: <green>%server_online%"
      - "<aqua><click:open_url:'https://example.com/discord'><underlined>Join our Discord</underlined></click>"
      - "<gray>Server rules: <gold>/rules"
```

- **Names:** use 1–64 lowercase letters, digits, `_` or `-`. `chatinfo` is reserved.
- **Permissions:** `""` makes the command public. Set a permission such as `chatinfo.vip` to restrict access.
- **Cooldown:** seconds between uses per player. Aliases share the same cooldown. Set `0` to disable it.
- **Request limit:** `max-commands-per-second` covers all ChatInfo commands and aliases, including `/chatinfo`. Extra requests are ignored. Set `0` to disable this limit.

### Formatting and placeholders

Use [MiniMessage](https://docs.advntr.dev/minimessage/format.html) or legacy `&` codes on each line.
For example, `<#FF5500>News</#FF5500>` sets a hex color and `&6&lNews` produces bold gold text.

`%player_name%` and `%server_online%` work out of the box for players.
[PlaceholderAPI](https://www.spigotmc.org/resources/placeholderapi.6245/) takes precedence
when an expansion resolves a token. Unknown tokens stay visible. Expansion results support
legacy colors; only the configured template can create MiniMessage tags and click actions.

## Build from source

Use **JDK 25** and the included Gradle wrapper. Run `.\gradlew.bat build` on Windows
or `sh ./gradlew build` on Linux and macOS. The build runs the tests and writes
`build/libs/chatinfo-1.4.jar`.

## License

Released under the [MIT License](https://opensource.org/license/mit/).
