package com.northfield.coatcrew.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.northfield.coatcrew.R
import com.northfield.coatcrew.data.billing.ProPlanType
import com.northfield.coatcrew.domain.model.SurfaceMode
import com.northfield.coatcrew.ui.components.AiPrepAssessorSheet
import com.northfield.coatcrew.ui.components.BidDockBar
import com.northfield.coatcrew.ui.components.BidSheetModal
import com.northfield.coatcrew.ui.components.ConfirmDeleteBidDialog
import com.northfield.coatcrew.ui.components.CrewTimerSheet
import com.northfield.coatcrew.ui.components.ProPaywallSheet
import com.northfield.coatcrew.ui.components.SavedBidsSheet
import com.northfield.coatcrew.ui.components.SettingsSyncSheet
import com.northfield.coatcrew.ui.components.SurfaceDeckCard
import com.northfield.coatcrew.ui.theme.CoatCrewMonoMetricStyle
import com.northfield.coatcrew.ui.theme.CoatGoldAccent
import com.northfield.coatcrew.ui.viewmodel.ActiveSheet
import com.northfield.coatcrew.ui.viewmodel.CoatCrewUiState
import com.northfield.coatcrew.ui.viewmodel.CoatCrewViewModel
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun CoatCrewApp(
    uiState: CoatCrewUiState,
    viewModel: CoatCrewViewModel,
    onSelectPlan: (ProPlanType) -> Unit,
    onSignInGoogle: () -> Unit,
    onPickAiPhoto: () -> Unit,
    onExportCsv: () -> Unit,
    onShareQuote: () -> Unit,
    onExportPdf: () -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val surfaces = uiState.activeBid.surfaces
    val pagerState = rememberPagerState(
        initialPage = uiState.selectedSurfaceIndex.coerceIn(0, (surfaces.size - 1).coerceAtLeast(0)),
        pageCount = { surfaces.size.coerceAtLeast(1) },
    )

    PagerAndSnackbarEffects(uiState, pagerState, snackbarHostState, viewModel)

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .semantics { testTagsAsResourceId = true },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            StudioTopBarContainer(
                uiState = uiState,
                viewModel = viewModel,
                onSelectSurface = { idx ->
                    viewModel.selectSurface(idx)
                    scope.launch { pagerState.animateScrollToPage(idx) }
                },
            )
        },
        bottomBar = {
            BidDockBar(
                calculation = uiState.calculation,
                onOpenBidSheet = { viewModel.openSheet(ActiveSheet.BidSheet) },
                onQuickSave = { viewModel.saveActiveBid() },
            )
        },
    ) { innerPadding ->
        RoomDeckPager(
            uiState = uiState,
            pagerState = pagerState,
            viewModel = viewModel,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        )
    }

    CoatCrewSheetsHost(
        uiState = uiState,
        viewModel = viewModel,
        onSelectPlan = onSelectPlan,
        onSignInGoogle = onSignInGoogle,
        onPickAiPhoto = onPickAiPhoto,
        onExportCsv = onExportCsv,
        onShareQuote = onShareQuote,
        onExportPdf = onExportPdf,
    )
}

@Composable
private fun PagerAndSnackbarEffects(
    uiState: CoatCrewUiState,
    pagerState: PagerState,
    snackbarHostState: SnackbarHostState,
    viewModel: CoatCrewViewModel,
) {
    val surfaceCount = uiState.activeBid.surfaces.size
    LaunchedEffect(uiState.selectedSurfaceIndex, surfaceCount) {
        val target = uiState.selectedSurfaceIndex.coerceIn(0, (surfaceCount - 1).coerceAtLeast(0))
        if (pagerState.currentPage != target) {
            pagerState.animateScrollToPage(target)
        }
    }
    LaunchedEffect(pagerState.currentPage) {
        if (pagerState.currentPage != uiState.selectedSurfaceIndex) {
            viewModel.selectSurface(pagerState.currentPage)
        }
    }
    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }
}

