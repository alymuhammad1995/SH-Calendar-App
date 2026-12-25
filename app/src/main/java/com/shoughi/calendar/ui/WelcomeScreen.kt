package com.shoughi.calendar.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shoughi.calendar.R

/**
 * The first open: three things the calendar can do, and a button.
 *
 * Three lines, each a few words, because a screen that explains everything is a screen nobody
 * reads. What it leaves out is in the app itself, where he will find it by using it.
 */
@Composable
internal fun WelcomeScreen(onStart: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(28.dp).testTag("welcome"),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = stringResource(R.string.welcome_title),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground
        )
        WelcomeStep(
            icon = Icons.Filled.Add,
            title = stringResource(R.string.welcome_add_title),
            hint = stringResource(R.string.welcome_add_hint),
            tag = "welcome-step-add"
        )
        WelcomeStep(
            icon = Icons.Filled.DateRange,
            title = stringResource(R.string.welcome_move_title),
            hint = stringResource(R.string.welcome_move_hint),
            tag = "welcome-step-move"
        )
        WelcomeStep(
            icon = Icons.Filled.Tune,
            title = stringResource(R.string.welcome_setup_title),
            hint = stringResource(R.string.welcome_setup_hint),
            tag = "welcome-step-setup"
        )
        Button(
            onClick = onStart,
            modifier = Modifier.fillMaxWidth().padding(top = 26.dp).testTag("welcome-start")
        ) {
            Text(stringResource(R.string.welcome_start), fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun WelcomeStep(icon: ImageVector, title: String, hint: String, tag: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 22.dp).testTag(tag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.primary
            )
        }
        Column(modifier = Modifier.padding(start = 14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = hint,
                modifier = Modifier.padding(top = 2.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
