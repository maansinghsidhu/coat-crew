package com.northfield.coatcrew.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.northfield.coatcrew.BuildConfig
import com.northfield.coatcrew.R
import com.northfield.coatcrew.data.billing.BillingState
import com.northfield.coatcrew.data.billing.BillingStatusMessage
import com.northfield.coatcrew.data.billing.ProPlanType
import com.northfield.coatcrew.data.local.UserSettings
import com.northfield.coatcrew.data.sync.SyncAccountState
import com.northfield.coatcrew.domain.engine.PaintTakeoffEngine
import com.northfield.coatcrew.domain.model.AiPrepAssessment
import com.northfield.coatcrew.domain.model.JobTimerState
import com.northfield.coatcrew.domain.model.PaintBid
import com.northfield.coatcrew.domain.model.TimerPhase
import com.northfield.coatcrew.ui.theme.CoatCrewMonoMetricStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun ProPaywallSheet(
    billingState: BillingState,
    isProActive: Boolean,
    onDismiss: () -> Unit,
    onSelectPlan: (ProPlanType) -> Unit,
    onRestorePurchases: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .semantics { testTagsAsResourceId = true }
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.paywall_title),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.testTag("txt_paywall_title"),
            )
            Text(
                text = stringResource(R.string.paywall_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (isProActive) {
                ProActiveBanner()
            }
            if (billingState.isPendingPurchase || billingState.statusMessage != BillingStatusMessage.NONE) {
                BillingStatusBanner(billingState = billingState)
            }
            PlanOptionButton(
                label = stringResource(R.string.paywall_plan_yearly),
                price = billingState.formattedPrices[ProPlanType.YEARLY.productId].orEmpty(),
                highlighted = true,
                tag = "btn_plan_yearly",
                onClick = { onSelectPlan(ProPlanType.YEARLY) },
            )
            PlanOptionButton(
                label = stringResource(R.string.paywall_plan_monthly),
                price = billingState.formattedPrices[ProPlanType.MONTHLY.productId].orEmpty(),
                highlighted = false,
                tag = "btn_plan_monthly",
                onClick = { onSelectPlan(ProPlanType.MONTHLY) },
            )
            PlanOptionButton(
                label = stringResource(R.string.paywall_plan_lifetime),
                price = billingState.formattedPrices[ProPlanType.LIFETIME.productId].orEmpty(),
                highlighted = false,
                tag = "btn_plan_lifetime",
                onClick = { onSelectPlan(ProPlanType.LIFETIME) },
            )
            OutlinedButton(
                onClick = onRestorePurchases,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("btn_restore_purchases"),
            ) {
                Text(stringResource(R.string.paywall_restore))
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun BillingStatusBanner(billingState: BillingState) {
    val msgRes = when {
        billingState.isPendingPurchase || billingState.statusMessage == BillingStatusMessage.PENDING_PURCHASE ->
            R.string.msg_billing_pending
        billingState.statusMessage == BillingStatusMessage.BILLING_UNAVAILABLE ->
            R.string.msg_billing_unavailable
        else -> null
    } ?: return
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.secondaryContainer,
    ) {
        Text(
            text = stringResource(msgRes),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
                .testTag("txt_billing_status"),
        )
    }
}

@Composable
private fun ProActiveBanner() {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.primaryContainer,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Outlined.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.action_pro_active),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}

@Composable
private fun PlanOptionButton(
    label: String,
    price: String,
    highlighted: Boolean,
    tag: String,
    onClick: () -> Unit,
) {
    val content: @Composable () -> Unit = {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, modifier = Modifier.weight(1f))
            Text(price, style = CoatCrewMonoMetricStyle)
        }
    }
    val mod = Modifier
        .fillMaxWidth()
        .heightIn(min = 52.dp)
        .testTag(tag)
    if (highlighted) {
        Button(onClick = onClick, modifier = mod) { content() }
    } else {
        OutlinedButton(onClick = onClick, modifier = mod) { content() }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun AiPrepAssessorSheet(
    isLoading: Boolean,
    assessment: AiPrepAssessment?,
    onDismiss: () -> Unit,
    onPickPhoto: () -> Unit,
    onRunDemoAnalysis: () -> Unit,
    onApplyToSurface: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .semantics { testTagsAsResourceId = true }
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.ai_title),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.testTag("txt_ai_title"),
            )
            Text(
                text = stringResource(R.string.ai_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            AiActionButtonsRow(onPickPhoto = onPickPhoto, onRunDemoAnalysis = onRunDemoAnalysis)
            if (isLoading) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(stringResource(R.string.ai_analyzing))
                }
            }
            if (assessment != null) {
                AiResultCard(assessment = assessment, onApplyToSurface = onApplyToSurface)
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun AiActionButtonsRow(
    onPickPhoto: () -> Unit,
    onRunDemoAnalysis: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Button(
            onClick = onPickPhoto,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("btn_ai_pick_photo"),
        ) {
            Icon(Icons.Outlined.PhotoLibrary, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.ai_pick_photo))
        }
        OutlinedButton(
            onClick = onRunDemoAnalysis,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("btn_ai_demo"),
        ) {
            Icon(Icons.Outlined.AutoAwesome, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.ai_analyze_sample))
        }
    }
}

