/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.compose

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import mozilla.components.compose.base.button.TextButton
import mozilla.components.compose.base.theme.ArdiaTokens
import mozilla.components.compose.base.theme.ardiaPanelBorderColor
import mozilla.components.compose.base.theme.ardiaPanelColor
import org.mozilla.fenix.theme.FirefoxTheme

/**
 * Default layout for a Banner messaging surface with two text buttons.
 *
 * @param message The primary text displayed to the user.
 * @param button1Text The text of the first button.
 * @param button2Text The text of the second button.
 * @param onButton1Click Invoked when the first button is clicked.
 * @param onButton2Click Invoked when the second button is clicked.
 */
@Composable
fun Banner(
    message: String,
    button1Text: String,
    button2Text: String,
    onButton1Click: () -> Unit,
    onButton2Click: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
        shape = RoundedCornerShape(ArdiaTokens.Corners.card),
        color = ardiaPanelColor(),
        border = BorderStroke(1.dp, ardiaPanelBorderColor()),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
            Text(
                text = message,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = FirefoxTheme.typography.body2,
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(modifier = Modifier.align(Alignment.End)) {
                TextButton(
                    text = button1Text,
                    onClick = onButton1Click,
                )

                Spacer(modifier = Modifier.width(8.dp))

                TextButton(
                    text = button2Text,
                    onClick = onButton2Click,
                )
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun BannerPreview() {
    FirefoxTheme {
        Banner(
            message = "Lorem ipsum dolor sit amet, consectetur adipiscing elit. Integer sodales laoreet commodo.",
            button1Text = "Button 1",
            button2Text = "Button 2",
            onButton1Click = {},
            onButton2Click = {},
        )
    }
}