@Composable
private fun StudioTopBarContainer(
    uiState: CoatCrewUiState,
    viewModel: CoatCrewViewModel,
    onSelectSurface: (Int) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .statusBarsPadding(),
    ) {
        StudioTopHeader(
            uiState = uiState,
            onOpenTimer = { viewModel.openSheet(ActiveSheet.CrewTimer) },
            onOpenSaved = { viewModel.openSheet(ActiveSheet.SavedBids) },
            onOpenAi = { viewModel.openSheet(ActiveSheet.AiAssessor) },
            onOpenSettings = { viewModel.openSheet(ActiveSheet.Settings) },
            onOpenPaywall = { viewModel.openSheet(ActiveSheet.Paywall) },
        )
        SurfaceDeckPillStrip(
            uiState = uiState,
            onSelectSurface = onSelectSurface,
            onAddInterior = { viewModel.addSurface(SurfaceMode.INTERIOR) },
            onAddExterior = { viewModel.addSurface(SurfaceMode.EXTERIOR) },
        )
    }
}

@Composable
private fun RoomDeckPager(
    uiState: CoatCrewUiState,
    pagerState: PagerState,
    viewModel: CoatCrewViewModel,
    modifier: Modifier = Modifier,
) {
    val surfaces = uiState.activeBid.surfaces
    HorizontalPager(
        state = pagerState,
        modifier = modifier.testTag("room_deck_pager"),
    ) { page ->
        val surface = surfaces.getOrNull(page)
        val breakdown = uiState.calculation.surfaceBreakdowns.getOrNull(page)
        if (surface != null && breakdown != null) {
            SurfaceDeckCard(
                surface = surface,
                breakdown = breakdown,
                allPresets = uiState.allPresets,
                isProActive = uiState.isProActive,
                canRemove = surfaces.size > 1,
                onUpdateSurface = viewModel::updateCurrentSurface,
                onToggleMode = viewModel::toggleSurfaceMode,
                onCycleZone = viewModel::cycleCanvasZone,
                onRemoveSurface = viewModel::removeCurrentSurface,
                onRequirePro = { viewModel.openSheet(ActiveSheet.Paywall) },
            )
        }
    }
}

@Composable
private fun StudioTopHeader(
    uiState: CoatCrewUiState,
    onOpenTimer: () -> Unit,
    onOpenSaved: () -> Unit,
    onOpenAi: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPaywall: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = uiState.activeBid.projectName,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("txt_project_title"),
            )
            Text(
                text = stringResource(R.string.app_tagline),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        TimerMiniPill(uiState = uiState, onOpenTimer = onOpenTimer)
        HeaderActionIcons(
            isProActive = uiState.isProActive,
            onOpenSaved = onOpenSaved,
            onOpenAi = onOpenAi,
            onOpenSettings = onOpenSettings,
            onOpenPaywall = onOpenPaywall,
        )
    }
}

@Composable
private fun TimerMiniPill(
    uiState: CoatCrewUiState,
    onOpenTimer: () -> Unit,
) {
    val elapsed = uiState.timerState.totalElapsedSeconds
    val timerLabel = String.format(Locale.US, "%02d:%02d", elapsed / 60, elapsed % 60)
    val running = uiState.timerState.isRunning
    val pillBg = if (running) CoatGoldAccent else MaterialTheme.colorScheme.surfaceVariant
    val pillContent = if (running) Color(0xFF1A1400) else MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onOpenTimer)
            .testTag("btn_open_timer"),
        color = pillBg,
        contentColor = pillContent,
        shape = RoundedCornerShape(12.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Outlined.Timer,
                contentDescription = stringResource(R.string.shortcut_crew_timer_short),
                tint = pillContent,
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = timerLabel,
                style = CoatCrewMonoMetricStyle.copy(fontWeight = FontWeight.Bold),
                color = pillContent,
            )
        }
    }
}