@Composable
private fun AiResultCard(
    assessment: AiPrepAssessment,
    onApplyToSurface: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = assessment.summary,
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.testTag("txt_ai_summary"),
            )
            Text(
                text = "${assessment.detectedMode.name} • ${assessment.suggestedSubstrate.name} • " +
                    assessment.suggestedPrepTier.name,
                style = CoatCrewMonoMetricStyle.copy(fontSize = MaterialTheme.typography.labelMedium.fontSize),
            )
            Text(assessment.trimDensityLabel, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = assessment.confidenceNote,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    Button(
        onClick = onApplyToSurface,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("btn_ai_apply"),
    ) {
        Text(stringResource(R.string.ai_apply_to_surface))
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun CrewTimerSheet(
    timerState: JobTimerState,
    onDismiss: () -> Unit,
    onToggleRunning: () -> Unit,
    onSwitchPhase: () -> Unit,
    onApplyCalibration: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .semantics { testTagsAsResourceId = true }
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Timer, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.timer_title),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.testTag("txt_timer_title"),
                )
            }
            TimerReadoutCard(timerState = timerState)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onToggleRunning,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("btn_timer_toggle"),
                ) {
                    Text(
                        if (timerState.isRunning) {
                            stringResource(R.string.timer_pause)
                        } else {
                            stringResource(R.string.timer_start)
                        },
                    )
                }
                OutlinedButton(
                    onClick = onSwitchPhase,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("btn_timer_switch"),
                ) {
                    Text(stringResource(R.string.timer_switch_phase))
                }
            }
            Button(
                onClick = onApplyCalibration,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("btn_timer_apply"),
            ) {
                Text(stringResource(R.string.timer_apply_calibration))
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun TimerReadoutCard(timerState: JobTimerState) {
    val mins = timerState.totalElapsedSeconds / 60
    val secs = timerState.totalElapsedSeconds % 60
    val formattedClock = String.format(Locale.US, "%02d:%02d", mins, secs)

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = if (timerState.phase == TimerPhase.PREP) {
                    stringResource(R.string.timer_phase_prep)
                } else {
                    stringResource(R.string.timer_phase_spray)
                },
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = formattedClock,
                style = CoatCrewMonoMetricStyle.copy(
                    fontSize = MaterialTheme.typography.displaySmall.fontSize,
                    fontWeight = FontWeight.Bold,
                ),
                modifier = Modifier.testTag("txt_timer_clock"),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = String.format(
                    Locale.US,
                    stringResource(R.string.timer_calibrated_rate),
                    timerState.calibratedSqFtPerHour,
                ),
                style = CoatCrewMonoMetricStyle.copy(
                    fontSize = MaterialTheme.typography.labelLarge.fontSize,
                ),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun SavedBidsSheet(
    savedBids: List<PaintBid>,
    onDismiss: () -> Unit,
    onLoadBid: (PaintBid) -> Unit,
    onRequestDeleteBid: (PaintBid) -> Unit,
    onCreateNewBid: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .semantics { testTagsAsResourceId = true }
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.saved_bids_title),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = onCreateNewBid,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("btn_new_bid"),
                ) {
                    Text(stringResource(R.string.action_new_bid))
                }
            }
            if (savedBids.isEmpty()) {
                Text(
                    text = stringResource(R.string.saved_bids_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("txt_saved_bids_empty"),
                )
            } else {
                savedBids.forEach { saved ->
                    SavedBidRow(
                        saved = saved,
                        onLoadBid = { onLoadBid(saved) },
                        onDeleteBid = { onRequestDeleteBid(saved) },
                    )
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun SavedBidRow(
    saved: PaintBid,
    onLoadBid: () -> Unit,
    onDeleteBid: () -> Unit,
) {
    val calc = PaintTakeoffEngine.calculateBid(saved)
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        onClick = onLoadBid,
        modifier = Modifier.testTag("row_saved_bid_${saved.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(saved.projectName, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "${saved.clientName} • ${saved.surfaces.size} surfaces",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = String.format(Locale.US, "$%.0f", calc.clientBidTotal),
                style = CoatCrewMonoMetricStyle,
                color = MaterialTheme.colorScheme.primary,
            )
            IconButton(
                onClick = onDeleteBid,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("btn_delete_saved_${saved.id}"),
            ) {
                Icon(
                    Icons.Outlined.DeleteOutline,
                    contentDescription = stringResource(R.string.action_delete),
                    tint = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun SettingsSyncSheet(
    userSettings: UserSettings,
    syncState: SyncAccountState,
    isProActive: Boolean,
    onDismiss: () -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
    onToggleProPreview: (Boolean) -> Unit,
    onSignInGoogle: () -> Unit,
    onSyncNow: () -> Unit,
    onSignOut: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .semantics { testTagsAsResourceId = true }
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.testTag("txt_settings_title"),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.settings_dynamic_color),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f),
                )
                Switch(
                    checked = userSettings.dynamicColorEnabled,
                    onCheckedChange = onToggleDynamicColor,
                    modifier = Modifier.testTag("switch_dynamic_color"),
                )
            }
            if (BuildConfig.DEBUG) {
                ProPreviewCard(
                    enabled = userSettings.proPreviewOverride,
                    onToggle = onToggleProPreview,
                )
            }
            CloudSyncCard(
                syncState = syncState,
                isProActive = isProActive,
                onSignInGoogle = onSignInGoogle,
                onSyncNow = onSyncNow,
                onSignOut = onSignOut,
            )
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun ProPreviewCard(
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.settings_pro_preview), style = MaterialTheme.typography.titleSmall)
                Text(
                    text = stringResource(R.string.settings_pro_preview_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = enabled,
                onCheckedChange = onToggle,
                modifier = Modifier.testTag("switch_pro_preview"),
            )
        }
    }
}

