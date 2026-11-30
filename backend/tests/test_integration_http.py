
import uuid

import httpx


BASE_URL = "http://127.0.0.1:8000"


def test_integration_http():
    # Unikalny tytul zapobiega kolizji z innymi ksiazkami
    title = f"Test integracyjny {uuid.uuid4().hex[:8]}"

    book = {
        "title": title,
        "author": "Autor Testowy",
        "literature": "Literatura piekna",
        "genre": "Fantasy",
        "pages": 320,
        "description": "Automatyczny test integracyjny",
        "status": "Czytam"
    }

    book_id = None

    with httpx.Client(base_url=BASE_URL, timeout=10) as client:
        try:
            # 1. Sprawdzenie serwera
            response = client.get("/health")
            assert response.status_code == 200

            # 2. Dodanie ksiazki
            response = client.post("/books", json=book)
            assert response.status_code == 201
            book_id = response.json()["id"]

            # 3. Pobranie zapisanej ksiazki
            response = client.get(f"/books/{book_id}")
            assert response.status_code == 200
            assert response.json()["title"] == title

            # 4. Blokada duplikatow
            response = client.post("/books", json=book)
            assert response.status_code == 409

            # 5. Aktualizacja statusu
            updated = {**book, "status": "Przeczytana"}
            response = client.put(
                f"/books/{book_id}", json=updated
            )
            assert response.status_code == 200
            assert response.json()["status"] == "Przeczytana"

            # 6. Sprawdzenie odczytu po aktualizacji
            response = client.get(f"/books/{book_id}")
            assert response.json()["status"] == "Przeczytana"

        finally:
            # 7. Usuniecie danych testowych
            if book_id is not None:
                response = client.delete(f"/books/{book_id}")
                assert response.status_code == 204

                # 8. Sprawdzenie usuniecia
                response = client.get(f"/books/{book_id}")
                assert response.status_code == 404
