package com.example.mylibrary

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import org.json.JSONArray
import java.io.IOException

// Ksiazka otrzymana z backendu
data class BackendBook(
    val id: Int,
    val title: String,
    val author: String,
    val literature: String,
    val genre: String,
    val pages: Int,
    val description: String,
    val status: String
)

// Dane wysylane podczas dodawania lub edycji
data class BookPayload(
    val title: String,
    val author: String,
    val literature: String = "",
    val genre: String = "",
    val pages: Int = 1,
    val description: String = "",
    val status: String = "Do przeczytania"
)

object BooksRepository {

    // Adres backendu widziany przez emulator Androida
    private const val BASE_URL = "https://my-library-beta-ten.vercel.app"



    private val client = OkHttpClient.Builder()
        .proxy(java.net.Proxy.NO_PROXY)
        .addInterceptor { chain ->
            val request = chain.request()
                .newBuilder()
                .header("X-API-Key", BuildConfig.MYLIBRARY_API_KEY)
                .build()

            chain.proceed(request)
        }
        .connectTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
        .build()


    private val jsonType = "application/json; charset=utf-8".toMediaType()

    // Zamiana danych ksiazki na JSON
    private fun toJson(book: BookPayload): String {
        return JSONObject().apply {
            put("title", book.title)
            put("author", book.author)
            put("literature", book.literature)
            put("genre", book.genre)
            put("pages", book.pages)
            put("description", book.description)
            put("status", book.status)
        }.toString()
    }

    // Zamiana JSON z backendu na obiekt Kotlin
    private fun parseBook(json: JSONObject): BackendBook {
        return BackendBook(
            id = json.getInt("id"),
            title = json.getString("title"),
            author = json.getString("author"),
            literature = json.optString("literature"),
            genre = json.optString("genre"),
            pages = json.optInt("pages"),
            description = json.optString("description"),
            status = json.getString("status")
        )
    }

    // Wykonanie zapytania HTTP poza glownym watkiem
    private suspend fun execute(request: Request): String =
        withContext(Dispatchers.IO) {
            android.util.Log.d("MyLibraryAPI", "Request: ${request.url}")
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()

                if (!response.isSuccessful) {
                    throw IOException(
                        "HTTP ${response.code}: $body"
                    )
                }

                body
            }
        }

    // READ - pobieranie wszystkich ksiazek
    suspend fun getBooks(): List<BackendBook> {
        val request = Request.Builder()
            .url("$BASE_URL/books")
            .get()
            .build()

        val result = JSONArray(execute(request))

        return (0 until result.length()).map { index ->
            parseBook(result.getJSONObject(index))
        }
    }

    // CREATE - dodawanie ksiazki
    suspend fun addBook(book: BookPayload): BackendBook {
        val request = Request.Builder()
            .url("$BASE_URL/books")
            .post(toJson(book).toRequestBody(jsonType))
            .build()

        return parseBook(JSONObject(execute(request)))
    }

    // UPDATE - edytowanie ksiazki
    suspend fun updateBook(
        id: Int,
        book: BookPayload
    ): BackendBook {
        val request = Request.Builder()
            .url("$BASE_URL/books/$id")
            .put(toJson(book).toRequestBody(jsonType))
            .build()

        return parseBook(JSONObject(execute(request)))
    }

    // DELETE - usuwanie ksiazki
    suspend fun deleteBook(id: Int) {
        val request = Request.Builder()
            .url("$BASE_URL/books/$id")
            .delete()
            .build()

        execute(request)
    }
}
