package com.example.mylibrary

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import kotlinx.coroutines.launch

private val Purple = Color(0xFF6553CC)
private val Navy = Color(0xFF202B49)
private val AppBackground = Color(0xFFF7F8FC)
private val Pastels = listOf(Color(0xFFF0EDFF), Color(0xFFEAF8F1), Color(0xFFEBF3FF), Color(0xFFFFF1E9))
private val Muted = Color(0xFF7F8AA5)
private val Statuses = listOf("Do przeczytania", "Czytam", "Przeczytana")

data class Book(
    val id: Int,
    val title: String,
    val author: String,
    val status: String,
    val description: String = "",
    val pages: String = "",
    val genre: String = "",
    val literature: String = ""
)

// Porownanie tytulu i autora bez rozrozniania wielkosci liter i nadmiarowych spacji.
private fun normalizedBookText(value: String): String =
    value.trim().replace(Regex("\\s+"), " ").lowercase(java.util.Locale.ROOT)

private fun isDuplicateBook(books: List<Book>, title: String, author: String, excludeId: Int? = null): Boolean =
    books.any { book ->
        book.id != excludeId &&
                normalizedBookText(book.title) == normalizedBookText(title) &&
                normalizedBookText(book.author) == normalizedBookText(author)
    }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = Purple, background = AppBackground)) {
                MyLibraryApp()
            }
        }
    }
}

// Konwersja danych otrzymanych z FastAPI do modelu uzywanego przez ekrany.
private fun BackendBook.toUiBook(): Book = Book(
    id = id,
    title = title,
    author = author,
    status = status,
    description = description,
    pages = pages.toString(),
    genre = genre,
    literature = literature
)

@Composable
fun MyLibraryApp() {
    // Lista z bazy SQLite, a nie zestaw testowych ksiazek w pamieci.
    val books = remember { mutableStateListOf<Book>() }
    val scope = rememberCoroutineScope()
    var screen by remember { mutableStateOf("library") }
    var selectedId by remember { mutableStateOf<Int?>(null) }
    var editingId by remember { mutableStateOf<Int?>(null) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    suspend fun refreshBooks() {
        val fromServer = BooksRepository.getBooks()
        books.clear()
        books.addAll(fromServer.map { it.toUiBook() })
    }

    // Pierwsze pobranie danych po uruchomieniu aplikacji.
    LaunchedEffect(Unit) {
        busy = true
        try {
            refreshBooks()
        } catch (e: Exception) {
            android.util.Log.e("MyLibraryAPI", "Blad pobierania ksiazek", e)
            message = "Nie mozna pobrac biblioteki: ${e.message}"
        } finally {
            busy = false
        }
    }

    // Akcje sieciowe sa wykonywane asynchronicznie. Nie blokujemy UI.
    fun runAction(action: suspend () -> Unit) {
        if (busy) return
        scope.launch {
            busy = true
            message = null
            try {
                action()
            } catch (e: Exception) {
                message = if (e.message?.contains("HTTP 409") == true) {
                    "Ta ksiazka jest juz na Twojej polce."
                } else {
                    "Blad komunikacji z backendem: ${e.message}"
                }
            } finally {
                busy = false
            }
        }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = AppBackground) {
        Box(Modifier.fillMaxSize()) {
            when (screen) {
                "library" -> LibraryScreen(
                    books = books,
                    onAdd = { if (!busy) { editingId = null; screen = "form" } },
                    onOpen = { if (!busy) { selectedId = it; screen = "details" } },
                    onDiscover = { if (!busy) screen = "discover" }
                )
                "form" -> {
                    val edited = books.firstOrNull { it.id == editingId }
                    BookFormScreen(
                        initial = edited,
                        existingBooks = books,
                        onBack = { if (!busy) screen = if (editingId == null) "library" else "details" },
                        onSave = { title, author, status, literature, genre, pages, description ->
                            if (!isDuplicateBook(books, title, author, edited?.id)) {
                                val payload = BookPayload(
                                    title = title,
                                    author = author,
                                    literature = literature,
                                    genre = genre,
                                    pages = pages.toIntOrNull() ?: 1,
                                    description = description,
                                    status = status
                                )
                                runAction {
                                    if (edited == null) {
                                        val added = BooksRepository.addBook(payload)
                                        books.add(added.toUiBook())
                                        screen = "library"
                                    } else {
                                        val updated = BooksRepository.updateBook(edited.id, payload)
                                        val index = books.indexOfFirst { it.id == edited.id }
                                        if (index >= 0) books[index] = updated.toUiBook()
                                        selectedId = updated.id
                                        screen = "details"
                                    }
                                }
                            }
                        }
                    )
                }
                "details" -> {
                    val book = books.firstOrNull { it.id == selectedId }
                    if (book == null) {
                        LaunchedEffect(selectedId) { screen = "library" }
                    } else {
                        DetailsScreen(
                            book = book,
                            onBack = { if (!busy) screen = "library" },
                            onEdit = { if (!busy) { editingId = book.id; screen = "form" } },
                            onDelete = {
                                runAction {
                                    BooksRepository.deleteBook(book.id)
                                    books.removeAll { it.id == book.id }
                                    screen = "library"
                                }
                            }
                        )
                    }
                }
                "discover" -> DiscoverScreen(
                    existingBooks = books,
                    onBack = { if (!busy) screen = "library" },
                    onAdd = { title, author ->
                        if (!isDuplicateBook(books, title, author)) {
                            runAction {
                                val added = BooksRepository.addBook(
                                    BookPayload(title = title, author = author)
                                )
                                books.add(added.toUiBook())
                                screen = "library"
                            }
                        }
                    }
                )
            }

            // Pasek stanu oraz mozliwosc ponownego pobrania ksiazek.
            if (busy || message != null) {
                Column(
                    modifier = Modifier.align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .background(Color.White.copy(alpha = 0.96f))
                        .padding(horizontal = 16.dp, vertical = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (busy) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(10.dp))
                            Text("Laczenie z baza danych...", color = Navy, fontSize = 12.sp)
                        }
                    }
                    if (message != null) {
                        Text(message.orEmpty(), color = Color(0xFFB3261E), fontSize = 12.sp)
                        TextButton(onClick = {
                            message = null
                            runAction { refreshBooks() }
                        }) { Text("Pobierz ponownie") }
                    }
                }
            }
        }
    }
}

