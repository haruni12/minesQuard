package com.example

import android.content.Context
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.core.app.ApplicationProvider
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  private val firebaseInitRule = object : ExternalResource() {
    override fun before() {
      val context = ApplicationProvider.getApplicationContext<Context>()
      if (FirebaseApp.getApps(context).isEmpty()) {
        FirebaseApp.initializeApp(
          context,
          FirebaseOptions.Builder()
            .setProjectId("minesproject-f0c9c")
            .setApplicationId("1:79582459018:android:7da94e912e6790d6d42973")
            .setApiKey("test-api-key")
            .build(),
        )
      }
    }
  }

  private val composeTestRule = createAndroidComposeRule<MainActivity>()

  @get:Rule
  val ruleChain: RuleChain = RuleChain.outerRule(firebaseInitRule).around(composeTestRule)

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertTrue("Expected non-blank app_name", appName.isNotBlank())
  }

  @Test
  fun `main activity launches and renders auth screen without crashing`() {
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("sign_in_button").assertExists()
    val db = com.google.firebase.firestore.FirebaseFirestore.getInstance()
    assertTrue(
      "Expected matching Firestore project ID",
      db.app.options.projectId == "minesproject-f0c9c",
    )
  }
}
