# MyLibrary - Mobilna Biblioteka Użytkownika

## 1. Opis projektu

**MyLibrary** to aplikacja mobilna na system Android, umożliwiająca zarządzanie prywatną kolekcją książek. Projekt powstał w ramach przedmiotu **Technologie usługowe i mobilne**.

Aplikacja pozwala na dodawanie, przeglądanie, edytowanie i usuwanie książek, kontrolowanie postępów czytelniczych oraz wyszukiwanie nowych pozycji w zewnętrznym katalogu Open Library.

System wykorzystuje architekturę klient-serwer. Interfejs mobilny został napisany w języku Kotlin z wykorzystaniem Jetpack Compose, natomiast warstwa backendowa została zrealizowana w Pythonie przy użyciu frameworka FastAPI.

Backend udostępnia REST API, komunikuje się z bazą danych PostgreSQL w chmurze Neon i jest wdrożony na platformie Vercel. W projekcie wykorzystano również Docker, GitHub Actions oraz testy jednostkowe i integracyjne.

## 2. Funkcjonalności aplikacji

### Zarządzanie biblioteką

- Dodawanie książek do własnej kolekcji.
- Wyświetlanie zapisanych książek.
- Przeglądanie szczegółowych informacji o książkach.
- Edytowanie informacji o książkach.
- Usuwanie książek.
- Wyszukiwanie książek we własnej bibliotece.
- Filtrowanie według statusu czytania.
- Zapobieganie dodawaniu duplikatów.

### Statusy czytelnicze

Każda książka posiada jeden z trzech statusów:

- Do przeczytania
- Czytam
- Przeczytana

Aplikacja prezentuje również podstawowe statystyki dotyczące liczby książek w kolekcji.

### Informacje o książkach

Dla każdej pozycji przechowywane są:

- Tytuł.
- Autor.
- Rodzaj literatury.
- Gatunek.
- Liczba stron.
- Opis.
- Status czytania.
- Unikalny identyfikator.

### Integracja z Open Library

Aplikacja korzysta z zewnętrznego **Open Library Search API**.

Użytkownik może wyszukiwać książki na podstawie wpisanej frazy, pobierać informacje o tytułach i autorach oraz dodawać wybrane pozycje do własnej biblioteki.

Historia ostatnich wyszukiwań przechowywana jest lokalnie w aplikacji Android.

## 3. Wykorzystane technologie

| Obszar | Technologia |
|---|---|
| Projektowanie interfejsu | Figma |
| Aplikacja mobilna | Kotlin |
| Interfejs mobilny | Jetpack Compose, Material Design 3 |
| Środowisko programistyczne | Android Studio |
| Backend | Python 3.11 |
| Framework backendowy | FastAPI |
| Serwer aplikacyjny | Uvicorn |
| Komunikacja | REST API, HTTP/HTTPS, JSON |
| Klient HTTP | OkHttp |
| Obsługa bazy danych | SQLAlchemy |
| Lokalna baza danych | SQLite |
| Baza produkcyjna | PostgreSQL |
| Hosting bazy danych | Neon |
| Hosting backendu | Vercel |
| Konteneryzacja | Docker, Docker Compose |
| Zewnętrzne API | Open Library API |
| Testy backendu | pytest, httpx |
| Testy Androida | JUnit 4, Compose UI Test |
| Kontrola wersji | Git |
| Repozytorium | GitHub |
| Continuous Integration | GitHub Actions |

## 4. Architektura systemu

System MyLibrary składa się z trzech głównych warstw:

1. **Frontend mobilny** - aplikacja Android odpowiedzialna za interakcję z użytkownikiem.
2. **Backend** - FastAPI obsługujące żądania HTTP, walidację, autoryzację kluczem API oraz operacje CRUD.
3. **Baza danych** - PostgreSQL przechowujący informacje o książkach.

### Architektura produkcyjna

