
import importlib

from fastapi.testclient import TestClient


def test_api_key_authentication(tmp_path, monkeypatch):
    # Osobna baza testowa i przykładowy klucz.
    monkeypatch.setenv(
        "MYLIBRARY_DATABASE",
        str(tmp_path / "auth_test.db")
    )
    monkeypatch.setenv("API_KEY", "testowy-klucz-123")

    import main
    importlib.reload(main)

    try:
        with TestClient(main.app) as client:

            # TEST 1 - brak klucza API
            response = client.get("/books")
            assert response.status_code == 401

            # TEST 2 - nieprawidłowy klucz API
            response = client.get(
                "/books",
                headers={"X-API-Key": "zly-klucz"}
            )
            assert response.status_code == 401

            # TEST 3 - poprawny klucz API
            response = client.get(
                "/books",
                headers={"X-API-Key": "testowy-klucz-123"}
            )
            assert response.status_code == 200
            assert response.json() == []

            # TEST 4 - dodawanie bez klucza jest zabronione
            book = {
                "title": "Hobbit",
                "author": "J.R.R. Tolkien",
                "status": "Czytam"
            }

            response = client.post("/books", json=book)
            assert response.status_code == 401

            # TEST 5 - dodawanie z kluczem działa
            response = client.post(
                "/books",
                json=book,
                headers={"X-API-Key": "testowy-klucz-123"}
            )
            assert response.status_code == 201
            assert response.json()["title"] == "Hobbit"

    finally:
        main.engine.dispose()
