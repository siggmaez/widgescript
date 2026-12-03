# WidgeScript

Android-приложение для виджетов на HTML, CSS и JavaScript.

## Формат виджета

Папка `files/widgets/<id>/` внутри приложения:

- `manifest.json` — `{"name": "Название", "version": 1}`
- `index.html` — точка входа, подключает style.css и script.js
- `style.css`, `script.js`

## API в JavaScript (объект `ws`)

- `ws.now()` — текущее время, мс
- `ws.get(key)` / `ws.set(key, value)` — хранилище виджета
- `ws.log(text)` — лог в logcat (тег WidgeScript)

## Сборка

Нужны JDK 17 и Android SDK (platform 34, build-tools). Затем:

    gradle :app:assembleDebug

APK: `app/build/outputs/apk/debug/app-debug.apk`

## Пока не сделано

- Виджеты на главном экране телефона (AppWidget)
- Другие языки (TypeScript и т.п.) — планируется компиляция в JS
