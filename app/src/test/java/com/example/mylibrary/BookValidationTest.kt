
package com.example.mylibrary

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
import org.junit.Test

class BookValidationTest {

    private val books = listOf(
        Book(
            id = 1,
            title = "Hobbit",
            author = "J.R.R. Tolkien",
            status = "Czytam"
        )
    )

    @Test
    fun normalizationRemovesExtraSpaces() {
        assertEquals(
            "hobbit",
            normalizedBookText("  HOBBIT  ")
        )
    }

    @Test
    fun detectsDuplicateBook() {
        assertTrue(
            isDuplicateBook(
                books,
                "Hobbit",
                "J.R.R. Tolkien"
            )
        )
    }

    @Test
    fun detectsDuplicateIgnoringCaseAndSpaces() {
        assertTrue(
            isDuplicateBook(
                books,
                "  HOBBIT ",
                " j.r.r. tolkien "
            )
        )
    }

    @Test
    fun differentAuthorIsNotDuplicate() {
        assertFalse(
            isDuplicateBook(
                books,
                "Hobbit",
                "Inny Autor"
            )
        )
    }

    @Test
    fun editingSameBookIsAllowed() {
        assertFalse(
            isDuplicateBook(
                books,
                "Hobbit",
                "J.R.R. Tolkien",
                excludeId = 1
            )
        )
    }
}
