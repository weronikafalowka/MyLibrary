# MyLibrary backend

REST API napisane w FastAPI z bazą SQLite.

## Instalacja na Windows (PowerShell)

```powershell
cd backend
py -m venv .venv
.\.venv\Scripts\python.exe -m pip install -r requirements.txt
.\.venv\Scripts\python.exe -m uvicorn main:app --reload
```

Dokumentacja: http://127.0.0.1:8000/docs

## Testy

```powershell
.\.venv\Scripts\python.exe -m pytest -q
```

## Endpointy

- `GET /health` - stan API
- `GET /books` - lista książek
- `GET /books/{id}` - książka
- `POST /books` - dodanie
- `PUT /books/{id}` - edycja
- `DELETE /books/{id}` - usunięcie

Baza `books.db` jest tworzona automatycznie i nie jest wysyłana do GitHub.
