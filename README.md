# MyLibrary - Mobilna Biblioteka Użytkownika

## 1. Opis projektu

MyLibrary to aplikacja mobilna na system Android umożliwiająca zarządzanie własną kolekcją książek. Użytkownik może dodawać, przeglądać, edytować i usuwać książki, oznaczać ich status czytania oraz wyszukiwać nowe pozycje w katalogu Open Library.

Projekt składa się z aplikacji mobilnej napisanej w Kotlinie, backendu FastAPI oraz relacyjnej bazy danych SQLite. Komunikacja pomiędzy aplikacją a backendem odbywa się za pomocą REST API i protokołu HTTP.

## 2. Funkcjonalności

- Dodawanie książek do własnej biblioteki.
- Wyświetlanie kolekcji książek.
- Edytowanie informacji o książkach.
- Usuwanie książek z potwierdzeniem operacji.
- Wyszukiwanie książek po tytule i autorze.
- Filtrowanie książek według statusu czytania.
- Obsługa statusów: Do przeczytania, Czytam, Przeczytana.
- Wyszukiwanie nowych pozycji przez Open Library API.
- Zapisywanie historii ostatnich wyszukiwań.
- Walidacja formularzy i blokowanie duplikatów.
- Trwały zapis danych w SQLite.

## 3. Technologie

| Warstwa | Technologia |
|---|---|
| Projekt interfejsu | Figma |
| Aplikacja mobilna | Kotlin, Jetpack Compose |
| Backend | Python 3.11, FastAPI |
| Baza danych | SQLite |
| Komunikacja | HTTP, REST API, JSON |
| Zewnętrzne API | Open Library API |
| Testy backendu | pytest, httpx |
| Testy Androida | JUnit, Compose UI Test |
| Konteneryzacja | Docker, Docker Compose |
| CI | GitHub Actions |
| Repozytorium | GitHub |

## 4. Architektura aplikacji

Aplikacja Android komunikuje się przez HTTP z backendem FastAPI. Backend odpowiada za obsługę operacji CRUD, walidację danych i zapis informacji o książkach w SQLite.

Wyszukiwanie książek w zewnętrznym katalogu odbywa się przez Open Library API.

Backend może być uruchamiany lokalnie za pomocą Pythona lub w kontenerze Docker.

## 5. Struktura projektu

- `app/` - aplikacja mobilna Android.
- `backend/main.py` - backend FastAPI.
- `backend/requirements.txt` - zależności Pythona.
- `backend/tests/` - testy backendu.
- `backend/Dockerfile` - konfiguracja obrazu Docker.
- `backend/compose.yaml` - konfiguracja Docker Compose.
- `.github/workflows/backend-ci.yml` - automatyczne testy i budowanie obrazu Docker.
- `README.md` - dokumentacja projektu.

## 6. Uruchomienie backendu za pomocą Docker

Wymagany jest zainstalowany i uruchomiony Docker Desktop.

Otwórz terminal w katalogu `backend` i wykonaj polecenie:

`docker compose up -d --build`

Backend zostanie uruchomiony na porcie 8000.

Dokumentacja API Swagger jest dostępna pod adresem:

`http://127.0.0.1:8000/docs`

Sprawdzenie działania serwera:

`http://127.0.0.1:8000/health`

Zatrzymanie kontenera:

`docker compose down`

Baza SQLite znajduje się w trwałym wolumenie Dockera. Dane zostają zachowane po ponownym utworzeniu kontenera, o ile wolumen nie zostanie usunięty.

## 7. Uruchomienie aplikacji Android

1. Otwórz projekt w Android Studio.
2. Uruchom Docker Desktop i kontener backendu.
3. Uruchom emulator Androida.
4. W terminalu wykonaj polecenie:

`adb reverse tcp:8000 tcp:8000`

5. Uruchom aplikację przyciskiem Run w Android Studio.

W projekcie adres API jest skonfigurowany jako:

`http://127.0.0.1:8000`

Przekierowanie ADB umożliwia komunikację emulatora z backendem działającym na komputerze.

Po ponownym uruchomieniu emulatora może być konieczne ponowne wykonanie polecenia `adb reverse`.

## 8. Endpointy REST API

| Metoda | Endpoint | Działanie |
|---|---|---|
| GET | `/health` | Sprawdzenie działania serwera |
| GET | `/books` | Pobieranie książek |
| GET | `/books/{book_id}` | Pobieranie wybranej książki |
| POST | `/books` | Dodawanie książki |
| PUT | `/books/{book_id}` | Edytowanie książki |
| DELETE | `/books/{book_id}` | Usuwanie książki |

Backend zwraca odpowiednie kody HTTP, w tym 200, 201, 204, 404 i 409.

## 9. Testy

### Backend FastAPI

Testy backendu wykonano z wykorzystaniem pytest.

Uruchomienie testów jednostkowych i testów API:

`python -m pytest tests/test_api.py -v`

Uruchomienie testu integracyjnego HTTP (wymaga działającego backendu):

`python -m pytest tests/test_integration_http.py -v`

Test integracyjny sprawdza między innymi tworzenie, pobieranie, aktualizowanie i usuwanie książek oraz obsługę duplikatów.

### Android

Testy jednostkowe znajdują się w:

`app/src/test/java/com/example/mylibrary/BookValidationTest.kt`

Przeprowadzono 5 testów walidacji danych i wykrywania duplikatów. Wszystkie zakończyły się powodzeniem.

Testy interfejsu znajdują się w:

`app/src/androidTest/java/com/example/mylibrary/MyLibraryUiTest.kt`

Przeprowadzono 2 automatyczne testy sprawdzające wyświetlanie elementów ekranu głównego. Oba zakończyły się powodzeniem.

## 10. CI - GitHub Actions

W projekcie skonfigurowano automatyczny proces Continuous Integration.

Po wysłaniu zmian do gałęzi `master` GitHub Actions:

1. Pobiera kod z repozytorium.
2. Instaluje Python i wymagane zależności.
3. Uruchamia testy backendu.
4. Uruchamia backend i test integracyjny HTTP.
5. Buduje obraz Docker.

Proces CI został uruchomiony i zakończył się statusem Success.

## 11. Deployment

Backend został wdrożony lokalnie w kontenerze Docker.

Docker Compose odpowiada za uruchamianie kontenera oraz podłączenie trwałego wolumenu SQLite.

Przetestowano zatrzymanie i ponowne utworzenie kontenera. Zapisane książki pozostały w bazie danych.

Sprawdzono także komunikację aplikacji Android z backendem działającym w Dockerze.

Projekt nie jest publikowany na zewnętrznym serwerze. Automatyczny deployment CD nie został skonfigurowany.

## 12. Repozytorium

GitHub: https://github.com/weronikafalowka/biblioteka-mobilka

Projekt wykonany w ramach zajęć z technologii usługowych i mobilnych.