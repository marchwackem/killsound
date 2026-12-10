# KillSound

Клиентский Fabric-мод для Minecraft **1.21.11**: играет твой собственный Ogg-файл, когда **ты** убиваешь игрока или моба. Звук не требует ресурспака — файл читается напрямую из папки конфига.

## Скачать

1. Открой вкладку **[Releases](../../releases)** справа на странице репозитория.
2. Скачай `killsound-1.0.0.jar` из последнего релиза.
3. Положи jar в папку `mods` и запусти игру.

Нужен Fabric Loader 0.20.1+ и Fabric API для 1.21.11. Подробнее — ниже.

## Что делает

- Звук при убийстве игрока любым способом: меч, лук, зелье, взрыв, падение.
- Отдельные тумблеры на булаву, вагонетку с ТНТ и кристалл Края.
- Засчитывает смерть от падения, если перед этим ты попал по цели.
- Озвучивает **только твои** убийства. Чужая смерть рядом — тишина.
- Громкость меняется в игре на клавиши, без перезапуска.
- Свой `.ogg` можно заменить на лету, звук подхватится при следующем убийстве.

## Требования

| Что | Версия |
|---|---|
| Minecraft | 1.21.11 |
| Fabric Loader | 0.20.1+ |
| Fabric API | 0.141.7+1.21.11 |
| Java | 21 |

## Установка

1. Установи [Fabric Loader](https://fabricmc.net/use/installer/) для 1.21.11.
2. Положи [Fabric API](https://modrinth.com/mod/fabric-api) в папку `mods`.
3. Скачай `killsound-1.0.0.jar` из раздела **Releases** и положи в `mods`.
4. Запусти игру один раз — создастся папка `config/killsound/`.

Готовый jar собирать не нужно, он лежит в релизах. Если релиза нет — собери сам, см. ниже.

## Свой звук

1. Открой `.minecraft/config/killsound/` (в Modrinth App — `profiles/<профиль>/config/killsound/`).
2. Положи туда файл `sound.ogg` в формате **Ogg Vorbis**. MP3 и WAV игра не читает.
3. Если имя другое — укажи его в поле `soundFile` в `config.json`.
4. Перезапуск не нужен: файл читается заново перед каждым проигрыванием.

## Управление

| Действие | По умолчанию |
|---|---|
| Громкость + | `]` |
| Громкость − | `[` |
| Точная громкость | `/killsound volume <0-100>` |
| Проверить звук | `/killsound test` |
| Перечитать конфиг | `/killsound reload` |

Клавиши переназначаются в `Настройки → Управление`, категория **KillSound**. Шаг — 5%, значение сразу сохраняется в конфиг.

## Конфиг

`config/killsound/config.json`:

```json
{
  "soundFile": "sound.ogg",
  "volume": 1.0,
  "pitch": 1.0,
  "playerKill": true,
  "maceKill": true,
  "minecartKill": true,
  "crystalKill": true,
  "fallKill": true,
  "ownFallDeath": false
}
```

| Поле | Что включает |
|---|---|
| `soundFile` | Имя файла внутри `config/killsound/` |
| `volume` | Громкость 0.0–1.0 |
| `pitch` | Тон 0.5–2.0 |
| `playerKill` | Любое убийство игрока |
| `maceKill` | Добивание булавой |
| `minecartKill` | Убийство вагонеткой с ТНТ |
| `crystalKill` | Убийство кристаллом Края |
| `fallKill` | Враг умер от падения после твоего удара |
| `ownFallDeath` | Своя смерть от падения (по умолчанию выключено) |

## Сборка из исходников

Нужен только **JDK 25** — на нём запускается Gradle (Loom 1.19), а байткод компилируется под Java 21. Отдельный JDK 21 не требуется.

### Windows

```powershell
git clone https://github.com/marchwackem/killsound.git
cd killsound
.\build.bat build
```

`build.bat` сам ищет JDK 25 в стандартных местах. Если не нашёл:

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-25"
.\build.bat build
```

### Linux / macOS

```bash
git clone https://github.com/marchwackem/killsound.git
cd killsound
JAVA_HOME=/path/to/jdk-25 ./gradlew build
```

Результат:

```
build/libs/killsound-1.0.0.jar
```

Его и кидай в `mods`.

### IntelliJ IDEA

1. `File` → `Open…` → папка проекта (не jar).
2. Дождись синхронизации Gradle.
3. Панель Gradle → `Tasks` → `build` → `build`.
4. Если Loom ругается на версию JVM — запускай сборку через `build.bat`, он подставляет JDK 25.

## Структура

```
src/main/java/march/killsound/
  KillSoundClient.java   — entrypoint, команды, клавиши громкости
  KillEvents.java        — детект урона и смерти, зачёт убийства
  KillSoundPlayer.java   — чтение ogg и проигрывание без ресурспака
  Config.java            — JSON-конфиг
  mixin/                 — хуки в сетевые пакеты и SoundManager
```

## Лицензия

MIT — см. [LICENSE](LICENSE).
