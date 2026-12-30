package com.example.ui.shop

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AccessoryKind
import com.example.data.CatSkin
import com.example.data.GameCatalog
import com.example.data.GameProfile
import com.example.ui.common.RefDrawableImage
import com.example.ui.theme.CoinGold
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.HudPillBackground
import com.example.ui.theme.MetroEmerald
import com.example.ui.theme.MetroOrange
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.PowerCyan
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateInk
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceElevated
import java.io.File

/**
 * Interactive Character Studio docked at the bottom so the upper half remains a live
 * drag-to-spin 3D turntable showcasing your cat runner, accessories, and custom photo badge!
 */
@Composable
fun CharacterStudioOverlay(
    profile: GameProfile,
    onSelectOrBuySkin: (CatSkin) -> Unit,
    onCustomFur: (Int) -> Unit,
    onCustomOutfit: (Int) -> Unit,
    onCustomAccessory: (AccessoryKind) -> Unit,
    onImportPhoto: (Uri) -> Unit,
    onClearPhoto: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler { onClose() }

    var selectedTab by remember { mutableIntStateOf(0) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onImportPhoto(uri)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Top Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .background(HudPillBackground, CircleShape)
                    .testTag("studio_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.action_back),
                    tint = CrispWhite
                )
            }

            Surface(color = HudPillBackground, shape = RoundedCornerShape(50)) {
                Text(
                    text = stringResource(R.string.label_garage_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = CrispWhite,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }

            Surface(
                color = HudPillBackground,
                shape = RoundedCornerShape(50),
                modifier = Modifier.border(1.dp, CoinGold.copy(alpha = 0.5f), RoundedCornerShape(50))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = CoinGold, modifier = Modifier.size(18.dp))
                    Text("${profile.totalCoins}", style = MaterialTheme.typography.labelLarge, color = CrispWhite)
                }
            }
        }

        // Subtle drag-to-spin hint floating right above drawer
        Surface(
            color = HudPillBackground,
            shape = RoundedCornerShape(50),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 336.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Rounded.TouchApp, contentDescription = null, tint = PowerCyan, modifier = Modifier.size(16.dp))
                Text(stringResource(R.string.label_spin_hint), style = MaterialTheme.typography.labelSmall, color = CrispWhite)
            }
        }

        // Bottom Studio Drawer Sheet
        Surface(
            color = SlateSurface.copy(alpha = 0.96f),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(326.dp)
                .align(Alignment.BottomCenter)
                .border(1.5.dp, SlateBorder, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = Color.Transparent,
                    contentColor = PowerCyan
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text(stringResource(R.string.tab_skins), style = MaterialTheme.typography.labelLarge) },
                        modifier = Modifier.testTag("studio_tab_skins")
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text(stringResource(R.string.tab_custom), style = MaterialTheme.typography.labelLarge) },
                        modifier = Modifier.testTag("studio_tab_custom")
                    )
                }

                if (selectedTab == 0) {
                    SkinsTab(
                        profile = profile,
                        onSelectOrBuySkin = onSelectOrBuySkin
                    )
                } else {
                    CustomTab(
                        profile = profile,
                        onCustomFur = onCustomFur,
                        onCustomOutfit = onCustomOutfit,
                        onCustomAccessory = onCustomAccessory,
                        onPickPhoto = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onClearPhoto = onClearPhoto
                    )
                }
            }
        }
    }
}