```text
          UŻYTKOWNIK
               |
               v
       APLIKACJA ANDROID
       Kotlin + Jetpack Compose
               |
               | HTTPS / JSON
               | X-API-Key
               v
              VERCEL
               |
               v
          FASTAPI
          Python
               |
               | SQLAlchemy
               v
        POSTGRESQL - NEON
               |
               v
         Tabela books
```

### Integracja z zewnętrznym API

```text
        APLIKACJA ANDROID
               |
               | HTTPS
               v
       OPEN LIBRARY API
               |
               v
     Wyniki wyszukiwania
       tytułów i autorów
```

W obecnej implementacji zewnętrzne Open Library API jest wywoływane bezpośrednio przez aplikację Android.

## 5. Struktura projektu

```text
MyLibrary/
|
|-- .github/
|   |-- workflows/
|       |-- backend-ci.yml
|
|-- app/
|   |-- src/
|   |   |-- main/
|   |   |-- test/
|   |   |-- androidTest/
|   |
|   |-- build.gradle.kts
|
|-- backend/
|   |-- main.py
|   |-- requirements.txt
|   |-- Dockerfile
|   |-- Dockerfile.vercel
|   |-- compose.yaml
|   |-- .dockerignore
|   |-- .gitignore
|   |-- tests/
|       |-- test_api.py
|       |-- test_integration_http.py
|
|-- gradle/
|-- build.gradle.kts
|-- settings.gradle.kts
|-- README.md
```

### Najważniejsze pliki

- `MainActivity.kt` - interfejs użytkownika i logika ekranów.
- `BooksRepository.kt` - komunikacja aplikacji Android z backendem.
- `MockBooksApi.kt` - klient zewnętrznego Open Library API, zachowujący historyczną nazwę pliku.
- `backend/main.py` - implementacja REST API.
- `backend/requirements.txt` - biblioteki Pythona.
- `backend/Dockerfile` - obraz do lokalnego uruchamiania.
- `backend/Dockerfile.vercel` - konfiguracja obrazu wdrożeniowego.
- `backend/compose.yaml` - lokalne uruchamianie kontenera i wolumenu SQLite.
- `.github/workflows/backend-ci.yml` - automatyczne testy backendu i budowanie obrazu Docker.

## 6. Backend FastAPI

Backend MyLibrary został zaimplementowany w Pythonie z wykorzystaniem frameworka FastAPI.

Jego zadaniem jest:

- Obsługa żądań HTTP.
- Realizacja operacji CRUD.
- Walidacja danych wejściowych.
- Kontrola poprawności statusów książek.
- Wykrywanie duplikatów.
- Komunikacja z bazą danych.
- Sprawdzanie klucza API.
- Zwracanie danych w formacie JSON.

### Endpointy REST API

| Metoda | Endpoint | Funkcja |
|---|---|---|
| GET | `/health` | Sprawdzenie działania serwera |
| GET | `/books` | Pobranie wszystkich książek |
| GET | `/books/{book_id}` | Pobranie konkretnej książki |
| POST | `/books` | Dodanie książki |
| PUT | `/books/{book_id}` | Aktualizacja książki |
| DELETE | `/books/{book_id}` | Usunięcie książki |

### Kody odpowiedzi HTTP

- `200 OK` - pomyślne pobranie lub aktualizacja.
- `201 Created` - utworzenie książki.
- `204 No Content` - usunięcie książki.
- `401 Unauthorized` - nieprawidłowy lub brakujący klucz API.
- `404 Not Found` - wskazana książka nie istnieje.
- `409 Conflict` - próba dodania duplikatu.
- `422 Unprocessable Content` - niepoprawne dane wejściowe.

Dokumentacja endpointów jest generowana automatycznie przez FastAPI z wykorzystaniem OpenAPI i Swagger UI.

## 7. Bazy danych

Projekt obsługuje dwa silniki bazodanowe.

### SQLite - środowisko lokalne

SQLite jest wykorzystywane podczas lokalnego uruchamiania backendu za pomocą Docker Compose.

Dane znajdują się w trwałym wolumenie Dockera, dlatego nie są usuwane podczas zwykłego zatrzymywania i ponownego tworzenia kontenera.

