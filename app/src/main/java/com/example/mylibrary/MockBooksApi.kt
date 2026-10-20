package com.example.mylibrary

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.json.JSONArray
import org.json.JSONObject

// Dane demonstracyjne zastępują odpowiedź z zewnętrznego serwera.
data class SearchBook(val title: String, val author: String)

class MockBooksInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (request.url.host != "openlibrary.org" || request.url.encodedPath != "/search.json") {
            return chain.proceed(request)
        }

        val query = request.url.queryParameter("q").orEmpty().trim()
        val all = listOf(
            SearchBook("Biblioteka o północy", "Matt Haig"),
            SearchBook("Biblioteka w Paryżu", "Janet Skeslien Charles"),
            SearchBook("Biblioteka utraconych i odnalezionych książek", "Phaedra Patrick"),
            SearchBook("Hobbit", "J.R.R. Tolkien"),
            SearchBook("Władca Pierścieni", "J.R.R. Tolkien"),
            SearchBook("Mały Książę", "Antoine de Saint-Exupéry"),
            SearchBook("Lalka", "Bolesław Prus"),
            SearchBook("Duma i uprzedzenie", "Jane Austen"),
            SearchBook("Zbrodnia i kara", "Fiodor Dostojewski"),
            SearchBook("Rok 1984", "George Orwell"),
            SearchBook("Folwark zwierzęcy", "George Orwell"),
            SearchBook("Harry Potter i Kamień Filozoficzny", "J.K. Rowling"),
            SearchBook("Harry Potter i Komnata Tajemnic", "J.K. Rowling"),
            SearchBook("Igrzyska śmierci", "Suzanne Collins"),
            SearchBook("Diuna", "Frank Herbert"),
            SearchBook("Wiedźmin: Ostatnie życzenie", "Andrzej Sapkowski"),
            SearchBook("Wiedźmin: Miecz przeznaczenia", "Andrzej Sapkowski"),
            SearchBook("Solaris", "Stanisław Lem"),
            SearchBook("Czuły narrator", "Olga Tokarczuk"),
            SearchBook("Bieguni", "Olga Tokarczuk")
        )
        val matches = all.filter {
            query.isBlank() || it.title.contains(query, ignoreCase = true) ||
                    it.author.contains(query, ignoreCase = true)
        }
        // Struktura podobna do odpowiedzi Open Library Search API.
        val docs = JSONArray().apply {
            matches.forEach { book ->
                put(JSONObject().put("title", book.title)
                    .put("author_name", JSONArray().put(book.author)))
            }
        }
        val payload = JSONObject().put("numFound", matches.size).put("docs", docs).toString()
        return Response.Builder()
            .request(request)
            .protocol(okhttp3.Protocol.HTTP_1_1)
            .code(200)
            .message("OK (mock)")
            .body(payload.toResponseBody("application/json; charset=utf-8".toMediaType()))
            .build()
    }
}

object BooksApi {
    // Na laboratorium 4 wystarczy zmienić klienta na OkHttpClient(), aby używać prawdziwego API.
    private val client = OkHttpClient.Builder().addInterceptor(MockBooksInterceptor()).build()

    suspend fun search(query: String): List<SearchBook> = withContext(Dispatchers.IO) {
        val url = okhttp3.HttpUrl.Builder()
            .scheme("https")
            .host("openlibrary.org")
            .addPathSegment("search.json")
            .addQueryParameter("q", query)
            .build()
        val request = Request.Builder().url(url).get().build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("HTTP ${response.code}")
            val json = JSONObject(response.body?.string() ?: error("Pusta odpowiedź"))
            val docs = json.getJSONArray("docs")
            List(docs.length()) { index ->
                val item = docs.getJSONObject(index)
                SearchBook(item.getString("title"), item.getJSONArray("author_name").getString(0))
            }
        }
    }
}
