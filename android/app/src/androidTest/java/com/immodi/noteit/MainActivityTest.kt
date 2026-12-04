package com.immodi.noteit

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.printToString
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.firebase.auth.FirebaseAuth
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainActivityTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Before
    fun resetAuthentication() {
        compose.activityRule.scenario.onActivity {
            FirebaseAuth.getInstance().signOut()
        }
        compose.activityRule.scenario.recreate()
        compose.waitUntil(20_000) {
            compose.onAllNodesWithTag("auth-email").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun canCreateAccountAndCaptureNote() {
        val email = "android-test-${System.currentTimeMillis()}@example.com"

        compose.onNodeWithTag("auth-toggle").performScrollTo().performClick()
        compose.onNodeWithText("Create your account")
            .performScrollTo()
            .assertIsDisplayed()
        compose.onNodeWithTag("auth-email").performScrollTo().performTextInput(email)
        compose.onNodeWithTag("auth-password")
            .performScrollTo()
            .performTextInput("noteit-test-password")
        compose.onNodeWithTag("auth-submit")
            .performScrollTo()
            .assertIsEnabled()
            .performClick()

        try {
            compose.waitUntil(20_000) {
                compose.onAllNodesWithText("Inbox").fetchSemanticsNodes().isNotEmpty()
            }
        } catch (failure: Throwable) {
            println(compose.onRoot().printToString())
            throw failure
        }

        compose.onNodeWithTag("capture-fab").performClick()
        compose.onNodeWithTag("capture-input").performTextInput("Instrumentation capture")
        compose.onNodeWithTag("capture-submit").performClick()

        compose.waitUntil(20_000) {
            compose.onAllNodesWithText("Instrumentation capture")
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        compose.waitUntil(10_000) {
            compose.onAllNodesWithTag("capture-input").fetchSemanticsNodes().isEmpty()
        }
        compose.onAllNodesWithText("Instrumentation capture")
            .onFirst()
            .assertIsDisplayed()
    }
}
