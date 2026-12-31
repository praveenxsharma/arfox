/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.home.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import org.mozilla.fenix.R
import org.mozilla.fenix.home.ui.HomepageTestTag.HOMEPAGE_WORDMARK_LOGO
import org.mozilla.fenix.home.ui.HomepageTestTag.HOMEPAGE_WORDMARK_TEXT

/** Semantic property for accessing a Composable item's current resource property. */
internal val ResourceId = SemanticsPropertyKey<Int>("ResourceId")
internal var SemanticsPropertyReceiver.resourceId by ResourceId

private val WORDMARK_HEIGHT = 40.dp

/**
 * The original ARFOX Mystical Western wordmark lockup (sheriff-star mark + outlined Rye lettering).
 *
 * @param wordmarkTextColor Optional ink color over wallpaper; luminance picks dark vs light artwork.
 * @param modifier [Modifier] to be applied to the layout.
 */
@Composable
internal fun WordmarkAndLogo(
    wordmarkTextColor: Color?,
    modifier: Modifier = Modifier,
) {
    val useDarkBackgroundArt = (wordmarkTextColor ?: MaterialTheme.colorScheme.onSurface).luminance() >= 0.5f
    Row(
        modifier = modifier.semantics {
            testTagsAsResourceId = true
            testTag = HOMEPAGE_WORDMARK_TEXT
        },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            painter = painterResource(
                if (useDarkBackgroundArt) R.drawable.ic_arfox_wordmark_dark else R.drawable.ic_arfox_wordmark_light,
            ),
            contentDescription = stringResource(R.string.app_name),
            contentScale = ContentScale.FillHeight,
            modifier = Modifier
                .height(WORDMARK_HEIGHT)
                .semantics {
                    testTagsAsResourceId = true
                    testTag = HOMEPAGE_WORDMARK_LOGO
                    resourceId = R.attr.fenixWordmarkLogo
                },
        )
    }
}

@Composable
internal fun Logo() {
    Image(
        painter = painterResource(R.drawable.ic_arfox_mark_48),
        contentDescription = null,
        modifier = Modifier
            .size(36.dp)
            .semantics {
                testTagsAsResourceId = true
                testTag = HOMEPAGE_WORDMARK_LOGO
                resourceId = R.attr.fenixWordmarkLogo
            },
    )
}
