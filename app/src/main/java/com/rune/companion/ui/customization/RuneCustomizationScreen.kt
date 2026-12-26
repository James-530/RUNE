package com.rune.companion.ui.customization

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.rune.companion.R
import com.rune.companion.achievements.AchievementCatalog
import com.rune.companion.behavior.RuneBehaviorSnapshot
import com.rune.companion.customization.CosmeticItemUiState
import com.rune.companion.customization.CosmeticSlot
import com.rune.companion.customization.CustomizationController
import com.rune.companion.customization.CustomizationUiState
import com.rune.companion.customization.EquippedCosmetics
import com.rune.companion.customization.UnlockRule
import com.rune.companion.ui.character.RuneCharacterAssets
import com.rune.companion.ui.character.RuneCharacterStage
import com.rune.companion.ui.character.rememberRuneBehaviorController
import com.rune.companion.ui.character.rememberRuneBehaviorState
import com.rune.companion.ui.character.rememberRuneCharacterAssets
import com.rune.companion.ui.theme.RuneAbyss
import com.rune.companion.ui.theme.RuneCyan
import com.rune.companion.ui.theme.RuneSilver
import com.rune.companion.ui.theme.RuneSurface
import com.rune.companion.ui.theme.RuneViolet

@Composable
fun RuneCustomizationScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by CustomizationController.uiState.collectAsState()
    var screenState by remember {
        mutableStateOf(CustomizationScreenLogic.initialState(uiState.equipped))
    }
    val currentScreenState by rememberUpdatedState(screenState)
    val availableItemIds = remember(context) {
        CustomizationArtwork.availableItemIds(context)
    }

    val characterAssets = rememberRuneCharacterAssets()
    val behaviorController = rememberRuneBehaviorController()
    val behaviorState by rememberRuneBehaviorState(behaviorController)
    val onConsumeGreeting: (Boolean) -> Unit = { eligible ->
        behaviorController?.consumePendingGreeting(eligible)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                CustomizationController.refresh(context)
                screenState = CustomizationScreenLogic.syncSaved(
                    state = currentScreenState,
                    savedEquipped = CustomizationController.uiState.value.equipped,
                )
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(Unit) {
        CustomizationController.refresh(context)
        screenState = CustomizationScreenLogic.initialState(
            savedEquipped = CustomizationController.uiState.value.equipped,
        )
    }

    val onSelectSlot: (CosmeticSlot) -> Unit = { slot ->
        screenState = CustomizationScreenLogic.selectSlot(screenState, slot)
    }
    val onSelectItem: (CosmeticItemUiState) -> Unit = { item ->
        screenState = CustomizationScreenLogic.selectItem(
            state = screenState,
            item = item,
            availableItemIds = availableItemIds,
        )
    }
    val onEquip: () -> Unit = {
        val slot = screenState.selectedSlot
        val itemId = screenState.previewEquipped.idFor(slot)
        val result = CustomizationController.equip(
            context = context,
            slot = slot,
            itemId = itemId,
            onBehaviorEvent = { behaviorEvent ->
                behaviorController?.publishEvent(behaviorEvent) ?: false
            },
        )
        screenState = CustomizationScreenLogic.onEquipResult(
            state = screenState,
            savedEquipped = CustomizationController.uiState.value.equipped,
            result = result,
        )
    }
    val onUnequip: () -> Unit = {
        val slot = screenState.selectedSlot
        val result = CustomizationController.unequip(
            context = context,
            slot = slot,
            onBehaviorEvent = { behaviorEvent ->
                behaviorController?.publishEvent(behaviorEvent) ?: false
            },
        )
        screenState = CustomizationScreenLogic.onUnequipResult(
            state = screenState,
            savedEquipped = CustomizationController.uiState.value.equipped,
            result = result,
        )
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val compact = maxWidth < 720.dp
        val previewHeight = if (compact) 320.dp else 420.dp
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)
                .padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.customization_title),
                style = MaterialTheme.typography.headlineMedium,
                color = RuneCyan,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.customization_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = RuneSilver.copy(alpha = 0.72f),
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
            Spacer(Modifier.height(12.dp))
            Column(
                modifier = Modifier
                    .widthIn(max = 960.dp)
                    .fillMaxWidth(),
            ) {
                TextButton(
                    onClick = onBack,
                    modifier = Modifier
                        .align(Alignment.Start)
                        .heightIn(min = 48.dp),
                    colors = ButtonDefaults.textButtonColors(contentColor = RuneCyan),
                ) {
                    Text(
                        text = stringResource(R.string.customization_back),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Spacer(Modifier.height(4.dp))
                if (!uiState.loaded) {
                    Text(
                        text = stringResource(R.string.customization_loading),
                        style = MaterialTheme.typography.bodyMedium,
                        color = RuneSilver.copy(alpha = 0.78f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                    )
                } else if (compact) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        CustomizationPreviewCard(
                            characterAssets = characterAssets,
                            equippedCosmetics = screenState.previewEquipped,
                            previewHeight = previewHeight,
                            behaviorState = behaviorState,
                            onConsumeGreeting = onConsumeGreeting,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        CustomizationControls(
                            uiState = uiState,
                            screenState = screenState,
                            availableItemIds = availableItemIds,
                            onSelectSlot = onSelectSlot,
                            onSelectItem = onSelectItem,
                            onEquip = onEquip,
                            onUnequip = onUnequip,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        CustomizationPreviewCard(
                            characterAssets = characterAssets,
                            equippedCosmetics = screenState.previewEquipped,
                            previewHeight = previewHeight,
                            behaviorState = behaviorState,
                            onConsumeGreeting = onConsumeGreeting,
                            modifier = Modifier.weight(0.42f),
                        )
                        CustomizationControls(
                            uiState = uiState,
                            screenState = screenState,
                            availableItemIds = availableItemIds,
                            onSelectSlot = onSelectSlot,
                            onSelectItem = onSelectItem,
                            onEquip = onEquip,
                            onUnequip = onUnequip,
                            modifier = Modifier.weight(0.58f),
                        )
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun CustomizationPreviewCard(
    characterAssets: RuneCharacterAssets,
    equippedCosmetics: EquippedCosmetics,
    previewHeight: Dp,
    behaviorState: RuneBehaviorSnapshot = RuneBehaviorSnapshot(),
    onConsumeGreeting: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = RuneSurface.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, RuneCyan.copy(alpha = 0.45f)),
        tonalElevation = 0.dp,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(R.string.customization_preview_title),
                style = MaterialTheme.typography.titleMedium,
                color = RuneSilver,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(previewHeight),
                contentAlignment = Alignment.Center,
            ) {
                if (characterAssets.hasCharacter) {
                    RuneCharacterStage(
                        body = characterAssets.body,
                        renderMode = characterAssets.mode,
                        modifier = Modifier.fillMaxSize(),
                        idleFrames = characterAssets.idleFrames,
                        equippedCosmetics = equippedCosmetics,
                        behaviorState = behaviorState,
                        onConsumeGreeting = onConsumeGreeting,
                    )
                } else {
                    Text(
                        text = stringResource(R.string.customization_preview_unavailable),
                        style = MaterialTheme.typography.bodyMedium,
                        color = RuneSilver.copy(alpha = 0.76f),
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun CustomizationControls(
    uiState: CustomizationUiState,
    screenState: CustomizationScreenState,
    availableItemIds: Set<String>,
    onSelectSlot: (CosmeticSlot) -> Unit,
    onSelectItem: (CosmeticItemUiState) -> Unit,
    onEquip: () -> Unit,
    onUnequip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val visibleItems = CustomizationScreenLogic.visibleItems(
        items = uiState.items,
        availableItemIds = availableItemIds,
    )
    val categoryItems = visibleItems.filter {
        it.item.slot == screenState.selectedSlot
    }
    val canEquip = CustomizationScreenLogic.canEquip(
        state = screenState,
        uiState = uiState,
        availableItemIds = availableItemIds,
    )
    val canUnequip = CustomizationScreenLogic.canUnequip(
        state = screenState,
        savedEquipped = uiState.equipped,
    )

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CosmeticSlot.entries.forEach { slot ->
                CategorySelector(
                    slot = slot,
                    isSelected = slot == screenState.selectedSlot,
                    onClick = { onSelectSlot(slot) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Text(
            text = stringResource(R.string.customization_artwork_note),
            style = MaterialTheme.typography.bodySmall,
            color = RuneSilver.copy(alpha = 0.68f),
        )
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            categoryItems.forEach { item ->
                val status = CustomizationScreenLogic.statusFor(
                    item = item,
                    savedEquipped = uiState.equipped,
                )
                val previewing = CustomizationScreenLogic.isPreviewSelected(
                    item = item,
                    state = screenState,
                )
                CosmeticItemCard(
                    item = item,
                    status = status,
                    previewing = previewing && status != CustomizationItemStatus.EQUIPPED,
                    canSelect = CustomizationScreenLogic.canPreview(
                        item = item,
                        availableItemIds = availableItemIds,
                    ),
                    onClick = { onSelectItem(item) },
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Button(
                onClick = onEquip,
                enabled = canEquip,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = RuneCyan,
                    contentColor = RuneAbyss,
                ),
            ) {
                Text(
                    text = stringResource(R.string.customization_equip),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            OutlinedButton(
                onClick = onUnequip,
                enabled = canUnequip,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp),
                border = BorderStroke(
                    1.dp,
                    RuneCyan.copy(alpha = if (canUnequip) 0.7f else 0.28f),
                ),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = RuneCyan),
            ) {
                Text(
                    text = stringResource(R.string.customization_unequip),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
        if (!canEquip) {
            Text(
                text = stringResource(R.string.customization_unavailable_selection),
                style = MaterialTheme.typography.bodySmall,
                color = RuneSilver.copy(alpha = 0.78f),
            )
        } else if (!canUnequip) {
            Text(
                text = stringResource(R.string.customization_default_slot_hint),
                style = MaterialTheme.typography.bodySmall,
                color = RuneSilver.copy(alpha = 0.72f),
            )
        }
        screenState.notice?.let { notice ->
            Text(
                text = noticeText(notice),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = RuneCyan,
                modifier = Modifier.semantics {
                    liveRegion = LiveRegionMode.Polite
                },
            )
        }
    }
}

@Composable
private fun CategorySelector(
    slot: CosmeticSlot,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val borderColor = if (isSelected) {
        RuneCyan.copy(alpha = 0.8f)
    } else {
        RuneViolet.copy(alpha = 0.45f)
    }
    Surface(
        onClick = onClick,
        modifier = modifier
            .heightIn(min = 48.dp)
            .semantics { selected = isSelected },
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) {
            RuneCyan.copy(alpha = 0.18f)
        } else {
            RuneSurface.copy(alpha = 0.85f)
        },
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 0.dp,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(categoryLabelRes(slot)),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (isSelected) RuneCyan else RuneSilver,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun CosmeticItemCard(
    item: CosmeticItemUiState,
    status: CustomizationItemStatus,
    previewing: Boolean,
    canSelect: Boolean,
    onClick: () -> Unit,
) {
    val borderColor = when {
        previewing || status == CustomizationItemStatus.EQUIPPED ->
            RuneCyan.copy(alpha = 0.75f)
        status == CustomizationItemStatus.LOCKED -> RuneViolet.copy(alpha = 0.3f)
        else -> RuneViolet.copy(alpha = 0.45f)
    }
    val statusColor = when (status) {
        CustomizationItemStatus.EQUIPPED -> RuneCyan
        CustomizationItemStatus.UNLOCKED -> RuneSilver
        CustomizationItemStatus.LOCKED -> RuneSilver.copy(alpha = 0.68f)
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(enabled = canSelect, onClick = onClick)
            .semantics(mergeDescendants = true) {},
        shape = RoundedCornerShape(18.dp),
        color = RuneSurface.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 0.dp,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = item.item.name,
                style = MaterialTheme.typography.titleMedium,
                color = RuneSilver,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(statusLabelRes(status)),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = statusColor,
            )
            if (previewing) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.customization_previewing),
                    style = MaterialTheme.typography.bodySmall,
                    color = RuneCyan,
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = item.item.description,
                style = MaterialTheme.typography.bodyMedium,
                color = RuneSilver.copy(alpha = 0.84f),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(
                    R.string.customization_requirement_format,
                    unlockRequirementText(item.item.unlockRule),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = RuneSilver.copy(alpha = 0.76f),
            )
        }
    }
}

@Composable
private fun unlockRequirementText(rule: UnlockRule): String = when (rule) {
    UnlockRule.Always -> stringResource(R.string.customization_requirement_available)
    is UnlockRule.BondLevel -> stringResource(
        R.string.customization_requirement_bond_level,
        rule.level,
    )
    is UnlockRule.PlayerLevel -> stringResource(
        R.string.customization_requirement_player_level,
        rule.level,
    )
    is UnlockRule.Achievement -> {
        val title = achievementTitle(rule.achievementId)
        if (title != null) {
            stringResource(R.string.customization_requirement_achievement, title)
        } else {
            stringResource(R.string.customization_requirement_unknown_achievement)
        }
    }
}

@Composable
private fun achievementTitle(id: String): String? = when (id) {
    AchievementCatalog.FIRST_STEPS_ID -> stringResource(R.string.achievement_first_steps_title)
    AchievementCatalog.DEDICATED_ID -> stringResource(R.string.achievement_dedicated_title)
    AchievementCatalog.RISING_STAR_ID -> stringResource(R.string.achievement_rising_star_title)
    AchievementCatalog.QUEST_MASTER_ID -> stringResource(R.string.achievement_quest_master_title)
    AchievementCatalog.CONSISTENT_ID -> stringResource(R.string.achievement_consistent_title)
    else -> null
}

@Composable
private fun noticeText(notice: CustomizationNotice): String = stringResource(
    when (notice) {
        CustomizationNotice.LOCKED -> R.string.customization_error_locked
        CustomizationNotice.SAVE_FAILED -> R.string.customization_error_save_failed
        CustomizationNotice.EQUIP_FAILED -> R.string.customization_error_equip_failed
    },
)

@StringRes
private fun categoryLabelRes(slot: CosmeticSlot): Int = when (slot) {
    CosmeticSlot.OUTFIT -> R.string.customization_category_outfits
    CosmeticSlot.HEAD_ACCESSORY -> R.string.customization_category_head
    CosmeticSlot.EFFECT -> R.string.customization_category_effects
}

@StringRes
private fun statusLabelRes(status: CustomizationItemStatus): Int = when (status) {
    CustomizationItemStatus.EQUIPPED -> R.string.customization_status_equipped
    CustomizationItemStatus.UNLOCKED -> R.string.customization_status_unlocked
    CustomizationItemStatus.LOCKED -> R.string.customization_status_locked
}
