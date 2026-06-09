package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.text.format.DateUtils
import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.Call
import com.example.viewmodel.RecentsFilter
import com.example.viewmodel.RecentsViewModel
import com.example.ui.theme.*

@Composable
fun RecentsScreen(
    viewModel: RecentsViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val listLogs by viewModel.logList.collectAsState()
    val activeFilter by viewModel.currentFilter.collectAsState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CosmicBackground)
            .padding(14.dp)
    ) {
        // 1. Header with clear all option
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Call History",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            if (listLogs.isNotEmpty()) {
                IconButton(onClick = { viewModel.clearLog() }) {
                    Icon(
                        imageVector = Icons.Default.DeleteSweep,
                        contentDescription = "Clear History",
                        tint = AccentRed
                    )
                }
            }
        }

        // 2. Filter Chips row
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 14.dp)
        ) {
            RecentsFilter.values().forEach { filter ->
                val selected = activeFilter == filter
                ElevatedFilterChip(
                    selected = selected,
                    onClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        viewModel.changeFilter(filter)
                    },
                    label = { 
                        Text(
                            text = filter.name,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        ) 
                    },
                    colors = FilterChipDefaults.elevatedFilterChipColors(
                        selectedContainerColor = DeepPurple,
                        selectedLabelColor = TextPrimary,
                        containerColor = CosmicSurface,
                        labelColor = TextSecondary
                    )
                )
            }
        }

        // 3. Call log listing
        if (listLogs.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.CallEnd,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "History is empty",
                        color = TextSecondary,
                        fontSize = 15.sp
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(listLogs, key = { it.id }) { call ->
                    CallLogItem(
                        call = call,
                        onItemClick = { viewModel.makeCallFromLog(call) },
                        onDeleteClick = { viewModel.deleteCallLogEntry(call) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CallLogItem(
    call: Call,
    onItemClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    var showMenu by remember { mutableStateOf(false) }

    val formattedTime = remember(call.startTime) {
        DateUtils.getRelativeTimeSpanString(
            call.startTime,
            System.currentTimeMillis(),
            DateUtils.MINUTE_IN_MILLIS
        ).toString()
    }

    val callDurationStr = remember(call.endTime) {
        if (call.endTime > call.startTime) {
            val seconds = (call.endTime - call.startTime) / 1000
            val mins = seconds / 60
            val secs = seconds % 60
            String.format("%02d:%02d", mins, secs)
        } else ""
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .combinedClickable(
                onClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    onItemClick()
                },
                onLongClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    showMenu = true
                }
            )
            .testTag("log_item_${call.id}"),
        colors = CardDefaults.cardColors(containerColor = CosmicSurface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Direction icon with color
                val pair = when (call.direction) {
                    "OUTGOING" -> Pair(Icons.AutoMirrored.Default.ArrowForward, AccentTeal)
                    "INCOMING" -> Pair(Icons.AutoMirrored.Default.ArrowBack, Color(0xFF29B6F6))
                    "MISSED" -> Pair(Icons.Default.CallMissed, AccentRed)
                    else -> Pair(Icons.Default.CallReceived, TextSecondary)
                }
                val dirIcon = pair.first
                val dirColor = pair.second
                
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(dirColor.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = dirIcon,
                        contentDescription = "Direction",
                        tint = dirColor,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Name Details
                Column {
                    val displayName = if (call.callerId == "You") call.calleeId else call.callerId
                    Text(
                        text = displayName,
                        color = if (call.direction == "MISSED") AccentRed else TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        if (call.effectUsed != "Normal") {
                            Text(
                                text = "FX: ${call.effectUsed}",
                                fontSize = 11.sp,
                                color = DeepPurpleLight,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        if (callDurationStr.isNotEmpty()) {
                            Text(
                                text = "• $callDurationStr",
                                fontSize = 11.sp,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }

            // Timestamp Indicator
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formattedTime,
                    fontSize = 11.sp,
                    color = TextSecondary,
                    fontWeight = FontWeight.Medium
                )
                if (call.recordingPath != null) {
                    var isPlaying by remember { mutableStateOf(false) }
                    var player by remember { mutableStateOf<android.media.MediaPlayer?>(null) }
                    
                    DisposableEffect(Unit) {
                        onDispose {
                            player?.release()
                        }
                    }

                    IconButton(
                        onClick = {
                            if (isPlaying) {
                                player?.stop()
                                player?.release()
                                player = null
                                isPlaying = false
                            } else {
                                try {
                                    val newPlayer = android.media.MediaPlayer().apply {
                                        setDataSource(call.recordingPath)
                                        prepare()
                                        setOnCompletionListener { 
                                            isPlaying = false 
                                            it.release()
                                            player = null
                                        }
                                        start()
                                    }
                                    player = newPlayer
                                    isPlaying = true
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Could not play recording", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                            contentDescription = "Play Recording",
                            tint = AccentTeal
                        )
                    }
                }
            }
        }

        // Popup Actions Context Menu
        DropdownMenu(
            expanded = showMenu,
            onDismissRequest = { showMenu = false },
            modifier = Modifier.background(CosmicSurface)
        ) {
            DropdownMenuItem(
                text = { Text("Call Back", color = AccentTeal) },
                leadingIcon = { Icon(Icons.Default.Call, null, tint = AccentTeal) },
                onClick = {
                    showMenu = false
                    onItemClick()
                }
            )
            DropdownMenuItem(
                text = { Text("Copy Number", color = TextPrimary) },
                leadingIcon = { Icon(Icons.Default.ContentCopy, null, tint = TextSecondary) },
                onClick = {
                    showMenu = false
                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    val textBody = if (call.callerId == "You") call.calleeId else call.callerId
                    cb.setPrimaryClip(ClipData.newPlainText("Phone Number", textBody))
                    Toast.makeText(context, "Copied number to clipboard!", Toast.LENGTH_SHORT).show()
                }
            )
            DropdownMenuItem(
                text = { Text("Delete Entry", color = AccentRed) },
                leadingIcon = { Icon(Icons.Default.Delete, null, tint = AccentRed) },
                onClick = {
                    showMenu = false
                    onDeleteClick()
                }
            )
        }
    }
}
