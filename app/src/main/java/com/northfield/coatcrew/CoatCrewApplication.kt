package com.northfield.coatcrew

import android.app.Application
import com.northfield.coatcrew.data.ai.AiPrepAssessor
import com.northfield.coatcrew.data.billing.BillingRepository
import com.northfield.coatcrew.data.export.PdfProposalGenerator
import com.northfield.coatcrew.data.local.AppPreferencesStore
import com.northfield.coatcrew.data.local.CoatCrewDatabase
import com.northfield.coatcrew.data.sync.CloudSyncRepository
import com.northfield.coatcrew.service.JobTimerCoordinator

class CoatCrewApplication : Application() {

    val database: CoatCrewDatabase by lazy { CoatCrewDatabase.getInstance(this) }
    val preferencesStore: AppPreferencesStore by lazy { AppPreferencesStore(this) }
    val billingRepository: BillingRepository by lazy { BillingRepository(this) }
    val aiPrepAssessor: AiPrepAssessor by lazy { AiPrepAssessor(this) }
    val cloudSyncRepository: CloudSyncRepository by lazy { CloudSyncRepository(this) }
    val pdfProposalGenerator: PdfProposalGenerator by lazy { PdfProposalGenerator(this) }
    val jobTimerCoordinator: JobTimerCoordinator by lazy { JobTimerCoordinator(this) }

    override fun onCreate() {
        super.onCreate()
        jobTimerCoordinator.ensureNotificationChannel()
        billingRepository.connectAndRefresh()
        cloudSyncRepository.refreshAuthState()
    }
}
