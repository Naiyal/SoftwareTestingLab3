# Software Testing Lab 3 — Booking.com

Java 21, Maven, Selenium WebDriver 4, JUnit 5. Chrome и Firefox должны быть установлены. Selenium Manager получает драйверы автоматически. Используется английская версия сайта.

## Основной набор: 8 сценариев × 2 браузера = 16 тестов

```powershell
mvn clean test
mvn test "-Dtest=ChromeTest"
mvn test "-Dtest=FirefoxTest"
```

Первая команда запускает два класса одновременно (2 потока); методы каждого класса выполняются последовательно. Вторая и третья команды запускают по 8 тестов отдельно. `START` в консоли показывает браузер и поток. Скриншоты и HTML сохраняются в `target/screenshots/<browser>`, XML и текстовые отчёты — в `target/surefire-reports`.

Основные сценарии: отображение формы поиска, выбор направления Paris, изменение числа гостей, выбор дат, просмотр каталога города, открытие карточки объекта, изменение числа комнат, проверка минимального числа комнат (граничный негативный сценарий). Проверка каталога не является проверкой доступности номеров на заданные даты. Бронирование, оплата и авторизация не выполняются.

## Запуск двух новых сценариев

```powershell
mvn test "-Dtest=ChromeTest#roomSelection+minimumRoomLimit,FirefoxTest#roomSelection+minimumRoomLimit"
```

## Отдельная исследовательская проверка EX-01

```powershell
mvn test -Pdate-diagnostic
```

