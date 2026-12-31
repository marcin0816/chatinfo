<p align="center">
  <a href="docs/images/chatinfo.png"><img src="docs/images/banner-pl.webp" width="100%" alt="ChatInfo — Własne komendy czatu na Paper. Edytuj w grze i sprawdź kolory oraz placeholdery przed zapisem."></a>
</p>
<p align="center">
  <strong><a href="https://github.com/marcin0816/chatinfo/releases/download/v2.0-fix-language/ChatInfo-2.0-fix.jar">Pobierz ChatInfo 2.0</a></strong> &nbsp;|&nbsp;
  <a href="#pierwsza-komenda">Jak zacząć</a> &nbsp;|&nbsp;
  <a href="CHANGELOG.md">Co nowego</a> &nbsp;|&nbsp;
  <a href="https://github.com/marcin0816/chatinfo/releases/tag/v1.4">Poprzednia wersja (1.4)</a>
</p>
<p align="center">
  <a href="https://github.com/marcin0816/chatinfo/releases/latest"><img alt="Najnowsze wydanie" src="https://img.shields.io/github/v/release/marcin0816/chatinfo?label=wersja&amp;color=038aba"></a>
  <a href="#wymagania"><img alt="Paper 1.21.4–26.4" src="https://img.shields.io/badge/Paper-1.21.4%E2%80%9326.4-0b859f"></a>
  <a href="#wymagania"><img alt="Kod bajtowy wtyczki: Java 21" src="https://img.shields.io/badge/Bytecode-Java_21-7065c2"></a>
  <a href="https://docs.papermc.io/paper/getting-started/#requirements"><img alt="Paper 26.1+ wymaga Javy 25 lub nowszej" src="https://img.shields.io/badge/Paper_26.1%2B-Java_25%2B-e76f34"></a>
  <a href="#formatowanie-i-placeholdery"><img alt="Opcjonalne PlaceholderAPI" src="https://img.shields.io/badge/PlaceholderAPI-opcjonalne-6254c2"></a>
  <a href="#licencja"><img alt="Licencja MIT" src="https://img.shields.io/badge/Licencja-MIT-468b50"></a>
</p>
<p align="center">
  <a href="README.md">English</a> &nbsp;|&nbsp; <strong>Polski</strong> &nbsp;|&nbsp; <a href="README.pt-BR.md">Português (BR)</a>
</p>
<p align="center">
  <a href="#zrzuty-ekranu">Zrzuty ekranu</a> · <a href="#instalacja-i-aktualizacja">Instalacja</a> · <a href="#języki">Języki</a> · <a href="#komendy">Komendy</a> · <a href="#konfiguracja">Konfiguracja</a> · <a href="#kompilacja">Kompilacja</a> · <a href="https://github.com/marcin0816/chatinfo/issues/new">Zgłoś błąd</a>
</p>


