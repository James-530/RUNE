package com.rune.companion.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.rune.companion.R
import com.rune.companion.quickball.QuickBallAction
import com.rune.companion.quickball.QuickBallItemsController
import com.rune.companion.quickball.QuickBallSlotRules
import com.rune.companion.ui.theme.RuneCyan
import com.rune.companion.ui.theme.RuneSilver
import com.rune.companion.ui.theme.RuneSurface
import com.rune.companion.ui.theme.RuneViolet

private data class SlotPickerTarget(
    val slotIndex: Int,
    val existingAction: QuickBallAction?,
    val isNewSlot: Boolean = false,
)

@Composable
fun RuneQuickBallItemsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val slots by QuickBallItemsController.slots.collectAsState()
    var pickerTarget by remember { mutableStateOf<SlotPickerTarget?>(null) }

    LaunchedEffect(context) {
        QuickBallItemsController.refresh(context)
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                QuickBallItemsController.refresh(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val visibleSlots = if (slots.isEmpty()) listOf(emptyList()) else slots
    val totalActions = QuickBallSlotRules.allAssigned(slots).size
    val canAddSlot = slots.size == 1 &&
        totalActions >= QuickBallSlotRules.SLOT_CAPACITY &&
        totalActions < QuickBallAction.wheelOrder.size

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)
                .padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.quick_ball_items_title),
                style = MaterialTheme.typography.headlineMedium,
                color = RuneCyan,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.quick_ball_items_description),
                style = MaterialTheme.typography.bodySmall,
                color = RuneSilver.copy(alpha = 0.76f),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(16.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.5f)
                    .height(2.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, RuneViolet, RuneCyan, Color.Transparent),
                        ),
                    ),
            )
            Spacer(Modifier.height(16.dp))
            Column(
                modifier = Modifier
                    .widthIn(max = 480.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TextButton(
                    onClick = onBack,
                    modifier = Modifier
                        .align(Alignment.Start)
                        .heightIn(min = 48.dp),
                    colors = ButtonDefaults.textButtonColors(contentColor = RuneCyan),
                ) {
                    Text(
                        text = stringResource(R.string.quick_ball_items_back),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Text(
                    text = stringResource(
                        R.string.quick_ball_items_summary,
                        totalActions,
                        slots.size,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = RuneSilver.copy(alpha = 0.8f),
                )
                visibleSlots.forEachIndexed { slotIndex, actions ->
                    QuickBallSlotCard(
                        slotIndex = slotIndex,
                        actions = actions,
                        onChange = { action ->
                            pickerTarget = SlotPickerTarget(
                                slotIndex = slotIndex,
                                existingAction = action,
                            )
                        },
                        onAdd = {
                            pickerTarget = SlotPickerTarget(
                                slotIndex = slotIndex,
                                existingAction = null,
                            )
                        },
                        onRemove = { action ->
                            QuickBallItemsController.removeAction(
                                context = context,
                                slotIndex = slotIndex,
                                action = action,
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (canAddSlot) {
                    TextButton(
                        onClick = {
                            pickerTarget = SlotPickerTarget(
                                slotIndex = slots.size,
                                existingAction = null,
                                isNewSlot = true,
                            )
                        },
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .heightIn(min = 48.dp),
                        colors = ButtonDefaults.textButtonColors(contentColor = RuneCyan),
                    ) {
                        Text(
                            text = stringResource(R.string.quick_ball_slot_add, slots.size + 1),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.quick_ball_items_accessibility_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = RuneSilver.copy(alpha = 0.72f),
                )
            }
        }
    }

    pickerTarget?.let { target ->
        QuickBallActionPickerDialog(
            slots = slots,
            target = target,
            onSelect = { action ->
                QuickBallItemsController.placeAction(
                    context = context,
                    slotIndex = target.slotIndex,
                    targetAction = target.existingAction,
                    newAction = action,
                )
            },
            onDismiss = { pickerTarget = null },
        )
    }
}

@Composable
private fun QuickBallSlotCard(
    slotIndex: Int,
    actions: List<QuickBallAction>,
    onChange: (QuickBallAction) -> Unit,
    onAdd: () -> Unit,
    onRemove: (QuickBallAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = RuneSurface.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, RuneViolet.copy(alpha = 0.45f)),
        tonalElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.quick_ball_slot_number, slotIndex + 1),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = RuneCyan,
                    modifier = Modifier.semantics { heading() },
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = stringResource(
                        R.string.quick_ball_slot_count,
                        actions.size,
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = RuneSilver.copy(alpha = 0.7f),
                )
            }
            if (actions.isEmpty()) {
                Text(
                    text = stringResource(R.string.quick_ball_slot_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = RuneSilver.copy(alpha = 0.66f),
                    modifier = Modifier.padding(vertical = 6.dp),
                )
            }
            for (action in actions) {
                QuickBallSlotActionRow(
                    action = action,
                    onChange = { onChange(action) },
                    onRemove = { onRemove(action) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (actions.size < QuickBallSlotRules.SLOT_CAPACITY) {
                TextButton(
                    onClick = onAdd,
                    modifier = Modifier.heightIn(min = 48.dp),
                    colors = ButtonDefaults.textButtonColors(contentColor = RuneCyan),
                ) {
                    Text(
                        text = stringResource(R.string.quick_ball_slot_add_action),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickBallSlotActionRow(
    action: QuickBallAction,
    onChange: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val actionLabel = stringResource(action.labelRes)
    val changeDescription = stringResource(R.string.quick_ball_slot_change_named, actionLabel)
    val removeDescription = stringResource(R.string.quick_ball_slot_remove_named, actionLabel)
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(action.iconRes),
            contentDescription = null,
            tint = RuneCyan,
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = actionLabel,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = RuneSilver,
            modifier = Modifier.weight(1f),
        )
        TextButton(
            onClick = onChange,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .semantics { contentDescription = changeDescription },
            colors = ButtonDefaults.textButtonColors(contentColor = RuneCyan),
        ) {
            Text(
                text = stringResource(R.string.quick_ball_slot_change),
                style = MaterialTheme.typography.labelSmall,
            )
        }
        TextButton(
            onClick = onRemove,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .semantics { contentDescription = removeDescription },
            colors = ButtonDefaults.textButtonColors(contentColor = RuneSilver),
        ) {
            Text(
                text = stringResource(R.string.quick_ball_slot_remove),
                style = MaterialTheme.typography.labelSmall,
            )
        }
    }
}

@Composable
private fun QuickBallActionPickerDialog(
    slots: List<List<QuickBallAction>>,
    target: SlotPickerTarget,
    onSelect: (QuickBallAction) -> Unit,
    onDismiss: () -> Unit,
) {
    val titleRes = if (target.existingAction == null) {
        R.string.quick_ball_slot_picker_title_add
    } else {
        R.string.quick_ball_slot_picker_title_change
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RuneSurface,
        title = {
            Text(
                text = stringResource(titleRes, target.slotIndex + 1),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = RuneCyan,
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (target.existingAction != null) {
                    Text(
                        text = stringResource(R.string.quick_ball_slot_picker_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = RuneSilver.copy(alpha = 0.72f),
                        modifier = Modifier.padding(bottom = 4.dp),
                    )
                }
                for (action in QuickBallAction.wheelOrder) {
                    val assignedSlot = QuickBallSlotRules.slotIndexForAction(slots, action)
                    val isCurrent = action == target.existingAction
                    val disabledForNewSlot = target.isNewSlot && assignedSlot != null
                    val status = when {
                        isCurrent -> stringResource(R.string.quick_ball_slot_picker_current)
                        assignedSlot != null -> stringResource(
                            R.string.quick_ball_slot_picker_in_slot,
                            assignedSlot + 1,
                        )
                        else -> stringResource(R.string.quick_ball_slot_picker_available)
                    }
                    val enabled = !isCurrent && !disabledForNewSlot
                    TextButton(
                        onClick = {
                            onSelect(action)
                            onDismiss()
                        },
                        enabled = enabled,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = RuneSilver,
                            disabledContentColor = RuneSilver.copy(alpha = 0.42f),
                        ),
                    ) {
                        Icon(
                            painter = painterResource(action.iconRes),
                            contentDescription = null,
                            tint = if (enabled) RuneCyan else RuneSilver.copy(alpha = 0.42f),
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.Start,
                        ) {
                            Text(
                                text = stringResource(action.labelRes),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                text = status,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isCurrent) {
                                    RuneCyan
                                } else {
                                    RuneSilver.copy(alpha = 0.66f)
                                },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp),
                colors = ButtonDefaults.textButtonColors(contentColor = RuneCyan),
            ) {
                Text(
                    text = stringResource(R.string.quick_ball_slot_cancel),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
    )
}
