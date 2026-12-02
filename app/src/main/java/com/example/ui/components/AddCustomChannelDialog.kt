package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddLink
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.StreamUrlParser
import com.example.data.StreamUrlValidationResult
import com.example.ui.theme.BroadcastCrimson
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.OledBlack
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.wear.WearLayoutPolicy
import com.example.wear.wearRotaryScroll

@Composable
fun AddCustomChannelDialog(
    isWatchScreen: Boolean = false,
    isRoundViewport: Boolean = false,
    viewportSize: Dp = 227.dp,
    onDismiss: () -> Unit,
    onAddChannel: (name: String, callSign: String, url: String, playImmediately: Boolean) -> Unit
) {
    var streamUrl by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var callSign by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val parsedPreview = remember(streamUrl) {
        StreamUrlParser.validateAndParse(streamUrl) as? StreamUrlValidationResult.Valid
    }

    val submit: (playImmediately: Boolean) -> Unit = { playImmediately ->
        when (val result = StreamUrlParser.validateAndParse(streamUrl)) {
            is StreamUrlValidationResult.Invalid -> {
                errorText = result.errorMessage
            }
            is StreamUrlValidationResult.Valid -> {
                val (finalName, finalCallSign) = StreamUrlParser.resolveNameAndCallSign(
                    rawName = name,
                    rawCallSign = callSign,
                    parsed = result
                )
                onAddChannel(finalName, finalCallSign, result.normalizedUrl, playImmediately)
            }
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = ElectricCyan,
        unfocusedBorderColor = HairlineBorder,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary,
        focusedLabelColor = ElectricCyan,
        unfocusedLabelColor = TextSecondary
    )

    val urlKeyboardOptions = KeyboardOptions(
        keyboardType = KeyboardType.Uri,
        imeAction = ImeAction.Done,
        autoCorrectEnabled = false
    )

    if (isWatchScreen) {
        BackHandler(onBack = onDismiss)
        val metrics = WearLayoutPolicy.computeMetrics(
            viewportMinDp = viewportSize.value,
            isRoundViewport = isRoundViewport
        )
        val scrollState = rememberScrollState()

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(OledBlack.copy(alpha = 0.97f))
                .testTag("add_channel_watch_dialog")
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .wearRotaryScroll(scrollState)
                    .padding(
                        start = metrics.dialogHorizontalPadDp.dp,
                        end = metrics.dialogHorizontalPadDp.dp,
                        top = metrics.safeVerticalPadDp.dp,
                        bottom = if (isRoundViewport) 28.dp else 14.dp
                    )
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddLink,
                        contentDescription = null,
                        tint = ElectricCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.label_add_stream_url),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedTextField(
                    value = streamUrl,
                    onValueChange = {
                        streamUrl = it
                        errorText = null
                    },
                    label = { Text("Stream URL") },
                    placeholder = { Text("https://...m3u8") },
                    singleLine = true,
                    keyboardOptions = urlKeyboardOptions,
                    keyboardActions = KeyboardActions(onDone = { submit(true) }),
                    trailingIcon = if (streamUrl.isNotEmpty()) {
                        {
                            IconButton(onClick = {
                                streamUrl = ""
                                errorText = null
                            }) {
                                Icon(
                                    imageVector = Icons.Rounded.Clear,
                                    contentDescription = "Clear URL",
                                    tint = TextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    } else null,
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_channel_url_input")
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name (optional)") },
                    placeholder = {
                        Text(parsedPreview?.suggestedName ?: "Auto from URL")
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next
                    ),
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_channel_name_input")
                )

                OutlinedTextField(
                    value = callSign,
                    onValueChange = { callSign = it.take(4) },
                    label = { Text("Tag (optional)") },
                    placeholder = {
                        Text(parsedPreview?.suggestedCallSign ?: "LIVE")
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        imeAction = ImeAction.Done
                    ),
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_channel_callsign_input")
                )

                errorText?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodyMedium,
                        color = BroadcastCrimson
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                Button(
                    onClick = { submit(true) },
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricCyan,
                        contentColor = OledBlack
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("confirm_add_channel_button")
                ) {
                    Text(
                        text = stringResource(R.string.label_save_and_watch),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = { submit(false) },
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("save_only_channel_button")
                    ) {
                        Text(
                            text = stringResource(R.string.label_save_only),
                            color = ElectricCyan,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                    }

                    OutlinedButton(
                        onClick = onDismiss,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("cancel_add_channel_button")
                    ) {
                        Text(
                            text = "Cancel",
                            color = TextSecondary,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                    }
                }
            }
        }
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        shape = RoundedCornerShape(22.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AddLink,
                    contentDescription = null,
                    tint = ElectricCyan,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(R.string.label_add_stream_url),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = streamUrl,
                    onValueChange = {
                        streamUrl = it
                        errorText = null
                    },
                    label = { Text("Stream URL (https://...m3u8)") },
                    placeholder = { Text("https://example.com/live.m3u8") },
                    singleLine = true,
                    keyboardOptions = urlKeyboardOptions,
                    keyboardActions = KeyboardActions(onDone = { submit(true) }),
                    trailingIcon = if (streamUrl.isNotEmpty()) {
                        {
                            IconButton(onClick = {
                                streamUrl = ""
                                errorText = null
                            }) {
                                Icon(
                                    imageVector = Icons.Rounded.Clear,
                                    contentDescription = "Clear URL",
                                    tint = TextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    } else null,
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_channel_url_input")
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Channel Name (optional)") },
                    placeholder = { Text(parsedPreview?.suggestedName ?: "Auto from URL") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next
                    ),
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_channel_name_input")
                )
                OutlinedTextField(
                    value = callSign,
                    onValueChange = { callSign = it.take(4) },
                    label = { Text("Call Sign (optional)") },
                    placeholder = { Text(parsedPreview?.suggestedCallSign ?: "LIVE") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        imeAction = ImeAction.Done
                    ),
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_channel_callsign_input")
                )
                errorText?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodyMedium,
                        color = BroadcastCrimson
                    )
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(
                    onClick = { submit(false) },
                    modifier = Modifier.testTag("save_only_channel_button")
                ) {
                    Text(stringResource(R.string.label_save_only), color = ElectricCyan)
                }
                Button(
                    onClick = { submit(true) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricCyan,
                        contentColor = OledBlack
                    ),
                    modifier = Modifier.testTag("confirm_add_channel_button")
                ) {
                    Text(
                        text = stringResource(R.string.label_save_and_watch),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cancel_add_channel_button")
            ) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}
