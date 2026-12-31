<p align="center">
  <a href="docs/images/chatinfo.png"><img src="docs/images/banner-pt-BR.webp" width="100%" alt="ChatInfo — Comandos de chat para Paper. Edite no jogo e confira as cores e os placeholders antes de salvar."></a>
</p>
<p align="center">
  <strong><a href="https://github.com/marcin0816/chatinfo/releases/download/v2.0-fix-language/ChatInfo-2.0-fix.jar">Baixar o ChatInfo 2.0</a></strong> &nbsp;|&nbsp;
  <a href="#primeiro-comando">Como usar</a> &nbsp;|&nbsp;
  <a href="CHANGELOG.md">Novidades</a> &nbsp;|&nbsp;
  <a href="https://github.com/marcin0816/chatinfo/releases/tag/v1.4">Versão anterior (1.4)</a>
</p>
<p align="center">
  <a href="https://github.com/marcin0816/chatinfo/releases/latest"><img alt="Última versão" src="https://img.shields.io/github/v/release/marcin0816/chatinfo?label=vers%C3%A3o&amp;color=038aba"></a>
  <a href="#requisitos"><img alt="Paper 1.21.4–26.4" src="https://img.shields.io/badge/Paper-1.21.4%E2%80%9326.4-0b859f"></a>
  <a href="#requisitos"><img alt="Bytecode do plugin: Java 21" src="https://img.shields.io/badge/Bytecode-Java_21-7065c2"></a>
  <a href="https://docs.papermc.io/paper/getting-started/#requirements"><img alt="O Paper 26.1+ exige Java 25 ou superior" src="https://img.shields.io/badge/Paper_26.1%2B-Java_25%2B-e76f34"></a>
  <a href="#formatação-e-placeholders"><img alt="PlaceholderAPI opcional" src="https://img.shields.io/badge/PlaceholderAPI-opcional-6254c2"></a>
  <a href="#licença"><img alt="Licença MIT" src="https://img.shields.io/badge/Licen%C3%A7a-MIT-468b50"></a>
</p>
<p align="center">
  <a href="README.md">English</a> &nbsp;|&nbsp; <a href="README.pl.md">Polski</a> &nbsp;|&nbsp; <strong>Português (BR)</strong>
</p>
<p align="center">
  <a href="#capturas-de-tela">Capturas de tela</a> · <a href="#instalação-e-atualização">Instalação</a> · <a href="#idiomas">Idiomas</a> · <a href="#comandos">Comandos</a> · <a href="#configuração">Configuração</a> · <a href="#compilação">Compilação</a> · <a href="https://github.com/marcin0816/chatinfo/issues/new">Relatar um erro</a>
</p>


> **ChatInfo 2.0** inclui o antigo MotdX (MOTD animado, ícones, ActionBar e condições) junto com os comandos do ChatInfo em um único JAR e um único `config.yml`. Adiciona o editor `/chatinfo motd` e `/chatinfo version`. O MotdX separado não é mais mantido — pare o servidor e remova `motdx-*.jar` de `plugins/` antes de atualizar.

## Capturas de tela

