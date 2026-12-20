# Сборка APK через GitHub Actions

## Что делает workflow

Файл `.github/workflows/build-apk.yml` собирает `app-debug.apk` на GitHub Actions с JDK 17, Android SDK Platform 37.0 и Gradle 9.6.0.

SDK публикует API 37 как пакет `platforms;android-37.0` (папка `platforms/android-37.0`). AGP 9.1 при `compileSdk = 37` ищет папку `platforms/android-37`. Workflow ставит платформу 37.0 и делает на неё ссылку `android-37`, плюс build-tools 36.0.0.

## Как получить APK

1. Открой репозиторий → вкладка **Actions**.
2. Выбери workflow **Build Android APK**.
3. Дождись зелёной галочки у запуска. Открой его и найди раздел **Artifacts**.
4. Скачай `TVPointerController-debug`. Внутри будет `app-debug.apk`.
5. Перенеси APK на планшет и установи. При необходимости разреши установку приложений из этого источника.

Сборка также запускается автоматически каждым push в ветку `main` или `master`, и вручную через **Run workflow**.

## Если сборка упадёт

Открой конкретный запуск в Actions, раскрой шаг **Build debug APK** и посмотри полный текст ошибки.

## Важно

Это debug APK, подписанный временным debug-ключом Gradle. Для личной установки подходит. Для Google Play нужна отдельная release-сборка и собственный keystore.
