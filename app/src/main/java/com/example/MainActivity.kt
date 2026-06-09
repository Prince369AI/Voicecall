package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.Keep
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.Call
import com.example.ui.screens.*
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.CosmicBackground
import com.example.ui.theme.DeepPurple
import com.example.ui.theme.TextSecondary
import com.example.utils.PhoneAccountHelper
import com.example.viewmodel.ContactsViewModel
import com.example.viewmodel.DialerViewModel
import com.example.viewmodel.InCallViewModel
import com.example.viewmodel.RecentsViewModel

@Keep
class MainActivity : ComponentActivity() {

    private val requiredPermissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        arrayOf(
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.READ_CONTACTS,
            Manifest.permission.CALL_PHONE,
            Manifest.permission.READ_PHONE_STATE,
            Manifest.permission.READ_CALL_LOG,
            Manifest.permission.READ_PHONE_NUMBERS,
            Manifest.permission.POST_NOTIFICATIONS
        )
    } else {
        arrayOf(
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.READ_CONTACTS,
            Manifest.permission.CALL_PHONE,
            Manifest.permission.READ_PHONE_STATE,
            Manifest.permission.READ_CALL_LOG,
            Manifest.permission.READ_PHONE_NUMBERS
        )
    }

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val micGranted = results[Manifest.permission.RECORD_AUDIO] ?: false
        val contactGranted = results[Manifest.permission.READ_CONTACTS] ?: false
        if (!micGranted) {
            Toast.makeText(this, "Microphone permission is required for voice modulations!", Toast.LENGTH_LONG).show()
        }
        if (contactGranted) {
            // Trigger contact sync if user granted contact permission mid-run
            VoiceCallApp.instance.contactRepository
        }
        requestDialerRole()
    }

    private val roleLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            Log.i("MainActivity", "Default Dialer role granted")
        } else {
            Log.w("MainActivity", "Default Dialer role declined")
        }
    }

    private fun checkAndRequestPermissions() {
        val missing = requiredPermissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) {
            permissionLauncher.launch(missing.toTypedArray())
        } else {
            requestDialerRole()
        }
    }

    private fun requestDialerRole() {
        val helper = PhoneAccountHelper(this)
        if (!helper.isDefaultDialer()) {
            val intent = helper.promptToSetDefaultDialerIntent()
            if (intent != null) {
                roleLauncher.launch(intent)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            (getSystemService(android.content.Context.KEYGUARD_SERVICE) as android.app.KeyguardManager).requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                android.view.WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                android.view.WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }
        enableEdgeToEdge()

        // Check and prompt permissions
        checkAndRequestPermissions()

        setContent {
            val dialerVm: DialerViewModel = viewModel()
            val permissionRequired by dialerVm.permissionRequired.collectAsState()

            LaunchedEffect(permissionRequired) {
                if (permissionRequired) {
                    checkAndRequestPermissions()
                    dialerVm.resetPermissionRequired()
                }
            }

            MyApplicationTheme {
                MainAppContainer(dialerVm)
            }
        }
    }
}

enum class NavigationTab(val label: String, val icon: ImageVector) {
    DIALER("Dialer", Icons.Default.Dialpad),
    RECENTS("Recents", Icons.Default.History),
    CONTACTS("Contacts", Icons.Default.Contacts),
    EFFECTS("Effects", Icons.Default.Hearing),
    SETTINGS("Settings", Icons.Default.Settings)
}

@Composable
fun MainAppContainer(dialerVm: DialerViewModel) {
    var activeTab by remember { mutableStateOf(NavigationTab.DIALER) }
    
    // Instantiate lazy ViewModels tied to LocalContext/Application scope
    val recentsVm: RecentsViewModel = viewModel()
    val contactsVm: ContactsViewModel = viewModel()
    val inCallVm: InCallViewModel = viewModel()

    // Read active unified call flows
    val activeCall by inCallVm.activeCall.collectAsState()

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(CosmicBackground),
        bottomBar = {
            if (activeCall == null) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.testTag("main_navigation_bar")
                ) {
                    NavigationTab.values().forEach { tab ->
                        val selected = activeTab == tab
                        NavigationBarItem(
                            selected = selected,
                            onClick = { activeTab = tab },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label, fontSize = 11.sp) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.secondary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = DeepPurple.copy(alpha = 0.2f),
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary
                            )
                        )
                    }
                }
            }
        },
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Main views rendering based on selected bottom tab state
            when (activeTab) {
                NavigationTab.DIALER -> DialerScreen(viewModel = dialerVm)
                NavigationTab.RECENTS -> RecentsScreen(viewModel = recentsVm)
                NavigationTab.CONTACTS -> ContactsScreen(viewModel = contactsVm)
                NavigationTab.EFFECTS -> EffectsScreen()
                NavigationTab.SETTINGS -> SettingsScreen()
            }

            // High Priority Calling Overlays
            activeCall?.let { call ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(CosmicBackground)
                ) {
                    if (call.status == "RINGING" && call.direction == "INCOMING") {
                        IncomingCallOverlay(viewModel = inCallVm, call = call)
                    } else {
                        InCallOverlay(viewModel = inCallVm, call = call)
                    }
                }
            }
        }
    }
}