Com o **ChatInfo**, você cria comandos como `/regras`, `/discord` e `/vip` no seu servidor de Minecraft Paper.
Veja como o [comando de exemplo `/community`](#configuração) aparece no editor e no chat do Minecraft 26.4.

![Prévia na luneta com o nome do jogador, a quantidade de jogadores online e o link do Discord](docs/images/pt-BR/preview.webp)

| Edição de uma linha | Resultado do comando no chat |
|:---:|:---:|
| ![Papel com atalhos para editar, excluir e mover uma linha](docs/images/pt-BR/editor.webp) | ![Mensagem formatada do comando /community](docs/images/pt-BR/chat.webp) |

## Instalação e atualização

1. Pare o servidor. Se estiver atualizando o plugin, faça uma cópia de `plugins/ChatInfo/config.yml`.
2. Coloque `ChatInfo-2.0-fix.jar` diretamente em `plugins/`, substituindo o JAR anterior do ChatInfo.
3. Inicie o servidor e execute `/chatinfo list` como operador.

**Está atualizando a versão 1.3?** Mantenha seu `config.yml`. Por padrão, o plugin usa
inglês e permite 10 comandos por jogador a cada segundo. Para ativar o português do Brasil,
adicione estas opções no início de `plugins/ChatInfo/config.yml`, fora da seção `commands:`,
e execute `/chatinfo reload`:

```yaml
language: pt-BR
max-commands-per-second: 10
```

### Requisitos

| Componente | Requisito |
|---|---|
| Versões compatíveis | **Paper da versão 1.21.4 até a 26.4**, inclusive. O plugin foi compilado com a API do Paper 1.21.4. |
| Bytecode do plugin | O ChatInfo é compilado para o bytecode do Java 21. |
| Java no servidor | Use o Java 21 para o Paper 1.21.4–1.21.11. **A partir da versão 26.1, o Paper exige Java 25 ou superior.** Confira os [requisitos do PaperMC](https://docs.papermc.io/paper/getting-started/#requirements). |
| PlaceholderAPI | Opcional. Instale o plugin e as expansões correspondentes para usar outros placeholders. |

O ChatInfo 2.0 foi testado no **Paper 26.4.1, build 90** com **Java 25** e **PlaceholderAPI 2.12.3**.

## Primeiro comando

1. No jogo, digite `/chatinfo create boasvindas`.
2. Clique na **pena** e digite `<gold>Olá, <yellow>%player_name%</yellow>!` no chat.
3. Passe o mouse sobre a **luneta** para ver a mensagem com as cores e o seu nome.
4. Clique na **esmeralda** para salvar. Em seguida, teste `/boasvindas`.

A prévia usa a mesma formatação do comando. Você pode conferir o rascunho sem salvar,
enviar a mensagem a outros jogadores ou iniciar o intervalo de espera.

| Controle do editor | Ação |
|---|---|
| Pena | Adicione uma linha pelo chat. |
| Papel | Passe o mouse para ver a linha. Clique com o botão esquerdo para editar ou com o direito para excluir. |
| Shift + clique no papel | Use o botão esquerdo para mover a linha para cima ou o direito para movê-la para baixo. |
| Luneta | Clique para atualizar. Se houver mais de nove linhas, use o botão esquerdo para avançar e o direito para voltar. |
| Setas | Navegue pelas páginas de 27 linhas do editor, independentemente da prévia. |
| Esmeralda | Salve as alterações e feche o editor. |
| Barreira ou Esc | Descarte o rascunho. |

Você tem dois minutos para digitar a mensagem. Se outro administrador alterar as mesmas
mensagens primeiro, o ChatInfo pedirá que você reabra o editor para preservar as alterações.

## Idiomas

Altere `language` em `plugins/ChatInfo/config.yml` e execute `/chatinfo reload`.
O idioma vale para todo o servidor, incluindo a ajuda, os menus, as instruções no chat e os logs do ChatInfo.

| Idioma | Configuração | Cancelar a digitação |
|---|---|---|
| Inglês (padrão) | `language: en` | `cancel` |
| Polonês | `language: pl` | `anuluj` |
| Português (Brasil) | `language: pt-BR` | `cancelar` |

`cancel` funciona em todos os idiomas. Se o código estiver ausente ou for desconhecido,
o ChatInfo usará o inglês. As descrições e mensagens originais de `/info`, `/rules` e `/vip`
acompanham o idioma selecionado. Ao personalizar uma lista de mensagens, você fixa o conteúdo
da lista inteira. Valores personalizados de `reload-message`, `no-permission-message` e
`cooldown-message` têm prioridade sobre as traduções. Use `{time}` para mostrar os segundos
restantes em `cooldown-message`.

Confira a [configuração padrão](src/main/resources/config.yml) e o
[exemplo em português do Brasil](src/main/resources/examples/config-pt-BR.yml) com `/servidor`, `/regras` e `/vip`.

## Comandos

Os operadores têm acesso por padrão. Conceda `chatinformator.admin` aos demais administradores.

| Comando | Ação |
|---|---|
| `/chatinfo` | Mostra a ajuda. |
| `/chatinfo list` | Mostra nomes, atalhos, descrições, permissões e intervalos de espera. |
| `/chatinfo create <nome>` | Abre o editor para criar um comando no jogo. |
| `/chatinfo edit <nome>` | Abre o editor de um comando existente. |
| `/chatinfo delete <nome>` | Exclui o comando e seus atalhos. |
| `/chatinfo setperm <nome> [permissão]` | Exige uma permissão. Omita a permissão para liberar o comando para todos. |
| `/chatinfo reload` | Recarrega a configuração e o idioma sem reiniciar o servidor. |

Os jogadores usam os comandos definidos na configuração. Se outro plugin já usa `/info`,
digite `/chatinfo:info`. Consulte `/chatinfo list` para saber qual nome foi registrado.

<details>
<summary>Ver a ajuda dentro do jogo</summary>

![Comandos administrativos do ChatInfo no chat](docs/images/pt-BR/help.webp)

</details>

## Configuração

Adicione `community` à seção `commands:` existente. Troque o endereço de exemplo pelo
convite do seu Discord e execute `/chatinfo reload`.

```yaml
commands:
  community:
    description: "Comunidade"
    aliases: [discord]
    cooldown: 5
    permission: ""
    messages:
      - "<gradient:#43F3D0:#39AFFF><bold>━━━  ChatInfo  ━━━</bold></gradient>"
      - "<white>Olá, <yellow>%player_name%</yellow>!"
      - "<gray>Jogadores online: <green>%server_online%"
      - "<aqua><click:open_url:'https://example.com/discord'><underlined>Entre no Discord</underlined></click>"
      - "<gray>Regras do servidor: <gold>/rules"
```

- **Nome:** use de 1 a 64 caracteres entre letras minúsculas, números, `_` e `-`. O nome `chatinfo` é reservado.
- **Permissão:** `""` libera o comando para todos. Use uma permissão como `chatinfo.vip` para restringir o acesso.
- **Intervalo:** `cooldown` define quantos segundos o jogador deve esperar entre usos. Os atalhos compartilham o mesmo intervalo. Use `0` para desativar.
- **Limite de comandos:** `max-commands-per-second` inclui todos os comandos e atalhos do ChatInfo, inclusive `/chatinfo`. O plugin ignora os pedidos acima do limite. Use `0` para desativar.

### Formatação e placeholders

Use [MiniMessage](https://docs.advntr.dev/minimessage/format.html) ou códigos de cor com `&` em cada linha.
Por exemplo, `<#FF5500>Novidades</#FF5500>` define uma cor hexadecimal, e `&6&lNovidades` exibe o texto em dourado e negrito.

`%player_name%` e `%server_online%` funcionam para os jogadores mesmo sem expansões.
Quando uma expansão do [PlaceholderAPI](https://www.spigotmc.org/resources/placeholderapi.6245/)
retorna um valor, ele tem prioridade. Placeholders desconhecidos continuam visíveis.
Os resultados aceitam códigos de cor, mas apenas o texto configurado pode definir tags do MiniMessage e ações de clique.

## Compilação

Use o **JDK 25** e o Gradle Wrapper incluído no projeto. Execute `.\gradlew.bat build`
no Windows ou `sh ./gradlew build` no Linux e no macOS. O Gradle executará os testes
e criará `build/libs/chatinfo-2.0-fix.jar`.

## Licença

Distribuído sob a [licença MIT](https://opensource.org/license/mit/).
