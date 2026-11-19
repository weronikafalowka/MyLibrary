from contextlib import asynccontextmanager, contextmanager
from pathlib import Path
import os
import sqlite3

from fastapi import FastAPI, HTTPException, status
from pydantic import BaseModel, Field, field_validator

DATABASE = Path(os.getenv("MYLIBRARY_DATABASE", str(Path(__file__).resolve().parent / "books.db")))
STATUSES = {"Do przeczytania", "Czytam", "Przeczytana"}



@contextmanager
def connection():
    db = sqlite3.connect(DATABASE)
    db.row_factory = sqlite3.Row

    try:
        yield db
        db.commit()
    except Exception:
        db.rollback()
        raise
    finally:
        db.close()



def initialize_database():
    DATABASE.parent.mkdir(parents=True, exist_ok=True)
    with connection() as db:
        db.execute("""
            CREATE TABLE IF NOT EXISTS books (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                title TEXT NOT NULL,
                author TEXT NOT NULL,
                literature TEXT NOT NULL DEFAULT '',
                genre TEXT NOT NULL DEFAULT '',
                pages INTEGER,
                description TEXT NOT NULL DEFAULT '',
                status TEXT NOT NULL DEFAULT 'Do przeczytania',
                title_key TEXT NOT NULL,
                author_key TEXT NOT NULL,
                UNIQUE(title_key, author_key)
            )
        """)


@asynccontextmanager
async def lifespan(app: FastAPI):
    initialize_database()
    yield


app = FastAPI(title="MyLibrary API", version="1.0.0", lifespan=lifespan)


class BookInput(BaseModel):
    title: str = Field(min_length=1, max_length=200)
    author: str = Field(min_length=1, max_length=200)
    literature: str = Field(default="", max_length=100)
    genre: str = Field(default="", max_length=100)
    pages: int | None = Field(default=None, gt=0)
    description: str = Field(default="", max_length=3000)
    status: str = "Do przeczytania"

    @field_validator("title", "author")
    @classmethod
    def nonblank(cls, value: str):
        value = " ".join(value.split())
        if not value:
            raise ValueError("Pole nie może być puste")
        return value

    @field_validator("status")
    @classmethod
    def valid_status(cls, value: str):
        if value not in STATUSES:
            raise ValueError("Status musi mieć wartość: Do przeczytania, Czytam, Przeczytana")
        return value


class Book(BookInput):
    id: int


def public_book(row: sqlite3.Row):
    return {key: row[key] for key in ("id", "title", "author", "literature", "genre", "pages", "description", "status")}


def book_values(book: BookInput):
    return (
        book.title, book.author, book.literature, book.genre,
        book.pages, book.description, book.status,
        book.title.casefold(), book.author.casefold(),
    )


@app.get("/health")
def health():
    return {"status": "ok"}


@app.get("/books", response_model=list[Book])
def list_books():
    with connection() as db:
        rows = db.execute("SELECT * FROM books ORDER BY id DESC").fetchall()
        return [public_book(row) for row in rows]


@app.get("/books/{book_id}", response_model=Book)
def get_book(book_id: int):
    with connection() as db:
        row = db.execute("SELECT * FROM books WHERE id = ?", (book_id,)).fetchone()
        if row is None:
            raise HTTPException(status_code=404, detail="Nie znaleziono książki")
        return public_book(row)


@app.post("/books", response_model=Book, status_code=status.HTTP_201_CREATED)
def create_book(book: BookInput):
    try:
        with connection() as db:
            cursor = db.execute("""
                INSERT INTO books
                (title, author, literature, genre, pages, description, status, title_key, author_key)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
            """, book_values(book))
            row = db.execute("SELECT * FROM books WHERE id = ?", (cursor.lastrowid,)).fetchone()
            return public_book(row)
    except sqlite3.IntegrityError:
        raise HTTPException(status_code=409, detail="Ta książka jest już na półce")


@app.put("/books/{book_id}", response_model=Book)
def update_book(book_id: int, book: BookInput):
    try:
        with connection() as db:
            cursor = db.execute("""
                UPDATE books
                SET title=?, author=?, literature=?, genre=?, pages=?, description=?,
                    status=?, title_key=?, author_key=?
                WHERE id=?
            """, (*book_values(book), book_id))
            if cursor.rowcount == 0:
                raise HTTPException(status_code=404, detail="Nie znaleziono książki")
            row = db.execute("SELECT * FROM books WHERE id = ?", (book_id,)).fetchone()
            return public_book(row)
    except sqlite3.IntegrityError:
        raise HTTPException(status_code=409, detail="Ta książka jest już na półce")


@app.delete("/books/{book_id}", status_code=status.HTTP_204_NO_CONTENT)
def delete_book(book_id: int):
    with connection() as db:
        cursor = db.execute("DELETE FROM books WHERE id = ?", (book_id,))
        if cursor.rowcount == 0:
            raise HTTPException(status_code=404, detail="Nie znaleziono książki")
    return None
