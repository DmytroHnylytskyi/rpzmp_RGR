package ua.kpi.windpower

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Інструментальний smoke-тест навігації застосунку.
 *
 * Запускає реальну MainActivity на пристрої та перевіряє, що нижня панель
 * відкриває ключові екрани продукту: панель сенсорів, графіки й журнал
 * сповіщень. Тест не залежить від мережі та даних і призначений для
 * швидкої перевірки цілісності навігаційного графа після змін UI.
 */
@RunWith(AndroidJUnit4::class)
class NavigationSmokeTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun bottomNavigation_opensCoreScreens() {
        composeRule.onNodeWithText("Сенсори").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("ПАНЕЛЬ СЕНСОРІВ").assertExists()

        composeRule.onNodeWithText("Графіки").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Суміщений графік").assertExists()

        composeRule.onNodeWithText("Сповіщення").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("ЖУРНАЛ СПОВІЩЕНЬ").assertExists()
    }
}