### PostgreSQL - środowisko chmurowe

Wersja wdrożona na Vercel korzysta z PostgreSQL udostępnianego przez platformę Neon.

Połączenie jest konfigurowane przez zmienną środowiskową `DATABASE_URL`.

Do obsługi zapytań i komunikacji z bazą wykorzystano SQLAlchemy oraz sterownik psycopg.

### Tabela books

Tabela przechowuje pola:

| Kolumna | Znaczenie |
|---|---|
| id | Identyfikator książki |
| title | Tytuł |
| author | Autor |
| literature | Rodzaj literatury |
| genre | Gatunek |
| pages | Liczba stron |
| description | Opis |
| status | Status czytania |
| title_key | Znormalizowany tytuł |
| author_key | Znormalizowany autor |

Unikalność kombinacji `title_key` i `author_key` zapobiega dodawaniu tej samej książki wielokrotnie.

## 8. Bezpieczeństwo API

Dostęp do endpointów obsługujących książki jest zabezpieczony kluczem API.

Aplikacja Android przesyła klucz w nagłówku:

```http
X-API-Key: <klucz_api>
```

Backend weryfikuje wartość klucza na podstawie zmiennej środowiskowej `API_KEY`.

Żądania z niepoprawnym lub brakującym kluczem są odrzucane kodem `401 Unauthorized`.

Endpoint `/health` nie wymaga klucza.

W środowisku lokalnym SQLite możliwe jest uruchomienie backendu bez klucza, jeżeli `API_KEY` nie został ustawiony.

### Przechowywanie danych dostępowych

- `backend/.env` - lokalne zmienne środowiskowe backendu.
- `local.properties` - lokalny klucz wykorzystywany podczas budowania aplikacji Android.
- Vercel Environment Variables - konfiguracja środowiska produkcyjnego.

Pliki zawierające hasła i klucze nie są przeznaczone do publikacji w repozytorium.

**Ograniczenie bezpieczeństwa:** klucz umieszczony w skompilowanej aplikacji Android można odzyskać. Obecne zabezpieczenie jest przeznaczone do demonstracji projektu i nie zastępuje indywidualnego uwierzytelniania użytkowników ani systemu JWT.

## 9. Uruchomienie lokalnego backendu przez Docker

### Wymagania

- Docker Desktop.
- Docker Compose.
- Uruchomiony Docker Engine.

### Uruchomienie

Otwórz terminal w katalogu `backend` i wykonaj:

```powershell
docker compose up -d --build
```

Sprawdź kontener:

```powershell
docker ps
```

Backend będzie dostępny pod adresem:

```text
http://127.0.0.1:8000
```

Swagger UI:

```text
http://127.0.0.1:8000/docs
```

Sprawdzenie serwera:

```text
http://127.0.0.1:8000/health
```

### Zatrzymanie

```powershell
docker compose down
```

Polecenie nie usuwa wolumenu zawierającego bazę SQLite.

## 10. Uruchomienie backendu lokalnie w Pythonie

Wymagany jest Python 3.11.

W folderze `backend` utwórz środowisko wirtualne:

```powershell
py -3.11 -m venv .venv
```

Zainstaluj zależności:

```powershell
.\.venv\Scripts\python.exe -m pip install -r requirements.txt
```

Uruchom serwer:

```powershell
.\.venv\Scripts\python.exe -m uvicorn main:app --host 127.0.0.1 --port 8000
```

Jeżeli w `backend/.env` znajduje się poprawny `DATABASE_URL`, backend będzie korzystał z PostgreSQL, o ile nie ustawiono zmiennej `MYLIBRARY_DATABASE`.

W przypadku uruchamiania lokalnej bazy SQLite nie trzeba definiować `DATABASE_URL`.

## 11. Uruchomienie aplikacji Android

### Wymagania

- Android Studio.
- Android SDK.
- Emulator Android lub urządzenie fizyczne.
- Dostęp do internetu.

### Uruchomienie wersji z Vercel

