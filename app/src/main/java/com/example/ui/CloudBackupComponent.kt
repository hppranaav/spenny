package com.example.ui

import android.content.Context
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import com.example.viewmodel.BackupStatus
import com.example.viewmodel.BudgetViewModel
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun CloudBackupComponent(
    viewModel: BudgetViewModel,
    modifier: Modifier = Modifier
) {
    val backupStatus by viewModel.backupStatus.collectAsState()
    val context = LocalContext.current

    // Shared preferences for last backup timestamp
    val sharedPrefs = remember { context.getSharedPreferences("budget_tracker_prefs", Context.MODE_PRIVATE) }
    var lastBackupTime by remember { mutableStateOf(sharedPrefs.getLong("last_backup_time", 0L)) }

    // Update timestamp when backup is successful
    LaunchedEffect(backupStatus) {
        if (backupStatus is BackupStatus.BackupSuccess) {
            lastBackupTime = sharedPrefs.getLong("last_backup_time", 0L)
        }
    }

    val dateFormatter = remember { SimpleDateFormat("MMM dd, yyyy 'at' hh:mm a", Locale.getDefault()) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, NeutralGray, RoundedCornerShape(16.dp))
            .testTag("cloud_backup_card"),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header row with Icon
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "Cloud",
                        tint = SpotifyGreen,
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Text(
                            text = "DATA SAFETY & SYNC HUB",
                            color = SpotifyGreen,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = "Local Device / Real-Time Cloud Replication",
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Cloud Status Badge
                Surface(
                    color = if (lastBackupTime > 0) SpotifyGreen.copy(alpha = 0.12f) else ColorAtBudget.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = if (lastBackupTime > 0) "Synchronized" else "No Backup Saved",
                        color = if (lastBackupTime > 0) SpotifyGreen else ColorAtBudget,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = "Keep your budgets, categories, transaction items, and savings progress safe. Recover from on-device local sqlite database in real-time.",
                color = TextSecondary,
                fontSize = 11.sp,
                lineHeight = 15.sp
            )

            // Dynamic Action status screen
            AnimatedContent(
                targetState = backupStatus,
                label = "backupStatusAnimation"
            ) { status ->
                when (status) {
                    is BackupStatus.Idle -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = "History",
                                tint = TextMuted,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = if (lastBackupTime > 0) "Last Backed Up: ${dateFormatter.format(Date(lastBackupTime))}" else "Data resides purely on local SQLITE device storage.",
                                color = TextMuted,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Normal
                            )
                        }
                    }
                    is BackupStatus.BackingUp -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(DarkSurfaceLight, RoundedCornerShape(8.dp))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(
                                color = SpotifyGreen,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Column {
                                Text(
                                    text = "Uploading to Cloud Storage...",
                                    color = TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Encrypting database entities • Compressing JSON stream",
                                    color = TextMuted,
                                    fontSize = 9.sp
                                )
                            }
                        }
                    }
                    is BackupStatus.Restoring -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(DarkSurfaceLight, RoundedCornerShape(8.dp))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(
                                color = AccentCyan,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Column {
                                Text(
                                    text = "Rebuilding Database Entities...",
                                    color = TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Decompressing payload • Checking primary indexes",
                                    color = TextMuted,
                                    fontSize = 9.sp
                                )
                            }
                        }
                    }
                    is BackupStatus.BackupSuccess -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(SpotifyGreen.copy(alpha = 0.08f), RoundedCornerShape(8.dp))
                                .border(1.dp, SpotifyGreen.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Success",
                                tint = SpotifyGreen,
                                modifier = Modifier.size(24.dp)
                            )
                            Column {
                                Text(
                                    text = "Backup Succeeded!",
                                    color = SpotifyGreen,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Uploaded ${status.recordCount} entities successfully (${String.format("%.2f", status.payloadSize / 1024f)} KB payload)",
                                    color = TextSecondary,
                                    fontSize = 9.sp
                                )
                            }
                        }
                    }
                    is BackupStatus.RestoreSuccess -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(SpotifyGreen.copy(alpha = 0.08f), RoundedCornerShape(8.dp))
                                .border(1.dp, SpotifyGreen.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Restored",
                                tint = SpotifyGreen,
                                modifier = Modifier.size(24.dp)
                            )
                            Column {
                                Text(
                                    text = "Sync & Recovery Completed!",
                                    color = SpotifyGreen,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Re-imported ${status.recordCount} rows seamlessly without conflict.",
                                    color = TextSecondary,
                                    fontSize = 9.sp
                                )
                            }
                        }
                    }
                    is BackupStatus.BackupError -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ColorOverBudget.copy(alpha = 0.08f), RoundedCornerShape(8.dp))
                                .border(1.dp, ColorOverBudget.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = "Error",
                                tint = ColorOverBudget,
                                modifier = Modifier.size(24.dp)
                            )
                            Column {
                                Text(
                                    text = "Backup Failed",
                                    color = ColorOverBudget,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = status.message,
                                    color = TextSecondary,
                                    fontSize = 9.sp
                                )
                            }
                        }
                    }
                    is BackupStatus.RestoreError -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ColorOverBudget.copy(alpha = 0.08f), RoundedCornerShape(8.dp))
                                .border(1.dp, ColorOverBudget.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = "Error",
                                tint = ColorOverBudget,
                                modifier = Modifier.size(24.dp)
                            )
                            Column {
                                Text(
                                    text = "Recovery Cancelled",
                                    color = ColorOverBudget,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = status.message,
                                    color = TextSecondary,
                                    fontSize = 9.sp
                                )
                            }
                        }
                    }
                }
            }

            // Dual Action Primary Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Outlined Recovery Button
                OutlinedButton(
                    onClick = { viewModel.restoreFromCloud() },
                    border = BorderStroke(1.dp, NeutralGray),
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("restore_from_cloud_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Restore",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Restore Sync", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }

                // Filled Backup Button
                Button(
                    onClick = { viewModel.backupToCloud() },
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SpotifyGreen, contentColor = Color.Black),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("backup_to_cloud_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Backup",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Backup Now", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }
    }
}
