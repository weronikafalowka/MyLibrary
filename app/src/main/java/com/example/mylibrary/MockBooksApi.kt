
package com.example.mylibrary

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

// Dane ksiazki otrzymanej z Open Library
data class SearchBook(
    val title: String,
    val author: String
)

object BooksApi {

    // Prawdziwy klient HTTP - bez mock interceptora
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    suspend fun search(query: String): List<SearchBook> =
        withContext(Dispatchers.IO) {

            val phrase = query.trim()

            if (phrase.isEmpty()) {
                return@withContext emptyList()
            }

            // Budowanie adresu Open Library Search API
            val url = okhttp3.HttpUrl.Builder()
                .scheme("https")
                .host("openlibrary.org")
                .addPathSegment("search.json")
                .addQueryParameter("q", phrase)
                .addQueryParameter("fields", "title,author_name")
                .addQueryParameter("limit", "15")
                .build()

            val request = Request.Builder()
                .url(url)
                .get()
                .header("Accept", "application/json")
                .header("User-Agent", "MyLibrary/1.0 (Android student project)")
                .build()

            android.util.Log.d(
                "MyLibraryAPI",
                "Open Library request: $url"
            )

            client.newCall(request).execute().use { response ->

                if (!response.isSuccessful) {
                    throw IOException(
                        "Open Library HTTP ${response.code}"
                    )
                }

                val body = response.body?.string()
                    ?: throw IOException("Pusta odpowiedz API")

                val json = JSONObject(body)
                val documents = json.optJSONArray("docs")
                    ?: return@use emptyList()

                val books = mutableListOf<SearchBook>()

                for (i in 0 until documents.length()) {
                    val item = documents.getJSONObject(i)

                    val title = item.optString("title")
                    val authors = item.optJSONArray("author_name")

                    val author = if (
                        authors != null && authors.length() > 0
                    ) {
                        authors.optString(0, "Autor nieznany")
                    } else {
                        "Autor nieznany"
                    }

                    if (title.isNotBlank()) {
                        books.add(
                            SearchBook(
                                title = title,
                                author = author
                            )
                        )
                    }
                }

                books
            }
        }
}
