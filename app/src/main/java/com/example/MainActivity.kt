package com.example

import com.example.review.InAppReviewAndShareManager

import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import com.example.update.InAppUpdateController
import com.example.update.InAppUpdateHost

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.MainViewModel
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.OnboardingPreferences
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.SenseiSplashScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.util.configureAppCheck
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    private lateinit var inAppReviewAndShareManager: InAppReviewAndShareManager

    private lateinit var inAppUpdateController: InAppUpdateController

    private val inAppUpdateLauncher = registerForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        inAppUpdateController.handleActivityResult(result.resultCode)
    }

    private val pendingStartTabState = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        inAppReviewAndShareManager = InAppReviewAndShareManager(this).also {
            it.recordAppLaunch()
        }
        inAppUpdateController = InAppUpdateController(this).also {
            it.attach(inAppUpdateLauncher)
        }
        inAppUpdateController.checkForUpdates(manual = false, autoLaunchFlow = true)
        // MANDATORY: Configure App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)
        pendingStartTabState.value = intent?.getStringExtra(EXTRA_START_TAB)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        setContent {
            InAppUpdateHost(controller = inAppUpdateController) {

            MyApplicationTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val pendingStartTab by pendingStartTabState
                    PocketSenseiApp(
                        initialStartTabKey = pendingStartTab,
                        onStartTabHandled = { pendingStartTabState.value = null }
                    )
                }
            }
        
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.getStringExtra(EXTRA_START_TAB)?.let { tabKey ->
            pendingStartTabState.value = tabKey
        }
    }

    companion object {
        const val EXTRA_START_TAB = "extra_start_tab"
    }

    override fun onStart() {
        super.onStart()
        if (::inAppUpdateController.isInitialized) inAppUpdateController.onStart()
    }

    override fun onResume() {
        super.onResume()
        if (::inAppUpdateController.isInitialized) inAppUpdateController.resumeStalledUpdateIfNeeded()
    }

    override fun onStop() {
        if (::inAppUpdateController.isInitialized) inAppUpdateController.onStop()
        super.onStop()
    }

    override fun onDestroy() {
        if (::inAppUpdateController.isInitialized) inAppUpdateController.onDestroy()
        super.onDestroy()
    }
}

@Composable
fun PocketSenseiApp(
    initialStartTabKey: String? = null,
    onStartTabHandled: () -> Unit = {}
) {
    val appContext = LocalContext.current.applicationContext
    var showSplash by remember { mutableStateOf(true) }
    var showOnboarding by remember {
        mutableStateOf(!OnboardingPreferences.hasCompletedOnboarding(appContext))
    }
    var pendingOnboardingLanguage by remember {
        mutableStateOf(OnboardingPreferences.getPreferredLanguage(appContext) ?: "Japanese")
    }
    var onboardingJustCompleted by remember { mutableStateOf(false) }
    val isFirebaseInitialized = remember { FirebaseApp.getApps(appContext).isNotEmpty() }
    var currentUser by remember {
        mutableStateOf(if (isFirebaseInitialized) Firebase.auth.currentUser else null)
    }
    var isGuestMode by remember { mutableStateOf(false) }

    DisposableEffect(isFirebaseInitialized) {
        if (!isFirebaseInitialized) {
            onDispose {}
        } else {
            val listener = FirebaseAuth.AuthStateListener { auth ->
                currentUser = auth.currentUser
            }
            Firebase.auth.addAuthStateListener(listener)
            onDispose {
                Firebase.auth.removeAuthStateListener(listener)
            }
        }
    }

    if (showSplash) {
        SenseiSplashScreen(
            onSplashFinished = { showSplash = false }
        )
    } else if (showOnboarding) {
        OnboardingScreen(
            initialLanguage = pendingOnboardingLanguage,
            onComplete = { chosenLanguage ->
                pendingOnboardingLanguage = chosenLanguage
                OnboardingPreferences.setOnboardingCompleted(appContext, true, chosenLanguage)
                onboardingJustCompleted = true
                showOnboarding = false
            }
        )
    } else if (currentUser == null && !isGuestMode) {
        AuthScreen(
            onAuthSuccess = {
                currentUser = if (isFirebaseInitialized) Firebase.auth.currentUser else null
            },
            onContinueAsGuest = {
                isGuestMode = true
            }
        )
    } else {
        val uid = currentUser?.uid ?: "guest_local"
        key(uid) {
            val viewModel: MainViewModel = viewModel(
                key = uid,
                factory = remember(appContext, isFirebaseInitialized) {
                    MainViewModel.provideAppFactory(
                        appContext = appContext,
                        isFirebaseInitialized = isFirebaseInitialized
                    )
                }
            )
            val isActiveSupporter by viewModel.isActiveSupporter.collectAsState()
            LaunchedEffect(uid, currentUser, isActiveSupporter) {
                viewModel.updateAuthAndProStatus(
                    isSignedIn = currentUser != null,
                    isPro = isActiveSupporter
                )
            }
            LaunchedEffect(onboardingJustCompleted, pendingOnboardingLanguage) {
                if (onboardingJustCompleted) {
                    if (!viewModel.targetLanguage.value.equals(pendingOnboardingLanguage, ignoreCase = true)) {
                        viewModel.setTargetLanguage(pendingOnboardingLanguage)
                    }
                    onboardingJustCompleted = false
                }
            }
            HomeScreen(
                viewModel = viewModel,
                initialTabKey = initialStartTabKey,
                onInitialTabHandled = onStartTabHandled,
                onReplayOnboarding = {
                    pendingOnboardingLanguage = viewModel.targetLanguage.value
                    showOnboarding = true
                },
                onSignOutComplete = {
                    currentUser = null
                    isGuestMode = false
                }
            )
        }
    }
}
