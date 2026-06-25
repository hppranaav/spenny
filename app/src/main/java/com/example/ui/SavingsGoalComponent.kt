package com.example.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SavingsGoalEntity
import com.example.ui.theme.*
import com.example.viewmodel.BudgetViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SavingsGoalComponent(
    viewModel: BudgetViewModel,
    modifier: Modifier = Modifier
) {
    val goals by viewModel.savingsGoals.collectAsState()
    val currencySymbol by viewModel.currencySymbol.collectAsState()

    var showAddGoalDialog by remember { mutableStateOf(false) }
    var selectedGoalForQuickUpdate by remember { mutableStateOf<SavingsGoalEntity?>(null) }
    var showEditGoalDialog by remember { mutableStateOf<SavingsGoalEntity?>(null) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
    ) {
        // Section Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "SAVINGS MILESTONES",
                    color = SpotifyGreen,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Text(
                    text = "Active Savings Goals",
                    color = TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            TextButton(
                onClick = { showAddGoalDialog = true },
                colors = ButtonDefaults.textButtonColors(contentColor = SpotifyGreen),
                modifier = Modifier.testTag("add_savings_goal_header_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add Goal",
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(text = "Add Goal", fontWeight = FontWeight.Bold)
            }
        }

        if (goals.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DarkSurface, RoundedCornerShape(12.dp))
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = "No goals",
                        tint = TextMuted,
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "No savings goals registered yet.",
                        color = TextSecondary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = { showAddGoalDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = SpotifyGreen, contentColor = Color.Black),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Text("Create Your First Goal", fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            // LazyRow of beautiful active milestones
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(goals, key = { it.id }) { goal ->
                    SavingsGoalCard(
                        goal = goal,
                        onClickQuickUpdate = { selectedGoalForQuickUpdate = goal },
                        onClickEdit = { showEditGoalDialog = goal },
                        currencySymbol = currencySymbol
                    )
                }
            }
        }
    }

    // --- DIALOGS ---

    // 1. Add Savings Goal Dialog
    if (showAddGoalDialog) {
        var title by remember { mutableStateOf("") }
        var targetAmount by remember { mutableStateOf("") }
        var currentSaved by remember { mutableStateOf("") }
        var milestoneRatioText by remember { mutableStateOf("80") } // milestone default 80%
        var errorText by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showAddGoalDialog = false },
            containerColor = DarkSurface,
            title = {
                Text(
                    text = "Create Savings Goal",
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Goal Name (e.g., Tokyo Trip)") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = SpotifyGreen,
                            focusedLabelColor = SpotifyGreen,
                            unfocusedBorderColor = NeutralGray,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("savings_title_input")
                    )

                    OutlinedTextField(
                        value = targetAmount,
                        onValueChange = { targetAmount = it },
                        label = { Text("Target Amount (${currencySymbol})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = SpotifyGreen,
                            focusedLabelColor = SpotifyGreen,
                            unfocusedBorderColor = NeutralGray,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("savings_target_input")
                    )

                    OutlinedTextField(
                        value = currentSaved,
                        onValueChange = { currentSaved = it },
                        label = { Text("Initial Saved Amount (${currencySymbol})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = SpotifyGreen,
                            focusedLabelColor = SpotifyGreen,
                            unfocusedBorderColor = NeutralGray,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("savings_initial_input")
                    )

                    OutlinedTextField(
                        value = milestoneRatioText,
                        onValueChange = { milestoneRatioText = it },
                        label = { Text("Milestone Indicator Trigger % (0-100)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = SpotifyGreen,
                            focusedLabelColor = SpotifyGreen,
                            unfocusedBorderColor = NeutralGray,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("savings_milestone_percent_input")
                    )

                    if (errorText != null) {
                        Text(
                            text = errorText!!,
                            color = ColorOverBudget,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val targetVal = targetAmount.toDoubleOrNull()
                        val currentVal = currentSaved.toDoubleOrNull() ?: 0.0
                        val milestonePerc = milestoneRatioText.toFloatOrNull() ?: 80f

                        if (title.isBlank()) {
                            errorText = "Please enter a valid goal name"
                        } else if (targetVal == null || targetVal <= 0) {
                            errorText = "Please enter a positive target savings amount"
                        } else if (currentVal < 0) {
                            errorText = "Savings cannot be negative"
                        } else if (milestonePerc < 0 || milestonePerc > 100) {
                            errorText = "Milestone percentage must be between 0 and 100"
                        } else {
                            viewModel.addSavingsGoal(
                                title = title.trim(),
                                targetAmount = targetVal,
                                currentSaved = currentVal,
                                milestoneRatio = milestonePerc / 100f
                            )
                            showAddGoalDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SpotifyGreen, contentColor = Color.Black),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.testTag("savings_save_button")
                ) {
                    Text("Create Goal", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showAddGoalDialog = false },
                    colors = ButtonDefaults.textButtonColors(contentColor = TextSecondary)
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    // 2. Edit Savings Goal Dialog
    val editGoal = showEditGoalDialog
    if (editGoal != null) {
        var title by remember(editGoal) { mutableStateOf(editGoal.title) }
        var targetAmount by remember(editGoal) { mutableStateOf(editGoal.targetAmount.toString()) }
        var currentSaved by remember(editGoal) { mutableStateOf(editGoal.currentSaved.toString()) }
        var milestoneRatioText by remember(editGoal) { mutableStateOf((editGoal.milestoneRatio * 100).toInt().toString()) }
        var errorText by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showEditGoalDialog = null },
            containerColor = DarkSurface,
            title = {
                Text(
                    text = "Edit Goal Details",
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Goal Name") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = SpotifyGreen,
                            unfocusedBorderColor = NeutralGray,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = targetAmount,
                        onValueChange = { targetAmount = it },
                        label = { Text("Target Amount (${currencySymbol})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = SpotifyGreen,
                            unfocusedBorderColor = NeutralGray,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = currentSaved,
                        onValueChange = { currentSaved = it },
                        label = { Text("Current Saved Amount (${currencySymbol})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = SpotifyGreen,
                            unfocusedBorderColor = NeutralGray,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = milestoneRatioText,
                        onValueChange = { milestoneRatioText = it },
                        label = { Text("Target Milestone Trigger %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = SpotifyGreen,
                            unfocusedBorderColor = NeutralGray,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (errorText != null) {
                        Text(
                            text = errorText!!,
                            color = ColorOverBudget,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedButton(
                        onClick = {
                            viewModel.deleteSavingsGoal(editGoal.id)
                            showEditGoalDialog = null
                        },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ColorOverBudget),
                        border = BorderStroke(1.dp, ColorOverBudget.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete Goal",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Delete Savings Goal", fontWeight = FontWeight.Bold)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val targetVal = targetAmount.toDoubleOrNull()
                        val currentVal = currentSaved.toDoubleOrNull()
                        val milestonePerc = milestoneRatioText.toFloatOrNull() ?: 80f

                        if (title.isBlank()) {
                            errorText = "Please enter a valid goal name"
                        } else if (targetVal == null || targetVal <= 0) {
                            errorText = "Please enter a positive target savings amount"
                        } else if (currentVal == null || currentVal < 0) {
                            errorText = "Please enter secondary actual saved amount"
                        } else if (milestonePerc < 0 || milestonePerc > 100) {
                            errorText = "Milestone percentage must be between 0 and 100"
                        } else {
                            viewModel.updateSavingsGoal(
                                editGoal.copy(
                                    title = title.trim(),
                                    targetAmount = targetVal,
                                    currentSaved = currentVal,
                                    milestoneRatio = milestonePerc / 100f
                                )
                            )
                            showEditGoalDialog = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SpotifyGreen, contentColor = Color.Black),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Text("Save Changes", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showEditGoalDialog = null },
                    colors = ButtonDefaults.textButtonColors(contentColor = TextSecondary)
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    // 3. Quick Update Saved Progress Dialog
    val quickUpdateGoal = selectedGoalForQuickUpdate
    if (quickUpdateGoal != null) {
        var addAmountText by remember { mutableStateOf("") }
        var errorText by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { selectedGoalForQuickUpdate = null },
            containerColor = DarkSurface,
            title = {
                Text(
                    text = "Update Savings: ${quickUpdateGoal.title}",
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Currently Saved: ${currencySymbol}${String.format("%,.2f", quickUpdateGoal.currentSaved)} / ${currencySymbol}${String.format("%,.0f", quickUpdateGoal.targetAmount)}",
                        color = TextSecondary,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )

                    // Quick buttons
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        listOf(50.0, 100.0, 500.0).forEach { amount ->
                            Button(
                                onClick = {
                                    viewModel.updateSavingsGoalProgress(quickUpdateGoal.id, amount)
                                    selectedGoalForQuickUpdate = null
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = DarkSurfaceLight),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("+${currencySymbol}${amount.toInt()}", color = SpotifyGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        listOf(-50.0, -100.0, -500.0).forEach { amount ->
                            Button(
                                onClick = {
                                    viewModel.updateSavingsGoalProgress(quickUpdateGoal.id, amount)
                                    selectedGoalForQuickUpdate = null
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = DarkSurfaceLight),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("-${currencySymbol}${Math.abs(amount).toInt()}", color = ColorOverBudget, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Divider with Text or
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        HorizontalDivider(modifier = Modifier.weight(1f), color = NeutralGray)
                        Text("OR ENTER CUSTOM AMOUNT", color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        HorizontalDivider(modifier = Modifier.weight(1f), color = NeutralGray)
                    }

                    OutlinedTextField(
                        value = addAmountText,
                        onValueChange = { addAmountText = it },
                        label = { Text("Custom Contribution (${currencySymbol})") },
                        placeholder = { Text("Use negative values to withdraw") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = SpotifyGreen,
                            focusedLabelColor = SpotifyGreen,
                            unfocusedBorderColor = NeutralGray,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (errorText != null) {
                        Text(
                            text = errorText!!,
                            color = ColorOverBudget,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val valInput = addAmountText.toDoubleOrNull()
                        if (valInput == null) {
                            errorText = "Please enter a valid amount"
                        } else {
                            viewModel.updateSavingsGoalProgress(quickUpdateGoal.id, valInput)
                            selectedGoalForQuickUpdate = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SpotifyGreen, contentColor = Color.Black),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Text("Apply", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { selectedGoalForQuickUpdate = null },
                    colors = ButtonDefaults.textButtonColors(contentColor = TextSecondary)
                ) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
fun SavingsGoalCard(
    goal: SavingsGoalEntity,
    onClickQuickUpdate: () -> Unit,
    onClickEdit: () -> Unit,
    modifier: Modifier = Modifier,
    currencySymbol: String = "$"
) {
    Card(
        modifier = modifier
            .width(280.dp)
            .height(290.dp)
            .border(1.dp, NeutralGray, RoundedCornerShape(16.dp))
            .clickable { onClickQuickUpdate() }
            .testTag("savings_goal_card_${goal.id}"),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Upper Header (Title and Edit icon)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = goal.title,
                        color = TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Saved ${currencySymbol}${String.format("%,.0f", goal.currentSaved)} of ${currencySymbol}${String.format("%,.0f", goal.targetAmount)}",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Normal
                    )
                }

                IconButton(
                    onClick = { onClickEdit() },
                    modifier = Modifier.size(24.dp).testTag("edit_savings_goal_${goal.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit Goal",
                        tint = TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Circular Visual Progress Gauge (Central)
            SavingsGoalCircularProgress(
                current = goal.currentSaved,
                target = goal.targetAmount,
                milestoneRatio = goal.milestoneRatio,
                statusColorHex = "#1DB954",
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 12.dp)
            )

            // Dynamic Alert / Target Indicator Info Row
            val progressRatio = (goal.currentSaved / goal.targetAmount).toFloat()
            val reachedMilestone = progressRatio >= goal.milestoneRatio
            
            Surface(
                color = if (reachedMilestone) SpotifyGreen.copy(alpha = 0.15f) else DarkSurfaceLight,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (reachedMilestone) Icons.Default.CheckCircle else Icons.Default.Info,
                            contentDescription = "Status",
                            tint = if (reachedMilestone) SpotifyGreen else AccentCyan,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (reachedMilestone) "Milestone Active!" else "Target Pending",
                            color = if (reachedMilestone) SpotifyGreen else TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        text = "${(goal.milestoneRatio * 100).toInt()}% Target",
                        color = AccentCyan,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun SavingsGoalCircularProgress(
    current: Double,
    target: Double,
    milestoneRatio: Float,
    statusColorHex: String = "#1DB954",
    modifier: Modifier = Modifier
) {
    val progress = if (target > 0) (current / target).toFloat().coerceIn(0f, 2f) else 0f
    
    // Animate the actual sweep values for high visual polish
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(900)
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
    ) {
        androidx.compose.foundation.Canvas(
            modifier = Modifier
                .size(130.dp)
                .testTag("savings_circular_progress_canvas")
        ) {
            val strokeWidthPx = 8.dp.toPx()
            val center = Offset(size.width / 2, size.height / 2)
            val radius = (size.minDimension - strokeWidthPx) / 2

            // 1. Arc background track
            drawCircle(
                color = DarkSurfaceLight,
                radius = radius,
                center = center,
                style = Stroke(width = strokeWidthPx)
            )

            // 2. Arc filled progress track
            drawArc(
                color = Color(android.graphics.Color.parseColor(statusColorHex)),
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress.coerceAtMost(1f),
                useCenter = false,
                style = Stroke(width = strokeWidthPx, cap = StrokeCap.Round)
            )

            // 3. Milestone Target tick and glowing circle indicator
            val targetAngle = -90f + 360f * milestoneRatio
            val angleRad = Math.toRadians(targetAngle.toDouble())
            
            val markerX = (center.x + radius * Math.cos(angleRad)).toFloat()
            val markerY = (center.y + radius * Math.sin(angleRad)).toFloat()

            // Draw crossing tick line
            val tickLen = 6.dp.toPx()
            val innerTickX = (center.x + (radius - tickLen) * Math.cos(angleRad)).toFloat()
            val innerTickY = (center.y + (radius - tickLen) * Math.sin(angleRad)).toFloat()
            val outerTickX = (center.x + (radius + tickLen) * Math.cos(angleRad)).toFloat()
            val outerTickY = (center.y + (radius + tickLen) * Math.sin(angleRad)).toFloat()

            drawLine(
                color = AccentCyan,
                start = Offset(innerTickX, innerTickY),
                end = Offset(outerTickX, outerTickY),
                strokeWidth = 2.5.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Draw small visual core point
            drawCircle(
                color = Color.White,
                radius = 3.dp.toPx(),
                center = Offset(markerX, markerY)
            )
        }

        // Percentage Details
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "${(progress * 100).toInt()}%",
                color = TextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Black
            )
            Text(
                text = "achieved",
                color = TextMuted,
                fontSize = 10.sp,
                fontWeight = FontWeight.Normal
            )
        }
    }
}