@Composable
private fun Header(title: String, onBack: (() -> Unit)? = null) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 22.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            Text("‹", modifier = Modifier.clickable { onBack() }.padding(end = 16.dp), fontSize = 32.sp, color = Navy)
        }
        Text(title, fontSize = 21.sp, fontWeight = FontWeight.Bold, color = Navy)
    }
}

@Composable
private fun PurpleButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(13.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Purple)
    ) { Text(text, fontWeight = FontWeight.SemiBold) }
}

@Composable
private fun BottomNav(isLibrary: Boolean, onLibrary: () -> Unit, onDiscover: () -> Unit) {
    HorizontalDivider(color = Color(0xFFE9EAF2))
    Row(
        modifier = Modifier.fillMaxWidth().background(Color.White).padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        Column(
            modifier = Modifier.weight(1f).clickable { onLibrary() }.padding(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                Modifier.background(if (isLibrary) Color(0xFFF0ECFF) else Color.Transparent, CircleShape)
                    .padding(horizontal = 19.dp, vertical = 6.dp)
            ) { Text("▥", color = if (isLibrary) Purple else Muted, fontSize = 20.sp) }
            Text("MyLibrary", color = if (isLibrary) Purple else Muted, fontSize = 11.sp)
        }
        Column(
            modifier = Modifier.weight(1f).clickable { onDiscover() }.padding(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                Modifier.background(if (!isLibrary) Color(0xFFF0ECFF) else Color.Transparent, CircleShape)
                    .padding(horizontal = 19.dp, vertical = 6.dp)
            ) { Text("⌕", color = if (!isLibrary) Purple else Muted, fontSize = 20.sp) }
            Text("Odkrywaj", color = if (!isLibrary) Purple else Muted, fontSize = 11.sp)
        }
    }
}

