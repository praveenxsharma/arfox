/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package mozilla.components.compose.menu.ui

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import mozilla.components.compose.base.text.Text
import mozilla.components.compose.base.theme.AcornTheme
import mozilla.components.compose.menu.data.MenuItemTitle
import mozilla.components.compose.menu.data.StandardMenuItem
import mozilla.components.compose.menu.store.MenuEvent
import mozilla.components.ui.icons.R as iconsR
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w720dp-h1280dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ArfoxSecondaryGridMenuTest {
    @get:Rule val composeTestRule = createComposeRule()

    @Test
    fun `four secondary library items never render as the removed mid-menu grid`() {
        val events = mutableListOf<MenuEvent>()
        composeTestRule.setContent {
            CompositionLocalProvider(
                LocalLayeredMenuChrome provides true,
                LocalFloatingMenuChrome provides true,
                LocalArfoxPrimaryActions provides false,
            ) {
                AcornTheme {
                    ListMenuItemsGroup(
                        items = ENGLISH.mapIndexed { index, label ->
                            StandardMenuItem(
                                title = MenuItemTitle(Text.String(label)),
                                icon = MenuItemIconRes(iconsR.drawable.mozac_ic_settings_24),
                                onClickEvent = Clicked(index),
                            )
                        },
                        onClick = { events += it },
                        modifier = Modifier.width(320.dp),
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("ARFOX_MENU_SECONDARY_GRID").assertDoesNotExist()
        ENGLISH.forEachIndexed { index, label ->
            assertFullLabel(label, singleLine = true)
            composeTestRule.onNodeWithText(label)
                .assertHasClickAction()
                .assertWidthIsAtLeast(48.dp)
                .assertHeightIsAtLeast(48.dp)
                .assert(
                    SemanticsMatcher("Item is row $index column 0") { node ->
                        node.config.getOrNull(SemanticsProperties.CollectionItemInfo)?.let {
                            it.rowIndex == index && it.columnIndex == 0
                        } == true
                    },
                )
                .performClick()
        }
        assertEquals(ENGLISH.indices.map(::Clicked), events)
    }

    @Test
    fun `four primary actions stay on a single row with accessible targets`() {
        val labels = listOf("Reader", "Find", "Share", "Copy")
        val events = mutableListOf<MenuEvent>()
        composeTestRule.setContent {
            CompositionLocalProvider(
                LocalLayeredMenuChrome provides true,
                LocalFloatingMenuChrome provides true,
                LocalArfoxPrimaryActions provides true,
            ) {
                AcornTheme {
                    MenuGridContainer(
                        items = labels.mapIndexed { index, label ->
                            StandardMenuItem(
                                title = MenuItemTitle(Text.String(label)),
                                icon = MenuItemIconRes(iconsR.drawable.mozac_ic_settings_24),
                                onClickEvent = Clicked(index),
                            )
                        },
                        onInteraction = { events += it },
                        modifier = Modifier.width(320.dp),
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("ARFOX_MENU_SECONDARY_GRID").assertDoesNotExist()
        labels.forEachIndexed { index, label ->
            composeTestRule.onNodeWithText(label)
                .assertHasClickAction()
                .assertWidthIsAtLeast(48.dp)
                .assertHeightIsAtLeast(48.dp)
                .performClick()
        }
        assertEquals(labels.indices.map(::Clicked), events)
    }

    @Test
    fun `large text segmented list rows stay full width without clipping labels`() {
        val labels = listOf("Lesezeichen", "Browserverlauf", "Heruntergeladene Dateien", "Gespeicherte Passwörter")
        val events = mutableListOf<MenuEvent>()
        composeTestRule.setContent {
            CompositionLocalProvider(
                LocalDensity provides Density(LocalDensity.current.density, 2f),
                LocalLayeredMenuChrome provides true,
                LocalFloatingMenuChrome provides true,
            ) {
                AcornTheme {
                    ListMenuItemsGroup(
                        items = labels.mapIndexed { index, label ->
                            StandardMenuItem(
                                title = MenuItemTitle(Text.String(label)),
                                icon = MenuItemIconRes(iconsR.drawable.mozac_ic_settings_24),
                                onClickEvent = Clicked(index),
                            )
                        },
                        onClick = { events += it },
                        modifier = Modifier.width(320.dp),
                    )
                }
            }
        }

        labels.forEach { label ->
            assertFullLabel(label, singleLine = false)
            composeTestRule.onNodeWithText(label).assertHasClickAction().performClick()
        }
        assertEquals(labels.indices.map(::Clicked), events)
    }

    private fun assertFullLabel(label: String, singleLine: Boolean) {
        val node = composeTestRule.onNodeWithText(label, useUnmergedTree = true).fetchSemanticsNode()
        composeTestRule.runOnIdle {
            val layouts = mutableListOf<TextLayoutResult>()
            val obtained = node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(layouts)
            assertEquals("Layout action for '$label'", true, obtained)
            assertEquals("Layout count for '$label'", 1, layouts.size)
            val layout = layouts.single()
            val lastLine = layout.lineCount - 1
            assertEquals(label, layout.layoutInput.text.text)
            assertTrue(!layout.hasVisualOverflow)
            assertTrue(lastLine >= 0 && (!singleLine || layout.lineCount == 1))
            assertTrue((0..lastLine).none { layout.isLineEllipsized(it) })
            assertEquals(label.length, layout.getLineEnd(lastLine, visibleEnd = true))
        }
    }

    private data class Clicked(val index: Int) : MenuEvent

    private companion object {
        val ENGLISH = listOf("Bookmarks", "History", "Downloads", "Passwords")
    }
}
