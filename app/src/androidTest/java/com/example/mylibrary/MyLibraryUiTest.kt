
package com.example.mylibrary

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import org.junit.Test

class MyLibraryUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun mainScreenDisplaysLibraryTitle() {
        composeRule
            .onNodeWithText("MyLibrary")
            .assertIsDisplayed()
    }

    @Test
    fun mainScreenDisplaysBookshelf() {
        composeRule
            .onNodeWithText("Twoja półka")
            .assertIsDisplayed()
    }
}