@Composable
private fun BookCover(book: Book, index: Int, modifier: Modifier = Modifier) {
    val colors = listOf(Purple, Color(0xFF80B4C4), Color(0xFF91B9A8), Color(0xFFD39F91))
    Box(
        modifier = modifier.shadow(3.dp, RoundedCornerShape(5.dp))
            .background(colors[index.mod(colors.size)], RoundedCornerShape(5.dp))
    ) {
        Box(
            Modifier.fillMaxHeight().width(5.dp).background(Color.White.copy(alpha = 0.15f))
                .align(Alignment.CenterStart)
        )
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 7.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text("MYLIBRARY", fontSize = 5.sp, color = Color.White.copy(alpha = 0.75f), letterSpacing = 1.sp)
            Text(
                book.title, color = Color.White, fontSize = 9.sp, lineHeight = 11.sp,
                fontWeight = FontWeight.Bold, maxLines = 4, overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Text("✦  ─  ✦", color = Color.White.copy(alpha = 0.8f), fontSize = 9.sp)
        }
    }
}

@Composable
private fun StatusPill(status: String) {
    val bg = when (status) {
        "Czytam" -> Color(0xFFDBEBFF)
        "Przeczytana" -> Color(0xFFD9F4E6)
        else -> Color(0xFFE9E1FF)
    }
    val fg = when (status) {
        "Czytam" -> Color(0xFF3279B4)
        "Przeczytana" -> Color(0xFF328768)
        else -> Purple
    }
    Text(
        "●  $status", color = fg, fontSize = 10.sp,
        modifier = Modifier.background(bg, RoundedCornerShape(20.dp))
            .padding(horizontal = 9.dp, vertical = 5.dp)
    )
}

