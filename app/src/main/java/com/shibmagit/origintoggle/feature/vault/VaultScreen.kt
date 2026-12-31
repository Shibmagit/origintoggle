package com.shibmagit.origintoggle.feature.vault

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shibmagit.origintoggle.core.designsystem.LocalStyleTokens
import com.shibmagit.origintoggle.core.designsystem.PrimaryButton
import com.shibmagit.origintoggle.core.designsystem.ScreenTitleHeader
import com.shibmagit.origintoggle.core.designsystem.SectionHeader
import com.shibmagit.origintoggle.core.designsystem.StyledBadge
import com.shibmagit.origintoggle.core.designsystem.StyledCard
import com.shibmagit.origintoggle.core.model.PersistenceStatus
import com.shibmagit.origintoggle.core.model.VaultItem

@Composable
fun VaultScreen(
    items: List<VaultItem>,
    canWrite: Boolean,
    onVerifyNow: () -> Unit,
    onRevertOne: (VaultItem) -> Unit,
    onRevertAll: () -> Unit,
    onExportRedactedReport: () -> Unit
) {
    val t = LocalStyleTokens.current
    var showRevertDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 128.dp),
        verticalArrangement = Arrangement.spacedBy(t.sectionSpacing)
    ) {
        item {
            ScreenTitleHeader(
                title = "Vault",
                subtitle = "Exact stock backups, reboot verifier & privacy-safe export",
                badge = "${items.size} saved"
            )
        }

        // Action Bar Card
        item {
            StyledCard {
                Text(
                    text = "Safety Controls",
                    color = t.textPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = t.displayFont
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Every toggle records the original value (or UNSET) before writing, so revert restores stock cleanly.",
                    color = t.textSecondary,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PrimaryButton(
                        text = "Verify",
                        onClick = onVerifyNow,
                        outlined = true,
                        modifier = Modifier.weight(1f)
                    )
                    PrimaryButton(
                        text = "Export Report",
                        onClick = onExportRedactedReport,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (items.isNotEmpty() && canWrite) {
                    Spacer(Modifier.height(8.dp))
                    PrimaryButton(
                        text = "Panic Revert All",
                        onClick = { showRevertDialog = true },
                        outlined = true,
                        tint = t.danger,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        item {
            SectionHeader(title = "Change History & Persistence")
        }

        if (items.isEmpty()) {
            item {
                StyledCard {
                    Text(
                        text = "No backups yet. Toggle any setting in Tweaks and its exact prior value will be stored here automatically.",
                        color = t.textSecondary,
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )
                }
            }
        } else {
            items(items, key = { it.entry.featureId }) { item ->
                val badgeColor = when (item.persistence) {
                    PersistenceStatus.VERIFIED -> t.success
                    PersistenceStatus.PENDING_REBOOT -> t.warning
                    PersistenceStatus.RESET_BY_OS -> t.danger
                    PersistenceStatus.MODIFIED_EXTERNALLY -> t.accentSecondary
                }
                StyledCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.entry.title,
                                color = t.textPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = t.displayFont
                            )
                            Text(
                                text = "${item.entry.namespace}.${item.entry.key}",
                                color = t.textMuted,
                                fontSize = 11.sp,
                                fontFamily = t.monoFont
                            )
                        }
                        StyledBadge(text = item.persistence.label, color = badgeColor)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "stock: ${item.entry.previousValue ?: "UNSET"}  →  live: ${item.liveValue ?: "UNSET"}",
                            color = t.textSecondary,
                            fontSize = 11.sp,
                            fontFamily = t.monoFont,
                            modifier = Modifier.weight(1f)
                        )
                        if (canWrite) {
                            PrimaryButton(
                                text = "Revert",
                                outlined = true,
                                tint = t.warning,
                                onClick = { onRevertOne(item) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showRevertDialog) {
        AlertDialog(
            onDismissRequest = { showRevertDialog = false },
            containerColor = t.surfaceElevated,
            title = { Text("Revert All Changes?", color = t.textPrimary) },
            text = {
                Text(
                    "All ${items.size} backed-up settings will be restored to their exact original values (unset keys will be deleted).",
                    color = t.textSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showRevertDialog = false
                    onRevertAll()
                }) {
                    Text("Revert All", color = t.danger, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRevertDialog = false }) {
                    Text("Cancel", color = t.textSecondary)
                }
            }
        )
    }
}