@Composable
private fun HeaderActionIcons(
    isProActive: Boolean,
    onOpenSaved: () -> Unit,
    onOpenAi: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPaywall: () -> Unit,
) {
    IconButton(
        onClick = onOpenSaved,
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("btn_open_saved_bids"),
    ) {
        Icon(Icons.Outlined.FolderOpen, contentDescription = stringResource(R.string.action_saved_bids))
    }
    IconButton(
        onClick = onOpenAi,
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("btn_open_ai"),
    ) {
        Icon(Icons.Outlined.AutoAwesome, contentDescription = stringResource(R.string.action_ai_assess))
    }
    IconButton(
        onClick = onOpenSettings,
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("btn_open_settings"),
    ) {
        Icon(Icons.Outlined.Settings, contentDescription = stringResource(R.string.action_settings))
    }
    IconButton(
        onClick = onOpenPaywall,
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("btn_open_paywall"),
    ) {
        Icon(
            imageVector = Icons.Outlined.WorkspacePremium,
            contentDescription = stringResource(R.string.action_upgrade_pro),
            tint = if (isProActive) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun SurfaceDeckPillStrip(
    uiState: CoatCrewUiState,
    onSelectSurface: (Int) -> Unit,
    onAddInterior: () -> Unit,
    onAddExterior: () -> Unit,
) {
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        contentPadding = PaddingValues(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        itemsIndexed(uiState.activeBid.surfaces) { index, surface ->
            val breakdown = uiState.calculation.surfaceBreakdowns.getOrNull(index)
            val galBadge = breakdown?.let { String.format(Locale.US, "%.1fg", it.finishGallons) }.orEmpty()
            FilterChip(
                selected = index == uiState.selectedSurfaceIndex,
                onClick = { onSelectSurface(index) },
                label = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(surface.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (galBadge.isNotEmpty()) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(galBadge, style = CoatCrewMonoMetricStyle)
                        }
                    }
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("pill_surface_$index"),
            )
        }

        item {
            OutlinedButton(
                onClick = onAddInterior,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("btn_add_interior"),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(4.dp))
                Text(stringResource(R.string.action_add_interior), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        item {
            OutlinedButton(
                onClick = onAddExterior,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("btn_add_exterior"),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(4.dp))
                Text(stringResource(R.string.action_add_exterior), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun CoatCrewSheetsHost(
    uiState: CoatCrewUiState,
    viewModel: CoatCrewViewModel,
    onSelectPlan: (ProPlanType) -> Unit,
    onSignInGoogle: () -> Unit,
    onPickAiPhoto: () -> Unit,
    onExportCsv: () -> Unit,
    onShareQuote: () -> Unit,
    onExportPdf: () -> Unit,
) {
    when (uiState.activeSheet) {
        ActiveSheet.BidSheet -> BidSheetModal(
            bid = uiState.activeBid,
            calculation = uiState.calculation,
            isProActive = uiState.isProActive,
            onDismiss = viewModel::closeSheet,
            onUpdateMetadata = viewModel::updateBidMetadata,
            onUpdatePricing = viewModel::updateBidPricing,
            onSaveBid = viewModel::saveActiveBid,
            onExportCsv = onExportCsv,
            onShareText = onShareQuote,
            onExportPdf = onExportPdf,
        )
        ActiveSheet.Paywall -> ProPaywallSheet(
            billingState = uiState.billingState,
            isProActive = uiState.isProActive,
            onDismiss = viewModel::closeSheet,
            onSelectPlan = onSelectPlan,
            onRestorePurchases = viewModel::restorePurchases,
        )
        ActiveSheet.AiAssessor -> AiPrepAssessorSheet(
            isLoading = uiState.aiLoading,
            assessment = uiState.aiAssessment,
            onDismiss = viewModel::closeSheet,
            onPickPhoto = onPickAiPhoto,
            onRunDemoAnalysis = { viewModel.analyzePhoto(null) },
            onApplyToSurface = viewModel::applyAiAssessmentToCurrentSurface,
        )
        ActiveSheet.CrewTimer -> CrewTimerSheet(
            timerState = uiState.timerState,
            onDismiss = viewModel::closeSheet,
            onToggleRunning = viewModel::toggleJobTimer,
            onSwitchPhase = viewModel::switchTimerPhase,
            onApplyCalibration = viewModel::applyCalibratedRateToBid,
        )
        ActiveSheet.SavedBids -> SavedBidsSheet(
            savedBids = uiState.savedBids,
            onDismiss = viewModel::closeSheet,
            onLoadBid = viewModel::loadSavedBid,
            onRequestDeleteBid = viewModel::requestDeleteBid,
            onCreateNewBid = viewModel::createNewBid,
        )
        ActiveSheet.Settings -> SettingsSyncSheet(
            userSettings = uiState.userSettings,
            syncState = uiState.syncState,
            isProActive = uiState.isProActive,
            onDismiss = viewModel::closeSheet,
            onToggleDynamicColor = viewModel::setDynamicColor,
            onToggleProPreview = viewModel::setProPreviewOverride,
            onSignInGoogle = onSignInGoogle,
            onSyncNow = viewModel::syncNow,
            onSignOut = viewModel::signOutGoogle,
        )
        ActiveSheet.None -> Unit
    }

    val pendingDelete = uiState.pendingDeleteBid
    if (pendingDelete != null) {
        ConfirmDeleteBidDialog(
            bid = pendingDelete,
            onDismiss = viewModel::dismissDeleteBid,
            onConfirm = viewModel::confirmDeleteBid,
        )
    }
}