@Composable
private fun BookCard(book: Book, index: Int, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Pastels[index % Pastels.size]),
        border = BorderStroke(1.dp, Color(0xFFE8E5F2)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(modifier = Modifier.padding(11.dp), verticalAlignment = Alignment.CenterVertically) {
            BookCover(book, index, Modifier.size(width = 58.dp, height = 85.dp))
            Spacer(Modifier.width(14.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(book.title, color = Navy, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(book.author, color = Muted, fontSize = 12.sp, maxLines = 1)
                StatusPill(book.status)
            }
        }
    }
}

@Composable
private fun LibraryScreen(books: List<Book>, onAdd: () -> Unit, onOpen: (Int) -> Unit, onDiscover: () -> Unit) {
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("Wszystkie") }
    val filtered = books.filter { book ->
        (filter == "Wszystkie" || book.status == filter) &&
                (book.title.contains(query, true) || book.author.contains(query, true))
    }
    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.weight(1f).padding(horizontal = 20.dp).padding(top = 22.dp)) {
            Text("TWOJA KOLEKCJA", color = Purple, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("MyLibrary", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Navy)
                Button(
                    onClick = onAdd,
                    modifier = Modifier.size(48.dp),
                    contentPadding = PaddingValues(0.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Purple)
                ) { Text("+", fontSize = 26.sp, fontWeight = FontWeight.Light) }
            }
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = query, onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(), singleLine = true,
                placeholder = { Text("Szukaj w swojej bibliotece", fontSize = 13.sp) },
                shape = RoundedCornerShape(15.dp), leadingIcon = { Text("⌕", fontSize = 22.sp, color = Purple) },
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = Color.White, focusedContainerColor = Color.White,
                    unfocusedBorderColor = Color(0xFFEDF0F6), focusedBorderColor = Purple
                )
            )
            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Wszystkie", "Czytam", "Przeczytana", "Do przeczytania").forEach { item ->
                    val selected = filter == item
                    val count = if (item == "Wszystkie") books.size else books.count { it.status == item }
                    Text(
                        "$item  $count",
                        modifier = Modifier.background(if (selected) Purple else Color(0xFFE8EDFA), RoundedCornerShape(20.dp))
                            .clickable { filter = item }.padding(horizontal = 11.dp, vertical = 8.dp),
                        color = if (selected) Color.White else Navy,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        fontSize = 10.sp, maxLines = 1
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
            Text("Twoja półka", color = Navy, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(Modifier.height(10.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                items(filtered, key = { it.id }) { book ->
                    BookCard(book, books.indexOf(book).coerceAtLeast(0)) { onOpen(book.id) }
                }
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFEEE9FF)),
                        modifier = Modifier.fillMaxWidth().clickable { onDiscover() },
                        shape = RoundedCornerShape(15.dp)
                    ) {
                        Text("◎  Znajdź kolejną książkę     →", modifier = Modifier.padding(17.dp), color = Purple, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        BottomNav(isLibrary = true, onLibrary = {}, onDiscover = onDiscover)
    }
}

@Composable
private fun BookFormScreen(
    initial: Book?,
    existingBooks: List<Book>,
    onBack: () -> Unit,
    onSave: (String, String, String, String, String, String, String) -> Unit
) {
    var title by remember(initial?.id) { mutableStateOf(initial?.title ?: "") }
    var author by remember(initial?.id) { mutableStateOf(initial?.author ?: "") }
    var status by remember(initial?.id) { mutableStateOf(initial?.status ?: "Do przeczytania") }
    var literature by remember(initial?.id) { mutableStateOf(initial?.literature ?: "") }
    var genre by remember(initial?.id) { mutableStateOf(initial?.genre ?: "") }
    var pages by remember(initial?.id) { mutableStateOf(initial?.pages ?: "") }
    var description by remember(initial?.id) { mutableStateOf(initial?.description ?: "") }
    val duplicate = title.isNotBlank() && author.isNotBlank() &&
            isDuplicateBook(existingBooks, title, author, initial?.id)
    val valid = title.isNotBlank() && author.isNotBlank() && !duplicate &&
            (pages.isBlank() || pages.toIntOrNull()?.let { it > 0 } == true)

    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 16.dp)) {
        Header(if (initial == null) "Dodaj książkę" else "Edytuj książkę", onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFFF0EDFF)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    Text("Nowa historia na Twojej półce", color = Navy, fontWeight = FontWeight.Bold)
                    Text("Uzupełnij informacje o książce.", fontSize = 12.sp, color = Muted)
                }
            }
            Spacer(Modifier.height(16.dp))
            Text("Tytuł *", fontWeight = FontWeight.SemiBold, color = Navy)
            OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), singleLine = true,
                shape = RoundedCornerShape(12.dp), placeholder = { Text("Tytuł książki") })
            Spacer(Modifier.height(10.dp))
            Text("Autor *", fontWeight = FontWeight.SemiBold, color = Navy)
            OutlinedTextField(author, { author = it }, Modifier.fillMaxWidth(), singleLine = true,
                shape = RoundedCornerShape(12.dp), placeholder = { Text("Imię i nazwisko autora") })
            if (duplicate) {
                Spacer(Modifier.height(6.dp))
                Text("Ta książka jest już na Twojej półce.",
                    color = Color(0xFFB3261E), fontSize = 12.sp)
            }
            Spacer(Modifier.height(10.dp))
            Text("Rodzaj literatury", fontWeight = FontWeight.SemiBold, color = Navy)
            OutlinedTextField(literature, { literature = it }, Modifier.fillMaxWidth(), singleLine = true,
                shape = RoundedCornerShape(12.dp), placeholder = { Text("np. Literatura piękna") })
            Spacer(Modifier.height(10.dp))
            Text("Gatunek", fontWeight = FontWeight.SemiBold, color = Navy)
            OutlinedTextField(genre, { genre = it }, Modifier.fillMaxWidth(), singleLine = true,
                shape = RoundedCornerShape(12.dp), placeholder = { Text("np. Fantasy, kryminał") })
            Spacer(Modifier.height(10.dp))
            Text("Liczba stron", fontWeight = FontWeight.SemiBold, color = Navy)
            OutlinedTextField(
                value = pages,
                onValueChange = { if (it.all(Char::isDigit)) pages = it },
                modifier = Modifier.fillMaxWidth(), singleLine = true,
                shape = RoundedCornerShape(12.dp),
                placeholder = { Text("np. 320") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                isError = pages.isNotBlank() && (pages.toIntOrNull()?.let { it > 0 } != true)
            )
            Spacer(Modifier.height(10.dp))
            Text("Opis książki", fontWeight = FontWeight.SemiBold, color = Navy)
            OutlinedTextField(
                value = description, onValueChange = { description = it },
                modifier = Modifier.fillMaxWidth().heightIn(min = 100.dp),
                minLines = 3, maxLines = 5, shape = RoundedCornerShape(12.dp),
                placeholder = { Text("Krótki opis (opcjonalnie)") }
            )
            Spacer(Modifier.height(18.dp))
            Text("Status czytania", color = Navy, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Statuses.forEachIndexed { index, option ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                        .background(Pastels[(index + 2) % Pastels.size], RoundedCornerShape(13.dp))
                        .clickable { status = option }.padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = status == option, onClick = { status = option },
                        colors = RadioButtonDefaults.colors(selectedColor = Purple)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(option, color = Navy, fontSize = 14.sp)
                }
            }
            Spacer(Modifier.height(10.dp))
        }
        Spacer(Modifier.height(10.dp))
        Button(
            onClick = {
                if (valid) onSave(title.trim(), author.trim(), status, literature.trim(),
                    genre.trim(), pages.trim(), description.trim())
            },
            enabled = valid,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(13.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Purple)
        ) { Text("✓  Zapisz", fontWeight = FontWeight.SemiBold) }
    }
}

