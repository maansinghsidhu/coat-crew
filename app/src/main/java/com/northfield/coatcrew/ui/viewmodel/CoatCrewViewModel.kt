package com.northfield.coatcrew.ui.viewmodel

import android.app.Activity
import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.northfield.coatcrew.BuildConfig
import com.northfield.coatcrew.CoatCrewApplication
import com.northfield.coatcrew.R
import com.northfield.coatcrew.data.billing.BillingState
import com.northfield.coatcrew.data.billing.ProPlanType
import com.northfield.coatcrew.data.local.UserSettings
import com.northfield.coatcrew.data.local.toDomain
import com.northfield.coatcrew.data.local.toEntity
import com.northfield.coatcrew.data.sync.SyncAccountState
import com.northfield.coatcrew.domain.engine.CsvTintExporter
import com.northfield.coatcrew.domain.engine.PaintCatalog
import com.northfield.coatcrew.domain.engine.PaintTakeoffEngine
import com.northfield.coatcrew.domain.model.AiPrepAssessment
import com.northfield.coatcrew.domain.model.ApplicationMethod
import com.northfield.coatcrew.domain.model.BidCalculationResult
import com.northfield.coatcrew.domain.model.CanvasZone
import com.northfield.coatcrew.domain.model.FinishSheen
import com.northfield.coatcrew.domain.model.JobTimerState
import com.northfield.coatcrew.domain.model.PaintBid
import com.northfield.coatcrew.domain.model.PaintSkuPreset
import com.northfield.coatcrew.domain.model.PaintSurface
import com.northfield.coatcrew.domain.model.PrepTier
import com.northfield.coatcrew.domain.model.SubstrateType
import com.northfield.coatcrew.domain.model.SurfaceMode
import com.northfield.coatcrew.widget.WidgetBidSnapshot
import com.northfield.coatcrew.widget.WidgetSnapshotStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID

sealed interface ActiveSheet {
    data object None : ActiveSheet
    data object BidSheet : ActiveSheet
    data object SavedBids : ActiveSheet
    data object Settings : ActiveSheet
    data object Paywall : ActiveSheet
    data object AiAssessor : ActiveSheet
    data object CrewTimer : ActiveSheet
}

data class CoatCrewUiState(
    val activeBid: PaintBid,
    val calculation: BidCalculationResult,
    val savedBids: List<PaintBid> = emptyList(),
    val customPresets: List<PaintSkuPreset> = emptyList(),
    val allPresets: List<PaintSkuPreset> = PaintCatalog.defaultPresets,
    val selectedSurfaceIndex: Int = 0,
    val userSettings: UserSettings = UserSettings(),
    val billingState: BillingState = BillingState(),
    val syncState: SyncAccountState = SyncAccountState(),
    val timerState: JobTimerState = JobTimerState(),
    val activeSheet: ActiveSheet = ActiveSheet.None,
    val aiLoading: Boolean = false,
    val aiAssessment: AiPrepAssessment? = null,
    val pendingDeleteBid: PaintBid? = null,
    val snackbarMessage: String? = null,
) {
    val isProActive: Boolean
        get() = billingState.isPlayProActive || (BuildConfig.DEBUG && userSettings.proPreviewOverride)

    val selectedSurface: PaintSurface?
        get() = activeBid.surfaces.getOrNull(selectedSurfaceIndex)
}

