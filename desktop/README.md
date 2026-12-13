# YummyTV для Windows (неофициальный порт)

**Based on YummyTV — https://github.com/Helandy/YummyTV**

Windows-форк: **StreaMeX и Claude ❤️**

Обновления Windows-версии: Telegram-канал https://t.me/+pwOoxQ5IpCkzYjgy

Проект распространяется под CC BY-NC 4.0 (см. [LICENSE](../LICENSE), [NOTICE](../NOTICE)).
NOTICE и LICENSE исходного проекта сохранены без изменений и входят в сборку
(окно «О программе», F1). Только некоммерческое использование.

## Как устроено

Отдельная Gradle-сборка в `desktop/` без Android SDK. Код исходного репозитория
не копируется и не меняется: он компилируется как есть под Compose Desktop (JVM).

- `shims/` — заменители Android API (Context, Intent, Uri, ресурсы, Hilt-аннотации и т.п.).
- `shared/` — все модули репозитория, кроме TV-интерфейса и Android-приложения.
  - `excluded-sources.txt` — файлы, которые в Windows-сборку не входят.
  - `shared/src/main/kotlin` — их Windows-замены (тот же пакет и имя файла).
  - `patches/*.patch` — точечные правки исходников (применяются к копии при сборке).
  - R-классы, строки и BuildConfig генерируются из `res/` модулей.
  - Вместо Hilt — Dagger-компонент `DesktopComponent`, собираемый генератором из
    `@InstallIn`-модулей и `@HiltViewModel`.
- `app/` — окно приложения, «О программе», упаковка в MSI.

Телефонные и TV-функции (QR-сканер, загрузки видео, обновление APK, каналы Android TV,
уведомления) на Windows не переносятся и заменены пустыми реализациями. «Картинка в картинке»
сделана по-своему: окно сжимается в угол экрана поверх остальных (`app/.../ui/PictureInPicture.kt`).

## Установка (для пользователя)

`YummyTV-<версия>.msi` ставит программу в `C:\Program Files\YummyTV` и создаёт ярлыки
в меню «Пуск» и на рабочем столе. Запуск — `YummyTV.exe`.

Всё нужное уже внутри, отдельно ничего ставить не надо:

- Java Runtime 21 (урезанный jlink-образ, папка `runtime`);
- libvlc 3.x с плагинами (папка `app\resources\vlc`) — на нём работает плеер.
  Интерфейсы VLC, стриминг и визуализации вырезаны.

Если встроенного VLC нет (запуск из исходников), используется установленный в системе VLC.
Лицензии сторонних компонентов: `installer/THIRD-PARTY-NOTICES.txt` (также показываются в установщике).

## Сборка и запуск (для разработчика)

Нужны JDK 21 и установленный VLC 3.x (64-бит) — из него берётся libvlc для установщика.

```powershell
cd desktop
.\gradlew.bat :app:run
```

Установщик MSI (результат — `app\build\compose\binaries\main\msi\`):

```powershell
.\gradlew.bat :app:packageMsi
```

Другая папка VLC: `-Pyummytv.vlcSource=D:\vlc-3.0.23`. Версия MSI — `yummytv.msiVersion`
в `gradle.properties` (только числа).