@Composable
private fun DetailsScreen(book: Book, onBack: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    var confirmDelete by remember { mutableStateOf(false) }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false }, title = { Text("Usunąć książkę?") },
            text = { Text("Książka zostanie usunięta z Twojej biblioteki.") },
            confirmButton = { TextButton(onClick = onDelete) { Text("Usuń") } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Anuluj") } }
        )
    }
    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Header("Szczegóły książki", onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Box(
                Modifier.fillMaxWidth().height(215.dp).background(Color(0xFFFFF3E8), RoundedCornerShape(20.dp)),
                contentAlignment = Alignment.Center
            ) { BookCover(book, 0, Modifier.size(width = 115.dp, height = 165.dp)) }
            Spacer(Modifier.height(18.dp))
            Text(book.title, fontSize = 23.sp, fontWeight = FontWeight.Bold, color = Navy)
            Text(book.author, color = Color(0xFF8B96AC), fontSize = 14.sp)
            Spacer(Modifier.height(8.dp))
            StatusPill(book.status)
            Spacer(Modifier.height(22.dp))
            Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(14.dp)) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Rodzaj literatury: ${book.literature.ifBlank { "Brak danych" }}", color = Navy, fontSize = 13.sp)
                    Text("Gatunek: ${book.genre.ifBlank { "Brak danych" }}", color = Navy, fontSize = 13.sp)
                    Text("Liczba stron: ${book.pages.ifBlank { "Brak danych" }}", color = Navy, fontSize = 13.sp)
                }
            }
            Spacer(Modifier.height(20.dp))
            Text("O książce", fontWeight = FontWeight.Bold, color = Navy)
            Spacer(Modifier.height(8.dp))
            Text(book.description.ifBlank { "Brak opisu tej książki." }, color = Color(0xFF72809D), fontSize = 14.sp)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PurpleButton("✎  Edytuj", Modifier.weight(1f), onEdit)
            OutlinedButton(onClick = { confirmDelete = true }, modifier = Modifier.weight(1f).height(48.dp), shape = RoundedCornerShape(13.dp)) {
                Text("Usuń", color = Color(0xFFD84B61))
            }
        }
    }
}

