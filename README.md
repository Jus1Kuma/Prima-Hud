# PrimaHud (Minecraft 1.21.1, NeoForge)

## Сборка
1. Установите JDK 21. Нужен интернет: при первой сборке Gradle скачает NeoForge (это долго).
2. В этой папке: `gradlew.bat build` (Windows) или `./gradlew build` (Linux/macOS).
3. Готовый мод: `build/libs/primahud-1.4.2.jar`, положите его в `mods`.

Без установки Java: загрузите содержимое папки (вместе с `.github`) в репозиторий GitHub,
во вкладке Actions скачайте артефакт `primahud-jar`. Репозиторий лучше сделать приватным,
так как в `libs` лежит jar Tough As Nails.

## Настройка
В игре: Mods → PrimaHud → Config. Файл: `config/primahud-client.toml`.
Tough As Nails (и GlitchCore) не обязательны: без них полосы жажды и температуры скрыты.

## Замечание
Другие HUD-моды (AppleSkin, полосы здоровья и т. п.) могут накладываться на эту панель.
