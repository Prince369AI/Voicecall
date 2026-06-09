package com.example.ui.screens

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backspace
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Person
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
import com.example.utils.SoundManager
import com.example.viewmodel.DialerViewModel
import com.example.ui.theme.*

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DialerScreen(
    viewModel: DialerViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val soundManager = remember { SoundManager(context) }
    
    val dialedNumber by viewModel.dialedNumber.collectAsState()
    val matchedContact by viewModel.matchedContact.collectAsState()
    
    val showSimPicker by viewModel.showSimPicker.collectAsState()
    val availableSims by viewModel.simsAvailable.collectAsState()

    if (showSimPicker && availableSims.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissSimPicker() },
            title = { Text("Select SIM", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    availableSims.forEach { sim ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(DeepPurpleLight.copy(alpha = 0.2f))
                                .clickable { viewModel.continueCallWithAccount(sim.handle) }
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Call, contentDescription = null, tint = AccentTeal)
                            Spacer(Modifier.width(16.dp))
                            Text(sim.label, color = TextPrimary, fontSize = 16.sp)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.dismissSimPicker() }) {
                    Text("Cancel", color = TextSecondary)
                }
            },
            containerColor = CosmicSurface,
            titleContentColor = TextPrimary
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CosmicBackground)
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // 1. Matched contact display panel
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(70.dp),
            contentAlignment = Alignment.Center
        ) {
            matchedContact?.let { contact ->
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(CosmicSurface)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = DeepPurpleLight
                    )
                    Column {
                        Text(
                            text = contact.name,
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = "Standard Carrier Call",
                            color = TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        // 2. Dialed numbers viewscreen
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = dialedNumber.ifEmpty { "Enter Number" },
                fontSize = if (dialedNumber.length > 10) 28.sp else 38.sp,
                fontWeight = FontWeight.Bold,
                color = if (dialedNumber.isEmpty()) TextSecondary else TextPrimary,
                modifier = Modifier
                    .padding(bottom = 16.dp)
                    .testTag("dialed_number_view")
            )
        }

        // 3. Dialpad Grid
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val keys = listOf(
                listOf("1" to "", "2" to "A B C", "3" to "D E F"),
                listOf("4" to "G H I", "5" to "J K L", "6" to "M N O"),
                listOf("7" to "P R S", "8" to "T U V", "9" to "W X Y"),
                listOf("*" to "", "0" to "+", "#" to "")
            )

            keys.forEach { row ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.wrapContentSize()
                ) {
                    row.forEach { (digit, subText) ->
                        DialpadKey(
                            digit = digit,
                            subText = subText,
                            onClick = {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                soundManager.playDialTone(digit.first())
                                viewModel.appendDigit(digit.first())
                            }
                        )
                    }
                }
            }
        }

        // 4. Dial trigger operations panel
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Spacer to balance
            Spacer(modifier = Modifier.size(56.dp))

            // Large Circular Green Call Button
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .clip(CircleShape)
                    .background(AccentTeal)
                    .clickable {
                        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        viewModel.initiateCall()
                    }
                    .testTag("call_action_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Call,
                    contentDescription = "Place Call",
                    tint = CosmicBackground,
                    modifier = Modifier.size(36.dp)
                )
            }

            // Backspace icon (only shows if dialedNumber is populated)
            Box(modifier = Modifier.size(56.dp)) {
                if (dialedNumber.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            viewModel.removeLastDigit()
                        },
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Backspace,
                            contentDescription = "Backspace",
                            tint = TextSecondary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DialpadKey(
    digit: String,
    subText: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(76.dp)
            .clip(CircleShape)
            .background(CosmicSurface)
            .clickable(onClick = onClick)
            .testTag("keypad_key_$digit"),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = digit,
                fontSize = 28.sp,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
            if (subText.isNotEmpty()) {
                Text(
                    text = subText,
                    fontSize = 10.sp,
                    color = TextSecondary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
