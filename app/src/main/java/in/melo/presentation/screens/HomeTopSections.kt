package `in`.melo.presentation.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import `in`.melo.data.JamUserResult
import `in`.melo.data.UsernameResult
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.melo.R
import `in`.melo.presentation.components.SmartImage

@Composable
internal fun HomeDailyMixCard(
    artworkUrl: String?,
    onCardClick: () -> Unit,
    onPlayClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(92.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .border(1.dp, Color.White.copy(alpha = 0.14f), shape)
            .clickable(onClick = onCardClick),
    ) {
        if (!artworkUrl.isNullOrBlank()) {
            SmartImage(
                model = artworkUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.72f),
                            Color.Black.copy(alpha = 0.48f),
                        )
                    )
                )
        )
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier.weight(1f).padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = stringResource(R.string.home_daily_mix),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(R.string.home_daily_mix_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .clickable(onClick = onPlayClick),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = stringResource(R.string.home_daily_mix),
                    tint = Color.Black,
                    modifier = Modifier.size(28.dp),
                )
            }
        }
    }
}

@Composable
internal fun HomeJamSection(
    isSignedIn: Boolean,
    meloUsername: String?,
    activeJamCode: String?,
    onStartOrOpenJam: () -> Unit,
    onInviteFriends: () -> Unit,
    onJoinJam: (String) -> Unit,
    onSignInClick: () -> Unit,
    onPickUsernameClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showJoinDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.home_jam_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 16.dp),
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "jam_start") {
                JamActionCard(
                    title = when {
                        !isSignedIn -> stringResource(R.string.home_jam_sign_in)
                        meloUsername == null -> stringResource(R.string.jam_pick_username_first)
                        else -> stringResource(R.string.home_jam_start)
                    },
                    subtitle = when {
                        activeJamCode != null -> "${stringResource(R.string.home_jam_code_label)}: $activeJamCode"
                        meloUsername != null -> "@$meloUsername"
                        else -> stringResource(R.string.home_jam_start_subtitle)
                    },
                    icon = if (isSignedIn) Icons.Rounded.Headphones else Icons.Rounded.Login,
                    accent = Color(0xFF4F46E5),
                    onClick = {
                        when {
                            !isSignedIn -> onSignInClick()
                            meloUsername == null -> onPickUsernameClick()
                            else -> onStartOrOpenJam()
                        }
                    },
                )
            }
            item(key = "jam_invite") {
                JamActionCard(
                    title = stringResource(R.string.home_jam_invite),
                    subtitle = stringResource(R.string.jam_search_username_hint),
                    icon = Icons.Rounded.Search,
                    accent = Color(0xFF0EA5E9),
                    onClick = {
                        when {
                            !isSignedIn -> onSignInClick()
                            meloUsername == null -> onPickUsernameClick()
                            else -> onInviteFriends()
                        }
                    },
                )
            }
            item(key = "jam_join") {
                JamActionCard(
                    title = stringResource(R.string.home_jam_join),
                    subtitle = stringResource(R.string.home_jam_join_subtitle),
                    icon = Icons.Rounded.GroupAdd,
                    accent = Color(0xFF10B981),
                    onClick = {
                        if (isSignedIn) showJoinDialog = true else onSignInClick()
                    },
                )
            }
        }
    }

    if (showJoinDialog) {
        var codeInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showJoinDialog = false },
            title = { Text(stringResource(R.string.home_jam_join)) },
            text = {
                OutlinedTextField(
                    value = codeInput,
                    onValueChange = { codeInput = it.uppercase().take(12) },
                    label = { Text(stringResource(R.string.home_jam_code_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val cleaned = codeInput.trim()
                        if (cleaned.isNotEmpty()) {
                            onJoinJam(cleaned)
                            showJoinDialog = false
                        }
                    },
                    enabled = codeInput.isNotBlank(),
                ) {
                    Text(stringResource(R.string.home_jam_join))
                }
            },
            dismissButton = {
                TextButton(onClick = { showJoinDialog = false }) {
                    Text(stringResource(android.R.string.cancel))
                }
            },
        )
    }
}

@Composable
internal fun UsernamePickerDialog(
    currentUsername: String?,
    onSave: suspend (String) -> UsernameResult,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var input by remember(currentUsername) { mutableStateOf(currentUsername.orEmpty()) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    val takenMsg = stringResource(R.string.username_taken)
    val invalidMsg = stringResource(R.string.username_invalid)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.username_label)) },
        text = {
            OutlinedTextField(
                value = input,
                onValueChange = {
                    input = it.lowercase().filter { ch -> ch in 'a'..'z' || ch in '0'..'9' || ch == '_' }.take(20)
                    errorText = null
                },
                placeholder = { Text(stringResource(R.string.username_hint)) },
                supportingText = { Text(errorText ?: stringResource(R.string.username_helper)) },
                isError = errorText != null,
                prefix = { Text("@") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    scope.launch {
                        saving = true
                        when (onSave(input)) {
                            is UsernameResult.Registered -> onDismiss()
                            UsernameResult.Taken -> errorText = takenMsg
                            UsernameResult.Invalid -> errorText = invalidMsg
                        }
                        saving = false
                    }
                },
                enabled = !saving && input.isNotBlank(),
            ) {
                Text(stringResource(R.string.username_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(android.R.string.cancel))
            }
        },
    )
}

@Composable
internal fun HomeJamHostDialog(
    jamCode: String,
    onSearchUsers: suspend (String) -> List<JamUserResult>,
    onInviteUser: suspend (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val shareBody = stringResource(R.string.home_jam_share_text, jamCode)
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<JamUserResult>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }

    LaunchedEffect(query) {
        val clean = query.trim().removePrefix("@")
        if (clean.isEmpty()) {
            results = emptyList()
            return@LaunchedEffect
        }
        searching = true
        delay(200L)
        results = onSearchUsers(clean)
        searching = false
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.home_jam_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = jamCode,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    IconButton(onClick = { clipboard.setText(AnnotatedString(jamCode)) }) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null)
                    }
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it.lowercase().filter { ch -> ch in 'a'..'z' || ch in '0'..'9' || ch == '_' || ch == '@' }.take(21) },
                    label = { Text(stringResource(R.string.jam_search_username_hint)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                val cleanQuery = query.trim().removePrefix("@")
                val displayUsers = if (cleanQuery.length >= 3 && results.none { it.username == cleanQuery }) {
                    results + JamUserResult(cleanQuery, online = false)
                } else results
                if (cleanQuery.isNotEmpty() && !searching && displayUsers.isEmpty()) {
                    Text(
                        text = stringResource(R.string.jam_search_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else if (displayUsers.isNotEmpty()) {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().height(150.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(displayUsers, key = { it.username }) { user ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "@${user.username}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                )
                                TextButton(onClick = {
                                    scope.launch { onInviteUser(user.username) }
                                }) {
                                    Text(stringResource(R.string.jam_invite_button))
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, shareBody)
                }
                context.startActivity(Intent.createChooser(intent, shareBody))
            }) {
                Text(stringResource(R.string.home_jam_invite))
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text(stringResource(android.R.string.ok))
            }
        },
    )
}

@Composable
private fun JamActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier = Modifier
            .width(210.dp)
            .height(86.dp)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(
                        accent.copy(alpha = 0.28f),
                        MaterialTheme.colorScheme.surfaceContainerHigh,
                    )
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.14f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.24f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = Color.White,
                modifier = Modifier.size(22.dp),
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
