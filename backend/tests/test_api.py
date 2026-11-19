import os
from pathlib import Path
import tempfile

from fastapi.testclient import TestClient


def test_book_crud_and_duplicates():
    with tempfile.TemporaryDirectory() as directory:
        os.environ["MYLIBRARY_DATABASE"] = str(Path(directory) / "test.db")
        # Import only after setting the database path.
        import importlib
        import main
        importlib.reload(main)

        with TestClient(main.app) as client:
            assert client.get("/health").json() == {"status": "ok"}
            assert client.get("/books").json() == []
            book = {"title": "Hobbit", "author": "J.R.R. Tolkien", "genre": "Fantasy", "pages": 320, "status": "Czytam"}
            created = client.post("/books", json=book)
            assert created.status_code == 201
            book_id = created.json()["id"]
            assert client.get(f"/books/{book_id}").json()["title"] == "Hobbit"
            assert len(client.get("/books").json()) == 1
            assert client.post("/books", json={**book, "title": " HOBBIT "}).status_code == 409
            updated = client.put(f"/books/{book_id}", json={**book, "status": "Przeczytana"})
            assert updated.status_code == 200
            assert updated.json()["status"] == "Przeczytana"
            assert client.delete(f"/books/{book_id}").status_code == 204
            assert client.get(f"/books/{book_id}").status_code == 404