1. Otwórz projekt MyLibrary w Android Studio.
2. W pliku `BooksRepository.kt` sprawdź adres backendu:

```kotlin
private const val BASE_URL = "https://my-library-beta-ten.vercel.app"
```

3. W lokalnym pliku `local.properties` ustaw:

```properties
MYLIBRARY_API_KEY=YOUR_API_KEY
```

4. Wybierz **Sync Project with Gradle Files**.
5. Uruchom emulator Androida.
6. Wybierz konfigurację `app`.
7. Kliknij **Run**.

Wersja korzystająca z Vercel nie wymaga uruchomionego lokalnego Dockera ani przekierowania ADB.

### Uruchomienie z lokalnym backendem

W celu korzystania z lokalnego serwera należy ustawić w `BooksRepository.kt`:

```kotlin
private const val BASE_URL = "http://127.0.0.1:8000"
```

Następnie uruchomić lokalny backend i wykonać:

```powershell
adb reverse tcp:8000 tcp:8000
```

W przypadku lokalnego backendu uruchomionego bez `API_KEY` nie jest wymagany poprawny klucz w nagłówku.

## 12. Deployment na Vercel

Backend MyLibrary został wdrożony na platformie Vercel jako aplikacja kontenerowa.

### Konfiguracja wdrożenia

| Ustawienie | Wartość |
|---|---|
| Repozytorium | weronikafalowka/MyLibrary |
| Gałąź produkcyjna | vercel-deployment |
| Root Directory | backend |
| Application Preset | Container |
| Baza danych | PostgreSQL - Neon |
| Dostęp do API | HTTPS |
| Zabezpieczenie | X-API-Key |

### Zmienne środowiskowe

W Vercel skonfigurowano:

```text
DATABASE_URL
API_KEY
```

Wartości nie są przechowywane w kodzie repozytorium.

### Adres wdrożenia

**API:** https://my-library-beta-ten.vercel.app

**Swagger UI:** https://my-library-beta-ten.vercel.app/docs

**Health check:** https://my-library-beta-ten.vercel.app/health

Poprawność wdrożenia została sprawdzona przez wywołania HTTP. Endpoint `/health` zwrócił kod 200, a dostęp do książek bez klucza został zablokowany kodem 401. Po podaniu prawidłowego klucza możliwe było pobranie książek z Neon.

Przetestowano również pobieranie danych przez aplikację Android z publicznego API.

## 13. Docker

Docker jest wykorzystywany do konteneryzacji backendu i lokalnej weryfikacji środowiska uruchomieniowego.

W projekcie występują dwa pliki konfiguracyjne:

- `backend/Dockerfile` - obraz backendu wykorzystywany lokalnie.
- `backend/Dockerfile.vercel` - konfiguracja obrazu dla wersji chmurowej.

Plik `compose.yaml` uruchamia backend oraz podłącza trwały wolumen SQLite.

Przetestowano również kontener połączony z PostgreSQL w Neon przez zmienną środowiskową `DATABASE_URL`.

## 14. Testowanie aplikacji

### Testy jednostkowe Androida

Wykorzystano JUnit 4.

Plik:

```text
app/src/test/java/com/example/mylibrary/BookValidationTest.kt
```

Testy sprawdzają między innymi:

- Normalizację tytułów.
- Wykrywanie duplikatów.
- Obsługę wielkich i małych liter.
- Rozpoznawanie różnych autorów.
- Poprawność walidacji podczas edycji.

Wynik wykonanych testów: **5/5 zaliczonych**.

### Testy interfejsu Androida

Wykorzystano Compose UI Test.

Plik:

```text
app/src/androidTest/java/com/example/mylibrary/MyLibraryUiTest.kt
```

Testy sprawdzają:

- Wyświetlanie nazwy aplikacji.
- Wyświetlanie sekcji biblioteki na ekranie głównym.

Wynik wykonanych testów: **2/2 zaliczonych**.

### Testy backendu

Wykorzystano pytest i httpx.

Pliki:

```text
backend/tests/test_api.py
backend/tests/test_integration_http.py
```