@Composable
private fun CloudSyncCard(
    syncState: SyncAccountState,
    isProActive: Boolean,
    onSignInGoogle: () -> Unit,
    onSyncNow: () -> Unit,
    onSignOut: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.CloudSync, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.settings_cloud_sync), style = MaterialTheme.typography.titleSmall)
            }
            if (syncState.signedInUid != null) {
                Text(
                    text = stringResource(
                        R.string.settings_signed_in_as,
                        syncState.signedInEmail ?: syncState.signedInUid,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onSyncNow,
                        enabled = isProActive && !syncState.isSyncing,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("btn_sync_now"),
                    ) {
                        Text(stringResource(R.string.settings_sync_now))
                    }
                    OutlinedButton(
                        onClick = onSignOut,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("btn_sign_out"),
                    ) {
                        Text(stringResource(R.string.settings_sign_out))
                    }
                }
            } else {
                Text(
                    text = stringResource(R.string.settings_offline_mode),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(
                    onClick = onSignInGoogle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("btn_google_signin"),
                ) {
                    Text(stringResource(R.string.settings_sign_in_google))
                }
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun ConfirmDeleteBidDialog(
    bid: PaintBid,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        title = {
            Text(text = stringResource(R.string.confirm_delete_title))
        },
        text = {
            Text(text = stringResource(R.string.confirm_delete_body, bid.projectName))
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                modifier = Modifier.testTag("btn_confirm_delete"),
            ) {
                Text(stringResource(R.string.action_delete))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("btn_cancel_delete"),
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}