@Composable
private fun DiscoverScreen(existingBooks: List<Book>, onBack: () -> Unit, onAdd: (String, String) -> Unit) {
    val context = LocalContext.current
    val preferences = remember(context) {
        context.getSharedPreferences("mylibrary_search_history", Context.MODE_PRIVATE)
    }
    // Historia jest zapisywana lokalnie, więc pozostaje po zamknięciu aplikacji.
    val recentSearches = remember {
        mutableStateListOf<String>().apply {
            addAll(preferences.getString("queries", "")
                .orEmpty().split("\n").filter { it.isNotBlank() }.take(5))
        }
    }
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<SearchBook>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var searched by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun performSearch(text: String = query) {
        val phrase = text.trim()
        if (phrase.isEmpty() || loading) return
        query = phrase
        recentSearches.removeAll { it.equals(phrase, ignoreCase = true) }
        recentSearches.add(0, phrase)
        while (recentSearches.size > 5) recentSearches.removeAt(recentSearches.lastIndex)
        preferences.edit { putString("queries", recentSearches.joinToString("\n")) }
        scope.launch {
            loading = true
            error = null
            searched = true
            try {
                results = BooksApi.search(phrase)
            } catch (e: Exception) {
                results = emptyList()
                error = "Nie udało się pobrać książek: ${e.message}"
            } finally {
                loading = false
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).padding(horizontal = 20.dp).padding(top = 22.dp)) {
            Header("Wyszukaj książkę", onBack)
            Text("Szukaj książki", color = Navy, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                OutlinedTextField(
                    value = query, onValueChange = { query = it }, modifier = Modifier.weight(1f), singleLine = true,
                    placeholder = { Text("Tytuł lub autor") }, shape = RoundedCornerShape(12.dp)
                )
                PurpleButton("Szukaj") { performSearch() }
            }
            Spacer(Modifier.height(10.dp))
            Spacer(Modifier.height(16.dp))

            // Historia wyszukiwania znajduje się nad wynikami i jest zawsze widoczna,
            // jeśli użytkownik wyszukiwał już jakąś frazę.
            if (recentSearches.isNotEmpty()) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Ostatnie wyszukiwania", fontSize = 15.sp,
                        fontWeight = FontWeight.Bold, color = Navy)
                    TextButton(onClick = {
                        recentSearches.clear()
                        preferences.edit { remove("queries") }
                    }) { Text("Wyczyść", fontSize = 12.sp, color = Purple) }
                }
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    recentSearches.forEach { phrase ->
                        Surface(onClick = { performSearch(phrase) },
                            color = Color(0xFFF0EDFF), shape = RoundedCornerShape(18.dp)) {
                            Text("◷  $phrase", Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                color = Navy, fontSize = 12.sp)
                        }
                    }
                }
                Spacer(Modifier.height(17.dp))
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                Text("Wyniki wyszukiwania", fontSize = 17.sp,
                    fontWeight = FontWeight.Bold, color = Navy)
                if (searched && !loading && error == null) {
                    Text("${results.size} książek", fontSize = 11.sp, color = Muted)
                }
            }
            Spacer(Modifier.height(12.dp))
            if (loading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            if (error != null) Text(error!!, color = Color(0xFFB3261E), fontSize = 12.sp)
            if (searched && !loading && error == null && results.isEmpty()) {
                Text("Nie znaleziono książek", color = Muted)
            }
            if (!searched) {
                Text("Wpisz tytuł lub autora, aby przeszukać katalog książek.",
                    color = Muted, fontSize = 13.sp)
            }
            Spacer(Modifier.height(5.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(results) { book ->
                    val index = results.indexOf(book)
                    Card(colors = CardDefaults.cardColors(containerColor = Pastels[index % Pastels.size]),
                        shape = RoundedCornerShape(16.dp)) {
                        Row(Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            BookCover(Book(0, book.title, book.author, ""), index,
                                Modifier.size(width = 55.dp, height = 80.dp))
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(book.title, fontWeight = FontWeight.Bold, color = Navy, fontSize = 13.sp)
                                Text(book.author, color = Color.Gray, fontSize = 12.sp)
                                val alreadyAdded = isDuplicateBook(existingBooks, book.title, book.author)
                                TextButton(
                                    onClick = { onAdd(book.title, book.author) },
                                    enabled = !alreadyAdded
                                ) {
                                    Text(
                                        if (alreadyAdded) "✓ Już na półce" else "+ Dodaj do biblioteki",
                                        color = if (alreadyAdded) Muted else Purple,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        BottomNav(false, onLibrary = onBack, onDiscover = {})
    }
}