Testy obejmują:

- Sprawdzenie działania serwera.
- Dodawanie książek.
- Pobieranie książek.
- Aktualizowanie danych.
- Usuwanie książek.
- Blokowanie duplikatów.
- Obsługę nieistniejących rekordów.

Uruchomienie testu API:

```powershell
.\.venv\Scripts\python.exe -m pytest tests/test_api.py -v
```

Uruchomienie testu integracyjnego HTTP (wymaga działającego lokalnego backendu zgodnego z konfiguracją testu):

```powershell
.\.venv\Scripts\python.exe -m pytest tests/test_integration_http.py -v
```

Test integracyjny jest przeznaczony dla lokalnego API i nie dodaje domyślnie klucza wymaganego przez publiczne wdrożenie.

## 15. CI/CD i kontrola wersji

Projekt wykorzystuje Git i GitHub do zarządzania kodem źródłowym.

Repozytorium zawiera dwie istotne gałęzie:

- `master` - pierwotna wersja aplikacji z lokalnym backendem.
- `vercel-deployment` - wersja wykorzystująca PostgreSQL, Vercel i autoryzację API.

### Continuous Integration

Skonfigurowano GitHub Actions w pliku:

```text
.github/workflows/backend-ci.yml
```

Workflow uruchamia się automatycznie po wysłaniu zmian na `master` oraz przy pull requestach do tej gałęzi. Możliwe jest również jego ręczne uruchomienie.

Proces wykonuje:

1. Pobranie kodu z repozytorium.
2. Konfigurację środowiska Python.
3. Instalację zależności.
4. Testy backendu.
5. Uruchomienie FastAPI.
6. Test integracyjny HTTP.
7. Budowanie obrazu Docker.

Wykonanie workflow zostało potwierdzone wynikiem Success.

### Continuous Deployment

Projekt Vercel jest połączony z repozytorium GitHub i skonfigurowany do śledzenia gałęzi `vercel-deployment`.

Zmiany wysyłane na tę gałąź mogą automatycznie inicjować nowe wdrożenia produkcyjne na Vercel.

Proces GitHub Actions i mechanizm wdrażania Vercel są odrębnymi elementami. Obecny workflow GitHub Actions nie wymusza automatycznego zaliczenia testów przed każdym wdrożeniem na Vercel.

## 16. Walidacja i integralność danych

W backendzie zastosowano modele Pydantic oraz reguły walidacyjne.

Weryfikowane są między innymi:

- Obowiązkowy tytuł książki.
- Obowiązkowy autor.
- Maksymalne długości pól.
- Dodatnia liczba stron, jeżeli została podana.
- Poprawny status książki.
- Brak duplikatów tytułu i autora.

Dodatkowo baza danych wykorzystuje ograniczenie unikalności, co chroni integralność zapisanych danych.

## 17. Wyniki realizacji projektu

W ramach realizacji MyLibrary przygotowano:

- Projekt interfejsu aplikacji mobilnej.
- Aplikację Android w Kotlinie i Jetpack Compose.
- Backend REST API w Pythonie i FastAPI.
- Relacyjną bazę danych SQLite i PostgreSQL.
- Integrację z Neon.
- Integrację z Open Library API.
- Konteneryzację backendu w Dockerze.
- Wdrożenie backendu na Vercel.
- Zabezpieczenie endpointów kluczem API.
- Testy jednostkowe i integracyjne.
- Automatyczny proces CI w GitHub Actions.
- Dokumentację projektu.

Przeprowadzono testy komunikacji między aplikacją Android, backendem na Vercel i bazą PostgreSQL w Neon.

## 18. Repozytorium projektu

**GitHub:** https://github.com/weronikafalowka/MyLibrary

**Gałąź wdrożeniowa:** `vercel-deployment`

**Publiczne API:** https://my-library-beta-ten.vercel.app

**Dokumentacja API:** https://my-library-beta-ten.vercel.app/docs

---

Projekt wykonany w ramach przedmiotu **Technologie usługowe i mobilne**.