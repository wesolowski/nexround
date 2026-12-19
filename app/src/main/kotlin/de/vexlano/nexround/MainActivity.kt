package de.vexlano.nexround

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import de.vexlano.nexround.ui.MainViewModel
import de.vexlano.nexround.ui.NexRoundApp
import de.vexlano.nexround.ui.editor.EditorViewModel
import de.vexlano.nexround.ui.quickstart.QuickStartViewModel
import de.vexlano.nexround.ui.settings.SettingsViewModel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private val viewModel: MainViewModel by viewModels { MainViewModel.Factory }
    private val editorViewModel: EditorViewModel by viewModels { EditorViewModel.Factory }
    private val settingsViewModel: SettingsViewModel by viewModels { SettingsViewModel.Factory }
    private val quickStartViewModel: QuickStartViewModel by viewModels { QuickStartViewModel.Factory }

    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        viewModel.start()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        viewModel.setLanguage(resources.configuration.locales.toLanguageTags())
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState
                    .map { it.timer?.isActive == true }
                    .distinctUntilChanged()
                    .collect(::keepScreenOn)
            }
        }
        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val editorState by editorViewModel.editor.state.collectAsStateWithLifecycle()
            val settings by settingsViewModel.state.collectAsStateWithLifecycle()
            val quickStart by quickStartViewModel.state.collectAsStateWithLifecycle()
            NexRoundApp(
                state = state,
                editorState = editorState,
                editor = editorViewModel.editor,
                settings = settings,
                quickStart = quickStart,
                onSelect = viewModel::select,
                onBack = viewModel::back,
                onStart = ::startTimer,
                onPause = viewModel::pause,
                onResume = viewModel::resume,
                onStop = viewModel::stop,
                onNew = editorViewModel.editor::newWorkout,
                onEdit = editorViewModel.editor::edit,
                onCopy = editorViewModel::copy,
                onDelete = viewModel::delete,
                onOpenSettings = settingsViewModel::open,
                onCountdown = settingsViewModel::setCountdownSeconds,
                onShowRounds = settingsViewModel::setShowRounds,
                onCountdownBeforeEachPhase = settingsViewModel::setCountdownBeforeEachPhase,
                onTimerTextSize = settingsViewModel::setTimerTextSize,
                onCountdownCueVolume = settingsViewModel::setCountdownCueVolumePercent,
                onLanguage = settingsViewModel::setLanguage,
                onCloseSettings = settingsViewModel::close,
                onStepPhase = quickStartViewModel::stepPhase,
                onAddPhase = quickStartViewModel::addPhase,
                onRemovePhase = quickStartViewModel::removePhase,
                onQuickStartCountdown = quickStartViewModel::setCountdown,
                onQuickStart = ::startQuickStart,
                onSaveQuickStartAsTemplate = ::saveQuickStartAsTemplate,
                onOpenTemplates = viewModel::openTemplates,
                onCloseTemplates = viewModel::closeTemplates,
            )
        }
    }

    /** Shows the timer for the quick start workout and starts it right away. */
    private fun startQuickStart() {
        val workout = quickStartViewModel.workout() ?: return
        viewModel.select(workout)
        startTimer()
    }

    /** Opens the editor with an unnamed copy of the quick start workout. */
    private fun saveQuickStartAsTemplate() {
        val workout = quickStartViewModel.workout() ?: return
        editorViewModel.editor.copy(workout, "")
    }

    /** Asks for the notification permission first on API 33+; the timer starts either way. */
    private fun startTimer() {
        val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        if (needsPermission) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.start()
        }
    }

    private fun keepScreenOn(enabled: Boolean) {
        if (enabled) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }
}
