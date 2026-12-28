package com.northfield.coatcrew

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.northfield.coatcrew.domain.model.SurfaceMode
import com.northfield.coatcrew.service.JobTimerCoordinator
import com.northfield.coatcrew.ui.CoatCrewApp
import com.northfield.coatcrew.ui.theme.CoatCrewTheme
import com.northfield.coatcrew.ui.viewmodel.ActiveSheet
import com.northfield.coatcrew.ui.viewmodel.CoatCrewViewModel
import java.io.File
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: CoatCrewViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) {
            handleShortcutIntent(intent)
        }

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val scope = rememberCoroutineScope()

            val photoPicker = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.PickVisualMedia(),
            ) { uri ->
                if (uri != null) {
                    viewModel.analyzePhoto(uri)
                }
            }

            CoatCrewTheme(dynamicColor = uiState.userSettings.dynamicColorEnabled) {
                CoatCrewApp(
                    uiState = uiState,
                    viewModel = viewModel,
                    onSelectPlan = { plan -> viewModel.launchPurchase(this, plan) },
                    onSignInGoogle = { viewModel.signInWithGoogle(this) },
                    onPickAiPhoto = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                    },
                    onExportCsv = {
                        scope.launch {
                            val csvFile = viewModel.createCsvExportFile()
                            shareExportFile(csvFile, "text/csv", getString(R.string.msg_csv_ready))
                        }
                    },
                    onShareQuote = {
                        val text = viewModel.buildPlainTextQuote()
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, text)
                        }
                        runCatching {
                            startActivity(Intent.createChooser(sendIntent, getString(R.string.action_share_quote)))
                        }
                    },
                    onExportPdf = {
                        scope.launch {
                            val pdfFile = viewModel.createPdfProposalFile() ?: return@launch
                            shareExportFile(pdfFile, "application/pdf", getString(R.string.msg_pdf_ready))
                        }
                    },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onAppResume()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleShortcutIntent(intent)
    }

    private fun handleShortcutIntent(intent: Intent?) {
        when (intent?.action) {
            "com.northfield.coatcrew.SHORTCUT_NEW_INTERIOR" -> viewModel.addSurface(SurfaceMode.INTERIOR)
            "com.northfield.coatcrew.SHORTCUT_NEW_EXTERIOR" -> viewModel.addSurface(SurfaceMode.EXTERIOR)
            JobTimerCoordinator.ACTION_OPEN_TIMER -> viewModel.openSheet(ActiveSheet.CrewTimer)
        }
    }

    private fun shareExportFile(file: File, mimeType: String, toastMessage: String) {
        Toast.makeText(this, toastMessage, Toast.LENGTH_SHORT).show()
        runCatching {
            val uri = FileProvider.getUriForFile(this, "${packageName}.fileprovider", file)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(shareIntent, toastMessage))
        }
    }
}