@Composable
private fun SkinsTab(
    profile: GameProfile,
    onSelectOrBuySkin: (CatSkin) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(GameCatalog.skins) { skin ->
            val unlocked = skin.id in profile.unlockedSkinIds
            val selected = skin.id == profile.selectedSkinId
            val displayFur = if (skin.isCustom) profile.customConfig.furColor else skin.furColor
            val displayOutfit = if (skin.isCustom) profile.customConfig.outfitColor else skin.outfitColor
            val canAfford = profile.totalCoins >= skin.price

            Surface(
                color = if (selected) SlateSurfaceElevated else SlateInk.copy(alpha = 0.7f),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .width(156.dp)
                    .border(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) PowerCyan else SlateBorder,
                        shape = RoundedCornerShape(20.dp)
                    )
                    .testTag("skin_card_${skin.id}")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Preview portrait for new characters or color orb matching the 3D cat
                    Box(
                        modifier = Modifier
                            .size(62.dp)
                            .clip(CircleShape)
                            .background(Color(displayFur))
                            .border(4.dp, Color(displayOutfit), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (skin.previewDrawable != null) {
                            RefDrawableImage(
                                resName = skin.previewDrawable,
                                contentDescription = skin.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        if (!unlocked) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(SlateInk.copy(alpha = 0.45f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Lock, contentDescription = null, tint = CrispWhite, modifier = Modifier.size(22.dp))
                            }
                        } else if (selected && skin.previewDrawable == null) {
                            Icon(Icons.Rounded.Check, contentDescription = null, tint = CrispWhite, modifier = Modifier.size(24.dp))
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    Text(skin.name, style = MaterialTheme.typography.titleMedium, color = CrispWhite, maxLines = 1)
                    Text(skin.tagline, style = MaterialTheme.typography.labelSmall, color = MutedSilver, maxLines = 2)

                    Spacer(Modifier.height(12.dp))

                    Button(
                        onClick = { onSelectOrBuySkin(skin) },
                        enabled = unlocked || canAfford,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = when {
                                selected -> MetroEmerald
                                unlocked -> PowerCyan
                                else -> MetroOrange
                            }
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text(
                            text = when {
                                selected -> stringResource(R.string.action_equipped)
                                unlocked -> stringResource(R.string.action_select)
                                else -> "${skin.price} ¢"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = if (!selected && unlocked) SlateInk else CrispWhite
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomTab(
    profile: GameProfile,
    onCustomFur: (Int) -> Unit,
    onCustomOutfit: (Int) -> Unit,
    onCustomAccessory: (AccessoryKind) -> Unit,
    onPickPhoto: () -> Unit,
    onClearPhoto: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Fur color swatches
        SwatchRow(
            title = stringResource(R.string.label_custom_fur),
            swatches = GameCatalog.furSwatches,
            selectedColor = profile.customConfig.furColor,
            onSelect = onCustomFur
        )

        // Outfit color swatches
        SwatchRow(
            title = stringResource(R.string.label_custom_outfit),
            swatches = GameCatalog.outfitSwatches,
            selectedColor = profile.customConfig.outfitColor,
            onSelect = onCustomOutfit
        )

        // Accessories
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.label_custom_accessory), style = MaterialTheme.typography.labelLarge, color = CrispWhite)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AccessoryKind.values()) { acc ->
                    val selected = profile.customConfig.accessory == acc
                    FilterChip(
                        selected = selected,
                        onClick = { onCustomAccessory(acc) },
                        label = { Text(acc.label, style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PowerCyan,
                            selectedLabelColor = SlateInk
                        ),
                        modifier = Modifier.height(48.dp)
                    )
                }
            }
        }

        // Photo Picker section — imports directly onto Cat's Chest Badge & Track Billboards!
        Surface(
            color = SlateSurfaceElevated,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val photoPath = profile.customConfig.photoUri
                    if (!photoPath.isNullOrBlank() && File(photoPath).exists()) {
                        AsyncImage(
                            model = File(photoPath),
                            contentDescription = stringResource(R.string.label_custom_photo),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.5.dp, PowerCyan, RoundedCornerShape(12.dp))
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.label_custom_photo), style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                        Text(stringResource(R.string.label_custom_photo_hint), style = MaterialTheme.typography.labelSmall, color = MutedSilver)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onPickPhoto,
                        colors = ButtonDefaults.buttonColors(containerColor = MetroOrange),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("import_photo_button")
                    ) {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.action_import_photo), style = MaterialTheme.typography.labelLarge)
                    }
                    if (!profile.customConfig.photoUri.isNullOrBlank()) {
                        OutlinedButton(
                            onClick = onClearPhoto,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("clear_photo_button")
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.action_clear_photo), tint = CrispWhite)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SwatchRow(
    title: String,
    swatches: List<Int>,
    selectedColor: Int,
    onSelect: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge, color = CrispWhite)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(swatches) { argb ->
                val selected = argb == selectedColor
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { onSelect(argb) }
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (selected) 38.dp else 32.dp)
                            .clip(CircleShape)
                            .background(Color(argb))
                            .border(
                                width = if (selected) 3.dp else 1.dp,
                                color = if (selected) CoinGold else CrispWhite.copy(alpha = 0.4f),
                                shape = CircleShape
                            )
                    )
                }
            }
        }
    }
}
