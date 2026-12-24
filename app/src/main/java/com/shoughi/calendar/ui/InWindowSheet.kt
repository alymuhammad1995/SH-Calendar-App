package com.shoughi.calendar.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

/**
 * A bottom sheet drawn inside the app's own window, in the same shape Material's dialog-hosted one
 * draws: the same scrim, the same rounded top and the same drag handle.
 *
 * Material's ModalBottomSheet lives in a window of its own. On an emulator whose keyboard service
 * dies at boot, the settings sheet's window was added and its content began composing, and then it
 * was never laid out at all: the sheet stayed invisible for the whole thirty-second wait while the
 * app sat idle and the system logged no stall of its own, and one capture found two windows on
 * screen at once. A window the app does not need is a window that cannot do that. This draws the
 * sheet in the window the calendar is already using, so the sheet lays out whenever the app does,
 * whether or not a keyboard request ever came back.
 *
 * The look is unchanged on purpose: BottomSheetDefaults supplies the scrim colour, the expanded
 * shape, the drag handle and the window insets, which are the same pieces Material's own sheet uses.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InWindowSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        // The scrim closes the sheet on a tap outside it, which is what the dialog's scrim did.
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(BottomSheetDefaults.ScrimColor)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismissRequest
                )
                .testTag("sheet-scrim")
        )
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(),
            shape = BottomSheetDefaults.ExpandedShape,
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(BottomSheetDefaults.windowInsets)
            ) {
                // The handle is drawn here rather than taken from BottomSheetDefaults: the same
                // width, height, colour and top padding, but centred on the sheet by this Box, which
                // is what the dialog's handle did. Handing the job to the library put it against the
                // right edge in Arabic.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 22.dp, bottom = 22.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 32.dp, height = 4.dp)
                            .background(
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                shape = RoundedCornerShape(50)
                            )
                    )
                }
                content()
            }
        }
    }
}

