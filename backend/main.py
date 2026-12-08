from contextlib import asynccontextmanager
from pathlib import Path
import os

from dotenv import load_dotenv
from fastapi import FastAPI, HTTPException, status, Depends, Security
from fastapi.security import APIKeyHeader
import secrets
from pydantic import BaseModel, Field, field_validator
from sqlalchemy import (
    Column, Integer, MetaData, String, Table, Text,
    UniqueConstraint, create_engine, delete, insert, select, update,
)
from sqlalchemy.exc import IntegrityError

# Lokalny Docker ustawia MYLIBRARY_DATABASE i korzysta z SQLite.
# Dla wdrozenia w chmurze ustaw DATABASE_URL (PostgreSQL / Neon).
# W testach MYLIBRARY_DATABASE ma pierwszenstwo, by nie dotykac Neon.
load_dotenv(Path(__file__).resolve().parent / ".env", override=False)
LOCAL_DB_PATH = Path(os.getenv("MYLIBRARY_DATABASE", str(Path(__file__).resolve().parent / "books.db")))
if os.getenv("MYLIBRARY_DATABASE") or not os.getenv("DATABASE_URL"):
    LOCAL_DB_PATH.parent.mkdir(parents=True, exist_ok=True)
    DATABASE_URL = f"sqlite:///{LOCAL_DB_PATH.as_posix()}"
else:
    DATABASE_URL = os.environ["DATABASE_URL"]
    if DATABASE_URL.startswith("postgresql://"):
        DATABASE_URL = DATABASE_URL.replace("postgresql://", "postgresql+psycopg://", 1)

engine = create_engine(DATABASE_URL, pool_pre_ping=True)
metadata = MetaData()
books_table = Table(
    "books", metadata,
    Column("id", Integer, primary_key=True, autoincrement=True),
    Column("title", String(200), nullable=False),
    Column("author", String(200), nullable=False),
    Column("literature", String(100), nullable=False, default=""),
    Column("genre", String(100), nullable=False, default=""),
    Column("pages", Integer, nullable=True),
    Column("description", Text, nullable=False, default=""),
    Column("status", String(30), nullable=False, default="Do przeczytania"),
    Column("title_key", String(200), nullable=False),
    Column("author_key", String(200), nullable=False),
    UniqueConstraint("title_key", "author_key"),
)
STATUSES = {"Do przeczytania", "Czytam", "Przeczytana"}


def initialize_database():
    metadata.create_all(engine)



@asynccontextmanager
async def lifespan(app: FastAPI):
    initialize_database()
    try:
        yield
    finally:
        engine.dispose()



app = FastAPI(title="MyLibrary API", version="1.0.0", lifespan=lifespan)

# Klucz wymagany przy korzystaniu z PostgreSQL.
api_key_header = APIKeyHeader(
    name="X-API-Key",
    auto_error=False
)

def verify_api_key(key: str | None = Security(api_key_header)):
    expected_key = os.getenv("API_KEY")

    # Lokalna wersja SQLite nie wymaga klucza.
    if engine.dialect.name == "sqlite" and not expected_key:
        return

    if not expected_key:
        raise HTTPException(
            status_code=503,
            detail="API_KEY nie jest skonfigurowany"
        )

    if not key or not secrets.compare_digest(key, expected_key):
        raise HTTPException(
            status_code=401,
            detail="Nieprawidlowy lub brakujacy klucz API"
        )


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
            raise ValueError("Pole nie moze byc puste")
        return value

    @field_validator("status")
    @classmethod
    def valid_status(cls, value: str):
        if value not in STATUSES:
            raise ValueError("Niepoprawny status ksiazki")
        return value


class Book(BookInput):
    id: int


def book_values(book: BookInput):
    return {
        "title": book.title,
        "author": book.author,
        "literature": book.literature,
        "genre": book.genre,
        "pages": book.pages,
        "description": book.description,
        "status": book.status,
        "title_key": book.title.casefold(),
        "author_key": book.author.casefold(),
    }


def get_record(connection, book_id: int):
    record = connection.execute(
        select(books_table).where(books_table.c.id == book_id)
    ).mappings().first()
    if record is None:
        raise HTTPException(status_code=404, detail="Nie znaleziono ksiazki")
    return dict(record)


@app.get("/health")
def health():
    return {"status": "ok"}


@app.get("/books", response_model=list[Book], dependencies=[Depends(verify_api_key)])
def list_books():
    with engine.connect() as connection:
        return [dict(row) for row in connection.execute(
            select(books_table).order_by(books_table.c.id.desc())
        ).mappings().all()]


@app.get("/books/{book_id}", response_model=Book, dependencies=[Depends(verify_api_key)])
def get_book(book_id: int):
    with engine.connect() as connection:
        return get_record(connection, book_id)



@app.post("/books", response_model=Book, status_code=status.HTTP_201_CREATED, dependencies=[Depends(verify_api_key)])
def create_book(book: BookInput):
    try:
        with engine.begin() as connection:
            result = connection.execute(insert(books_table).values(**book_values(book)))
            book_id = result.inserted_primary_key[0]
            return get_record(connection, book_id)
    except IntegrityError:
        raise HTTPException(status_code=409, detail="Ta ksiazka jest juz na polce")


@app.put("/books/{book_id}", response_model=Book, dependencies=[Depends(verify_api_key)])
def update_book(book_id: int, book: BookInput):
    try:
        with engine.begin() as connection:
            result = connection.execute(
                update(books_table).where(books_table.c.id == book_id).values(**book_values(book))
            )
            if result.rowcount == 0:
                raise HTTPException(status_code=404, detail="Nie znaleziono ksiazki")
            return get_record(connection, book_id)
    except IntegrityError:
        raise HTTPException(status_code=409, detail="Ta ksiazka jest juz na polce")



@app.delete("/books/{book_id}", status_code=status.HTTP_204_NO_CONTENT, dependencies=[Depends(verify_api_key)])
def delete_book(book_id: int):
    with engine.begin() as connection:
        result = connection.execute(
            delete(books_table).where(books_table.c.id == book_id)
        )
        if result.rowcount == 0:
            raise HTTPException(status_code=404, detail="Nie znaleziono ksiazki")
    return None