class CoatCrewViewModel @JvmOverloads constructor(
    application: Application,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
) : AndroidViewModel(application) {

    private val json = Json { ignoreUnknownKeys = true }
    private val app = application as CoatCrewApplication
    private val dao = app.database.paintBidDao()
    private val prefs = app.preferencesStore
    private val billing = app.billingRepository
    private val aiAssessor = app.aiPrepAssessor
    private val cloudSync = app.cloudSyncRepository
    private val pdfGenerator = app.pdfProposalGenerator
    private val timerCoordinator = app.jobTimerCoordinator

    private var hasUserMutatedBid = savedStateHandle.contains(KEY_ACTIVE_BID_JSON)

    private val activeBidFlow = MutableStateFlow(restoreBidFromSavedState() ?: createDefaultSeedBid())
    private val selectedSurfaceIndexFlow = MutableStateFlow(savedStateHandle[KEY_SURFACE_INDEX] ?: 0)
    private val activeSheetFlow = MutableStateFlow(restoreSheetFromSavedState())
    private val aiLoadingFlow = MutableStateFlow(false)
    private val aiAssessmentFlow = MutableStateFlow<AiPrepAssessment?>(null)
    private val pendingDeleteBidFlow = MutableStateFlow<PaintBid?>(null)
    private val snackbarMessageFlow = MutableStateFlow<String?>(null)

    private val savedBidsFlow = dao.observeAllBids()
    private val customPresetsFlow = dao.observeCustomPresets()

    @Suppress("UNCHECKED_CAST")
    val uiState: StateFlow<CoatCrewUiState> = combine(
        activeBidFlow,
        savedBidsFlow,
        customPresetsFlow,
        selectedSurfaceIndexFlow,
        prefs.settingsFlow,
        billing.billingState,
        cloudSync.syncState,
        timerCoordinator.timerState,
        activeSheetFlow,
        aiLoadingFlow,
        aiAssessmentFlow,
        pendingDeleteBidFlow,
        snackbarMessageFlow,
    ) { values ->
        val bid = values[0] as PaintBid
        val savedEntities = values[1] as List<com.northfield.coatcrew.data.local.BidWithSurfaces>
        val customPresetEntities = values[2] as List<com.northfield.coatcrew.data.local.PaintSkuPresetEntity>
        val surfaceIndex = values[3] as Int
        val settings = values[4] as UserSettings
        val billingState = values[5] as BillingState
        val syncState = values[6] as SyncAccountState
        val timerState = values[7] as JobTimerState
        val sheet = values[8] as ActiveSheet
        val aiLoading = values[9] as Boolean
        val aiResult = values[10] as AiPrepAssessment?
        val deleteCandidate = values[11] as PaintBid?
        val snackbar = values[12] as String?

        val customPresets = customPresetEntities.map { it.toDomain() }
        val calc = PaintTakeoffEngine.calculateBid(bid, customPresets)

        WidgetSnapshotStore.save(
            app,
            WidgetBidSnapshot(
                projectName = bid.projectName,
                primerGal = calc.primerBuckets.purchaseGallons,
                finishGal = calc.finishBuckets.purchaseGallons,
                crewHours = calc.totalCrewHours,
                clientBidTotal = calc.clientBidTotal,
            ),
        )

        CoatCrewUiState(
            activeBid = bid,
            calculation = calc,
            savedBids = savedEntities.map { it.toDomain() },
            customPresets = customPresets,
            allPresets = PaintCatalog.defaultPresets + customPresets,
            selectedSurfaceIndex = surfaceIndex.coerceIn(0, (bid.surfaces.size - 1).coerceAtLeast(0)),
            userSettings = settings,
            billingState = billingState,
            syncState = syncState,
            timerState = timerState,
            activeSheet = sheet,
            aiLoading = aiLoading,
            aiAssessment = aiResult,
            pendingDeleteBid = deleteCandidate,
            snackbarMessage = snackbar,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = run {
            val seed = createDefaultSeedBid()
            CoatCrewUiState(
                activeBid = seed,
                calculation = PaintTakeoffEngine.calculateBid(seed),
            )
        },
    )

    init {
        viewModelScope.launch {
            activeBidFlow.collect { bid ->
                savedStateHandle[KEY_ACTIVE_BID_JSON] = json.encodeToString(bid)
            }
        }
        viewModelScope.launch {
            selectedSurfaceIndexFlow.collect { idx ->
                savedStateHandle[KEY_SURFACE_INDEX] = idx
            }
        }
        viewModelScope.launch {
            activeSheetFlow.collect { sheet ->
                savedStateHandle[KEY_ACTIVE_SHEET] = sheet::class.simpleName ?: "None"
            }
        }
        viewModelScope.launch {
            if (hasUserMutatedBid) return@launch
            val snapshot = prefs.getSettingsSnapshot()
            val savedId = snapshot.activeBidId
            if (!savedId.isNullOrBlank()) {
                val restored = withContext(Dispatchers.IO) { dao.getBidWithSurfaces(savedId)?.toDomain() }
                if (!hasUserMutatedBid && restored != null && restored.surfaces.isNotEmpty()) {
                    activeBidFlow.value = restored
                }
            }
        }
    }

    fun selectSurface(index: Int) {
        val count = activeBidFlow.value.surfaces.size
        if (count > 0) {
            selectedSurfaceIndexFlow.value = index.coerceIn(0, count - 1)
        }
    }

    fun openSheet(sheet: ActiveSheet) {
        activeSheetFlow.value = sheet
    }

    fun closeSheet() {
        activeSheetFlow.value = ActiveSheet.None
    }

    fun consumeSnackbar() {
        snackbarMessageFlow.value = null
        billing.clearStatusMessage()
    }

    fun updateBidMetadata(projectName: String, clientName: String) {
        hasUserMutatedBid = true
        activeBidFlow.update {
            it.copy(
                projectName = projectName,
                clientName = clientName,
                updatedAtEpochMs = System.currentTimeMillis(),
            )
        }
    }

    fun updateBidPricing(hourlyRate: Double, overheadPct: Double, marginPct: Double) {
        hasUserMutatedBid = true
        activeBidFlow.update {
            it.copy(
                hourlyCrewRate = hourlyRate.coerceIn(20.0, 250.0),
                overheadPercent = overheadPct.coerceIn(0.0, 50.0),
                grossMarginPercent = marginPct.coerceIn(0.0, 75.0),
                updatedAtEpochMs = System.currentTimeMillis(),
            )
        }
    }

    fun addSurface(mode: SurfaceMode) {
        hasUserMutatedBid = true
        val nextIndex = activeBidFlow.value.surfaces.size + 1
        val newSurface = if (mode == SurfaceMode.EXTERIOR) {
            PaintSurface(
                name = "Exterior Facade #$nextIndex",
                mode = SurfaceMode.EXTERIOR,
                lengthFt = 32.0,
                widthFt = 1.0,
                heightFt = 10.0,
                gablePeakFt = 6.0,
                doorCount = 1,
                windowCount = 3,
                substrate = SubstrateType.CLAPBOARD,
                applicationMethod = ApplicationMethod.AIRLESS_SPRAY,
                prepTier = PrepTier.SCRAPE_CAULK,
                finishSheen = FinishSheen.SATIN,
                primerEnabled = true,
                ceilingCoats = 0,
                skuPresetId = "sw_cashmere",
            )
        } else {
            PaintSurface(
                name = "Room #$nextIndex",
                mode = SurfaceMode.INTERIOR,
                lengthFt = 14.0,
                widthFt = 12.0,
                heightFt = 9.0,
                doorCount = 1,
                windowCount = 2,
                substrate = SubstrateType.DRYWALL_PRIMED,
                applicationMethod = ApplicationMethod.BRUSH_ROLL,
                prepTier = PrepTier.LIGHT_SAND,
                finishSheen = FinishSheen.EGGSHELL,
                primerEnabled = false,
            )
        }
        activeBidFlow.update { bid ->
            bid.copy(
                surfaces = bid.surfaces + newSurface,
                updatedAtEpochMs = System.currentTimeMillis(),
            )
        }
        selectedSurfaceIndexFlow.value = activeBidFlow.value.surfaces.lastIndex
    }

    fun removeCurrentSurface() {
        val surfaces = activeBidFlow.value.surfaces
        if (surfaces.size <= 1) return
        val idx = selectedSurfaceIndexFlow.value.coerceIn(0, surfaces.lastIndex)
        val remaining = surfaces.toMutableList().apply { removeAt(idx) }
        activeBidFlow.update {
            it.copy(surfaces = remaining, updatedAtEpochMs = System.currentTimeMillis())
        }
        selectedSurfaceIndexFlow.value = idx.coerceIn(0, remaining.lastIndex)
    }

    fun updateCurrentSurface(transform: (PaintSurface) -> PaintSurface) {
        hasUserMutatedBid = true
        val surfaces = activeBidFlow.value.surfaces
        val idx = selectedSurfaceIndexFlow.value.coerceIn(0, (surfaces.size - 1).coerceAtLeast(0))
        if (surfaces.isEmpty()) return
        val updated = surfaces.toMutableList()
        updated[idx] = transform(updated[idx])
        activeBidFlow.update {
            it.copy(surfaces = updated, updatedAtEpochMs = System.currentTimeMillis())
        }
    }

    fun cycleCanvasZone(zone: CanvasZone) {
        updateCurrentSurface { surface ->
            PaintTakeoffEngine.cycleZoneCoats(surface, zone)
        }
    }

    fun toggleSurfaceMode(mode: SurfaceMode) {
        updateCurrentSurface { surface ->
            val defaultSubstrate = if (mode == SurfaceMode.EXTERIOR) {
                SubstrateType.CLAPBOARD
            } else {
                SubstrateType.DRYWALL_PRIMED
            }
            surface.copy(
                mode = mode,
                substrate = defaultSubstrate,
                ceilingCoats = if (mode == SurfaceMode.EXTERIOR) 0 else surface.ceilingCoats.coerceAtLeast(1),
                gablePeakFt = if (mode == SurfaceMode.EXTERIOR && surface.gablePeakFt <= 0.0) {
                    5.0
                } else {
                    surface.gablePeakFt
                },
            )
        }
    }

    fun saveActiveBid() {
        val bid = activeBidFlow.value.copy(updatedAtEpochMs = System.currentTimeMillis())
        activeBidFlow.value = bid
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                dao.saveBidWithSurfaces(
                    bid.toEntity(),
                    bid.surfaces.mapIndexed { index, surface -> surface.toEntity(bid.id, index) },
                )
            }
            prefs.setActiveBidId(bid.id)
            if (uiState.value.isProActive && uiState.value.syncState.signedInUid != null) {
                cloudSync.syncBid(bid)
            }
            snackbarMessageFlow.value = app.getString(R.string.msg_bid_saved)
        }
    }

    fun loadSavedBid(bid: PaintBid) {
        hasUserMutatedBid = true
        activeBidFlow.value = bid
        selectedSurfaceIndexFlow.value = 0
        activeSheetFlow.value = ActiveSheet.None
        viewModelScope.launch {
            prefs.setActiveBidId(bid.id)
        }
    }

    fun createNewBid() {
        hasUserMutatedBid = true
        val fresh = createDefaultSeedBid().copy(
            id = UUID.randomUUID().toString(),
            projectName = "New Paint Bid",
            clientName = "Walkthrough Client",
            updatedAtEpochMs = System.currentTimeMillis(),
        )
        activeBidFlow.value = fresh
        selectedSurfaceIndexFlow.value = 0
        activeSheetFlow.value = ActiveSheet.None
    }

    fun requestDeleteBid(bid: PaintBid) {
        pendingDeleteBidFlow.value = bid
    }

    fun dismissDeleteBid() {
        pendingDeleteBidFlow.value = null
    }

    fun confirmDeleteBid() {
        val target = pendingDeleteBidFlow.value ?: return
        pendingDeleteBidFlow.value = null
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                dao.deleteBidById(target.id)
            }
        }
    }

    fun saveCustomPreset(
        brand: String,
        productName: String,
        firstCoatSpread: Double,
        nextCoatSpread: Double,
        finishCost: Double,
    ) {
        if (!uiState.value.isProActive) {
            activeSheetFlow.value = ActiveSheet.Paywall
            return
        }
        val preset = PaintSkuPreset(
            id = "custom_${UUID.randomUUID().toString().take(8)}",
            brand = brand.trim().ifBlank { "Custom" },
            productName = productName.trim().ifBlank { "Pro Paint SKU" },
            firstCoatSpreadSqFtPerGal = firstCoatSpread.coerceIn(280.0, 450.0),
            nextCoatSpreadSqFtPerGal = nextCoatSpread.coerceIn(320.0, 500.0),
            primerSpreadSqFtPerGal = 350.0,
            finishCostPerGal = finishCost.coerceIn(20.0, 180.0),
            primerCostPerGal = 42.0,
            isProPreset = true,
        )
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                dao.upsertCustomPreset(preset.toEntity())
            }
            updateCurrentSurface { it.copy(skuPresetId = preset.id) }
        }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { prefs.setDynamicColor(enabled) }
    }

    fun setProPreviewOverride(enabled: Boolean) {
        viewModelScope.launch { prefs.setProPreviewOverride(enabled) }
    }

    fun launchPurchase(activity: Activity, plan: ProPlanType) {
        billing.launchPurchase(activity, plan)
    }

    fun restorePurchases() {
        billing.restorePurchases()
    }

    fun onAppResume() {
        billing.onResumeRefresh()
        cloudSync.refreshAuthState()
    }

    fun signInWithGoogle(activity: Activity) {
        viewModelScope.launch {
            val res = cloudSync.signInWithGoogle(activity)
            if (res.isFailure) {
                snackbarMessageFlow.value = app.getString(R.string.msg_sync_local_fallback)
            } else {
                snackbarMessageFlow.value = app.getString(R.string.msg_sync_complete)
            }
        }
    }

    fun signOutGoogle() {
        cloudSync.signOut()
    }

    fun syncNow() {
        if (!uiState.value.isProActive) {
            activeSheetFlow.value = ActiveSheet.Paywall
            return
        }
        viewModelScope.launch {
            val ok = cloudSync.syncBid(activeBidFlow.value)
            snackbarMessageFlow.value = if (ok) {
                app.getString(R.string.msg_sync_complete)
            } else {
                app.getString(R.string.msg_sync_local_fallback)
            }
        }
    }

    fun analyzePhoto(uri: Uri?) {
        if (!uiState.value.isProActive) {
            activeSheetFlow.value = ActiveSheet.Paywall
            return
        }
        val mode = uiState.value.selectedSurface?.mode ?: SurfaceMode.INTERIOR
        aiLoadingFlow.value = true
        viewModelScope.launch {
            val result = aiAssessor.assessPhoto(uri, mode)
            aiAssessmentFlow.value = result
            aiLoadingFlow.value = false
            cloudSync.recordAiAssessment(result)
        }
    }

    fun applyAiAssessmentToCurrentSurface() {
        val assessment = aiAssessmentFlow.value ?: return
        updateCurrentSurface { current ->
            current.copy(
                mode = assessment.detectedMode,
                substrate = assessment.suggestedSubstrate,
                prepTier = assessment.suggestedPrepTier,
                heightFt = if (assessment.vaultedCeilingDetected) 12.0 else current.heightFt,
                doorCount = assessment.estimatedDoors,
                windowCount = assessment.estimatedWindows,
                primerEnabled = assessment.primerRecommended,
                wallNorthCoats = assessment.recommendedFinishCoats,
                wallEastCoats = assessment.recommendedFinishCoats,
                wallSouthCoats = assessment.recommendedFinishCoats,
                wallWestCoats = assessment.recommendedFinishCoats,
            )
        }
        activeSheetFlow.value = ActiveSheet.None
    }

    fun toggleJobTimer() = timerCoordinator.toggleRunning()

    fun switchTimerPhase() = timerCoordinator.switchPhase()

    fun resetJobTimer() = timerCoordinator.reset()

    fun updateTimerAreaSqFt(areaSqFt: Double) = timerCoordinator.setAreaCoveredSqFt(areaSqFt)

    fun applyCalibratedRateToBid() {
        val rate = uiState.value.timerState.calibratedSqFtPerHour
        activeBidFlow.update {
            it.copy(
                calibratedSqFtPerHour = rate,
                updatedAtEpochMs = System.currentTimeMillis(),
            )
        }
        viewModelScope.launch { prefs.setCalibratedRate(rate) }
        activeSheetFlow.value = ActiveSheet.None
    }

    suspend fun createCsvExportFile(): File = withContext(Dispatchers.IO) {
        val state = uiState.value
        val dir = File(app.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "coatcrew_tint_list.csv")
        file.writeText(CsvTintExporter.exportTintCsv(state.activeBid, state.calculation))
        file
    }

    suspend fun createPdfProposalFile(): File? {
        val state = uiState.value
        if (!state.isProActive) {
            activeSheetFlow.value = ActiveSheet.Paywall
            return null
        }
        return withContext(Dispatchers.IO) {
            pdfGenerator.generateProposalPdf(state.activeBid, state.calculation)
        }
    }

    fun buildPlainTextQuote(): String {
        val state = uiState.value
        return CsvTintExporter.formatPlainTextQuote(state.activeBid, state.calculation)
    }

    private fun restoreBidFromSavedState(): PaintBid? {
        val raw = savedStateHandle.get<String>(KEY_ACTIVE_BID_JSON) ?: return null
        return runCatching { json.decodeFromString<PaintBid>(raw) }.getOrNull()
    }

    private fun restoreSheetFromSavedState(): ActiveSheet = when (savedStateHandle.get<String>(KEY_ACTIVE_SHEET)) {
        "BidSheet" -> ActiveSheet.BidSheet
        "SavedBids" -> ActiveSheet.SavedBids
        "Settings" -> ActiveSheet.Settings
        "Paywall" -> ActiveSheet.Paywall
        "AiAssessor" -> ActiveSheet.AiAssessor
        "CrewTimer" -> ActiveSheet.CrewTimer
        else -> ActiveSheet.None
    }

    companion object {
        private const val KEY_ACTIVE_BID_JSON = "ss_active_bid_json"
        private const val KEY_SURFACE_INDEX = "ss_surface_index"
        private const val KEY_ACTIVE_SHEET = "ss_active_sheet"
    }

    private fun createDefaultSeedBid(): PaintBid = PaintBid(
        id = "seed_oakridge_bid",
        projectName = "Oakridge Living & Trim",
        clientName = "M. Alvarez",
        surfaces = listOf(
            PaintSurface(
                id = "seed_living_room",
                name = "Living Room",
                mode = SurfaceMode.INTERIOR,
                lengthFt = 18.0,
                widthFt = 14.0,
                heightFt = 9.0,
                doorCount = 2,
                windowCount = 3,
                substrate = SubstrateType.DRYWALL_PRIMED,
                applicationMethod = ApplicationMethod.BRUSH_ROLL,
                prepTier = PrepTier.LIGHT_SAND,
                finishSheen = FinishSheen.EGGSHELL,
                primerEnabled = false,
                wallNorthCoats = 2,
                wallEastCoats = 2,
                wallSouthCoats = 2,
                wallWestCoats = 2,
                ceilingCoats = 1,
                doorCoats = 2,
                windowTrimCoats = 2,
                baseboardCoats = 2,
            ),
            PaintSurface(
                id = "seed_front_facade",
                name = "Front Porch Siding",
                mode = SurfaceMode.EXTERIOR,
                lengthFt = 34.0,
                widthFt = 1.0,
                heightFt = 10.0,
                gablePeakFt = 6.0,
                doorCount = 1,
                windowCount = 3,
                substrate = SubstrateType.CLAPBOARD,
                applicationMethod = ApplicationMethod.AIRLESS_SPRAY,
                prepTier = PrepTier.SCRAPE_CAULK,
                finishSheen = FinishSheen.SATIN,
                primerEnabled = true,
                wallNorthCoats = 2,
                ceilingCoats = 0,
                doorCoats = 2,
                windowTrimCoats = 2,
                baseboardCoats = 2,
            ),
        ),
        hourlyCrewRate = 68.0,
        overheadPercent = 12.0,
        grossMarginPercent = 28.0,
    )
}
