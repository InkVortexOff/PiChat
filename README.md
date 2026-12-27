# PiChat

[![Paper](https://img.shields.io/badge/Paper-26.2-2f6fb3?style=flat-square)](https://papermc.io/)
![Minecraft](https://img.shields.io/badge/Minecraft-26.2-3fa34d?style=flat-square)
![Java](https://img.shields.io/badge/Java-17-orange?style=flat-square)
![Version](https://img.shields.io/badge/version-1.3.0-blue?style=flat-square)

Чат-плагин для Paper: локальный и глобальный чат, личные сообщения, игнор, слежка за чатом и полноценная модерация (мьюты, в том числе по IP) с историей сообщений. Поддерживает префиксы LuckPerms и мост в DiscordSRV, умеет фильтровать брань.

[Скачать последний релиз](https://github.com/InkVortexOff/PiChat/releases/latest) · [Все релизы](https://github.com/InkVortexOff/PiChat/releases) · [Сообщить о проблеме](https://github.com/InkVortexOff/PiChat/issues)

## Возможности

- **Локальный и глобальный чат** — радиус локального чата (`local-radius`, 100), глобальный по префиксу `!`.
- **Личные сообщения** — `/pm` (алиасы `m`, `msg`, `tell`, `w`) и игнор `/ignore`.
- **Модерация** — `/mute`, `/unmute`, `/tempmute`, `/muteip`, `/unmuteip`, `/tempmuteip`; мьюты и IP-мьюты хранятся в базе.
- **История чата** — `/chatlog` (алиасы `clog`, `chatlogs`) показывает сообщения и шёпот игрока.
- **Слежка** — `/spy` включает показ локального чата администраторам.
- **Анти-брань** — список запрещённых слов: замена звёздочками или блокировка сообщения.
- **Префиксы LuckPerms и DiscordSRV** — префиксы и суффиксы групп, мост сообщений в Discord (через рефлексию, без жёсткой зависимости).
- **Право модератора** — `pichat.moderator` даёт мьюты и чатлог без полного админ-доступа.

## Команды

| Команда | Описание |
| --- | --- |
| `/pm <игрок> <сообщение>` | Личное сообщение (алиасы: `m`, `msg`, `tell`, `w`) |
| `/global <сообщение>` | Глобальный чат (алиас: `g`) |
| `/ignore <игрок>` | Игнорировать игрока в личных сообщениях |
| `/spy <on\|off>` | Слежка за локальным чатом |
| `/mute <игрок> [причина]` | Заглушить игрока |
| `/unmute <игрок>` | Разглушить игрока |
| `/tempmute <игрок> <время> [причина]` | Временная заглушка |
| `/muteip <игрок\|IP> [причина]` | Заглушить по IP |
| `/unmuteip <игрок\|IP>` | Разглушить IP |
| `/tempmuteip <игрок\|IP> <время> [причина]` | Временная заглушка по IP |
| `/chatlog <игрок> [количество]` | История сообщений игрока (алиасы: `clog`, `chatlogs`) |

## Права

| Право | Назначение |
| --- | --- |
| `pichat.global` | Доступ к глобальному чату |
| `pichat.pm` | Личные сообщения |
| `pichat.ignore` | Команда `/ignore` |
| `pichat.spy` | Команда `/spy` |
| `pichat.mute` | Команда `/mute` |
| `pichat.tempmute` | Команда `/tempmute` |
| `pichat.unmute` | Команда `/unmute` |
| `pichat.muteip` | Команда `/muteip` |
| `pichat.tempmuteip` | Команда `/tempmuteip` |
| `pichat.unmuteip` | Команда `/unmuteip` |
| `pichat.chatlog` | Команда `/chatlog` |
| `pichat.bypass` | Обход ограничений чата |
| `pichat.moderator` | Права модератора чата (мьюты и чатлог) |
| `pichat.*` | Все права PiChat |

## Установка

1. Скачайте `PiChat-1.3.0.jar` со страницы релизов.
2. Положите jar в папку `plugins/` сервера Paper.
3. Установите библиотеку [PiLib](https://github.com/InkVortexOff/PiLib).
4. По желанию установите LuckPerms и DiscordSRV.
5. Настройте `plugins/PiChat/config.yml` и перезапустите сервер.

## Конфигурация

```yaml
settings:
  local-radius: 100
  required-playtime-minutes: 5
  global-prefix: "!"

censorship:
  enabled: true
  replace-with-asterisks: false
  words: [...]
  block-message: "&cПожалуйста, не ругайтесь в чате."
  bypass-permission: "pichat.bypass"

logging:
  enabled: true
  folder: "logs"
  memory-size: 1000
```

## Сборка из исходников

```bash
mvn clean package
```

Готовый jar появится в `target/PiChat-1.3.0.jar`. Перед сборкой установите `pi-lib` (`mvn install`).

## Автор

Разработано студией **InkVortexOff** — автор **f1xal**.

## Лицензия

MIT — см. файл [LICENSE](LICENSE).