> **ChatInfo 2.0** scala plugin MOTD (dawny MotdX) z komendami ChatInfo w jednym JAR-ze i jednym `config.yml`. Dodano edytor MOTD `/chatinfo motd` oraz `/chatinfo version`. Osobny MotdX nie jest już wspierany — przed aktualizacją zatrzymaj serwer i usuń stary `motdx-*.jar` z `plugins/`. Szczegóły po angielsku w [README.md](README.md#motd-module).

## Zrzuty ekranu

**ChatInfo** pozwala tworzyć komendy takie jak `/zasady`, `/discord` i `/vip` na serwerze Minecraft Paper.
Tak wygląda [przykładowa komenda `/community`](#konfiguracja) w edytorze i na czacie w Minecrafcie 26.4.

![Podgląd pod lunetą z nickiem gracza, liczbą osób online i linkiem do Discorda](docs/images/pl/preview.webp)

| Edycja pojedynczego wiersza | Wynik komendy na czacie |
|:---:|:---:|
| ![Kartka ze skrótami do edycji, usuwania i przenoszenia](docs/images/pl/editor.webp) | ![Kolorowa wiadomość po wpisaniu /community](docs/images/pl/chat.webp) |

## Instalacja i aktualizacja

1. Zatrzymaj serwer. Jeśli aktualizujesz plugin, zrób kopię `plugins/ChatInfo/config.yml`.
2. Wgraj `ChatInfo-2.0-fix.jar` bezpośrednio do `plugins/`, zastępując poprzedni plik JAR ChatInfo.
3. Uruchom serwer i jako operator wpisz `/chatinfo list`.

**Aktualizujesz z 1.3?** Zachowaj swój `config.yml`. Domyślnie plugin używa angielskiego
i pozwala graczowi wykonać do 10 komend na sekundę. Aby włączyć polski, dodaj te ustawienia
na początku `plugins/ChatInfo/config.yml`, poza sekcją `commands:`, i wpisz `/chatinfo reload`:

```yaml
language: pl
max-commands-per-second: 10
```

### Wymagania

| Składnik | Wymagania |
|---|---|
| Wspierane wersje serwera | **Paper od 1.21.4 do 26.4 włącznie**. Plugin korzysta z API Paper 1.21.4. |
| Kod bajtowy wtyczki | ChatInfo jest kompilowane do kodu bajtowego Javy 21. |
| Java na serwerze | Dla Paper 1.21.4–1.21.11 użyj Javy 21. **Paper od wersji 26.1 wymaga Javy 25 lub nowszej.** Zobacz [wymagania PaperMC](https://docs.papermc.io/paper/getting-started/#requirements). |
| PlaceholderAPI | Opcjonalne. Zainstaluj je z odpowiednimi rozszerzeniami, jeśli potrzebujesz dodatkowych placeholderów. |

ChatInfo 2.0 przetestowano na **Paper 26.4.1, kompilacja 90** z **Javą 25** i **PlaceholderAPI 2.12.3**.

## Pierwsza komenda

1. Wpisz w grze `/chatinfo create powitanie`.
2. Kliknij **pióro** i wpisz na czacie `<gold>Witaj, <yellow>%player_name%</yellow>!`.
3. Najedź na **lunetę**. Zobaczysz kolorowe powitanie ze swoim nickiem.
4. Kliknij **szmaragd**, aby zapisać komendę. Sprawdź ją, wpisując `/powitanie`.

Podgląd wyświetla wiadomości tak jak działająca komenda. Samo podejrzenie wersji roboczej
nie zapisuje zmian, nie wysyła wiadomości do innych graczy ani nie uruchamia czasu oczekiwania.

| Element edytora | Działanie |
|---|---|
| Pióro | Dodaj wiersz przez czat. |
| Kartka | Najedź, aby zobaczyć wiersz. LPM edytuje, PPM usuwa. |
| Shift + kliknięcie kartki | Shift + LPM przenosi wiersz wyżej, Shift + PPM niżej. |
| Luneta | Kliknij, aby odświeżyć. Powyżej dziewięciu wierszy LPM pokazuje następną stronę podglądu, a PPM poprzednią. |
| Strzałki | Przeglądaj strony edytora po 27 wierszy, niezależnie od podglądu. |
| Szmaragd | Zapisz zmiany i zamknij edytor. |
| Bariera lub Esc | Odrzuć wersję roboczą. |

Na wpisanie wiadomości masz dwie minuty. Jeśli inny administrator wcześniej zmieni te same
wiadomości, ChatInfo poprosi Cię o ponowne otwarcie edytora, aby zachować jego zmiany.

## Języki

Zmień `language` w `plugins/ChatInfo/config.yml` i wpisz `/chatinfo reload`.
Ustawienie dotyczy całego serwera: pomocy, menu, podpowiedzi, komunikatów i logów ChatInfo.

| Język | Ustawienie | Anulowanie wpisywania |
|---|---|---|
| Angielski (domyślny) | `language: en` | `cancel` |
| Polski | `language: pl` | `anuluj` |
| Portugalski (Brazylia) | `language: pt-BR` | `cancelar` |

Słowo `cancel` działa w każdym języku. Jeśli brakuje ustawienia lub kod języka jest
nieznany, ChatInfo używa angielskiego. Domyślne opisy i wiadomości `/info`, `/rules`
i `/vip` zmieniają język automatycznie. Po edycji listy wiadomości cała lista zachowuje
Twoją treść. Własne wartości `reload-message`, `no-permission-message` i `cooldown-message`
mają pierwszeństwo przed tłumaczeniami. W `cooldown-message` użyj `{time}` jako liczby pozostałych sekund.

Zobacz [domyślną konfigurację](src/main/resources/config.yml) i [przykład po portugalsku](src/main/resources/examples/config-pt-BR.yml) z komendami `/servidor`, `/regras` oraz `/vip`.

## Komendy

Operatorzy mają dostęp domyślnie. Pozostałym administratorom nadaj uprawnienie `chatinformator.admin`.

| Komenda | Działanie |
|---|---|
| `/chatinfo` | Wyświetla pomoc. |
| `/chatinfo list` | Pokazuje nazwy, aliasy, opisy, wymagane uprawnienia i czas oczekiwania. |
| `/chatinfo create <nazwa>` | Otwiera edytor nowej komendy w grze. |
| `/chatinfo edit <nazwa>` | Otwiera edytor istniejącej komendy. |
| `/chatinfo delete <nazwa>` | Usuwa komendę i jej aliasy. |
| `/chatinfo setperm <nazwa> [uprawnienie]` | Ustawia wymagane uprawnienie. Pomiń je, aby udostępnić komendę wszystkim. |
| `/chatinfo reload` | Przeładowuje konfigurację i język bez restartu serwera. |

Gracze korzystają z komend zdefiniowanych w konfiguracji. Jeśli inny plugin zajmuje `/info`,
wpisz `/chatinfo:info`. Właściwą nazwę znajdziesz na liście `/chatinfo list`.

<details>
<summary>Zobacz pomoc w grze</summary>

![Lista komend administracyjnych ChatInfo na czacie](docs/images/pl/help.webp)

</details>

## Konfiguracja

Dodaj `community` w istniejącej sekcji `commands:`. Zastąp przykładowy link własnym
zaproszeniem na Discorda i wpisz `/chatinfo reload`.

```yaml
commands:
  community:
    description: "Społeczność"
    aliases: [discord]
    cooldown: 5
    permission: ""
    messages:
      - "<gradient:#43F3D0:#39AFFF><bold>━━━  ChatInfo  ━━━</bold></gradient>"
      - "<white>Witaj, <yellow>%player_name%</yellow>!"
      - "<gray>Gracze online: <green>%server_online%"
      - "<aqua><click:open_url:'https://example.com/discord'><underlined>Dołącz do Discorda</underlined></click>"
      - "<gray>Regulamin serwera: <gold>/rules"
```

- **Nazwa:** od 1 do 64 znaków. Używaj małych liter, cyfr, `_` i `-`. Nazwa `chatinfo` jest zarezerwowana.
- **Uprawnienie:** `""` udostępnia komendę wszystkim. Wpisz np. `chatinfo.vip`, aby ograniczyć dostęp.
- **Czas oczekiwania:** `cooldown` to odstęp w sekundach między użyciami komendy przez jednego gracza. Obejmuje też aliasy. Wartość `0` wyłącza oczekiwanie.
- **Limit komend:** `max-commands-per-second` obejmuje wszystkie komendy i aliasy ChatInfo, w tym `/chatinfo`. Plugin pomija wywołania ponad limit. Wartość `0` wyłącza limit.

### Formatowanie i placeholdery

W każdym wierszu możesz użyć [MiniMessage](https://docs.advntr.dev/minimessage/format.html)
albo kodów z `&`. Przykład: `<#FF5500>Nowości</#FF5500>` ustawia kolor HEX,
a `&6&lNowości` daje pogrubiony złoty tekst.

`%player_name%` i `%server_online%` działają u graczy od razu. Jeśli rozszerzenie
[PlaceholderAPI](https://www.spigotmc.org/resources/placeholderapi.6245/) zwróci wartość,
ma ona pierwszeństwo. Nierozpoznane placeholdery pozostają widoczne. Wartości rozszerzeń mogą
zawierać kody kolorów, ale tagi MiniMessage i akcje kliknięcia można ustawić tylko w treści komendy.

## Kompilacja

Użyj **JDK 25** i dołączonego Gradle Wrappera. W systemie Windows uruchom `.\gradlew.bat build`,
a w systemie Linux lub macOS `sh ./gradlew build`. Gradle uruchomi testy i utworzy
`build/libs/chatinfo-2.0-fix.jar`.

## Licencja

Projekt jest dostępny na [licencji MIT](https://opensource.org/license/mit/).
