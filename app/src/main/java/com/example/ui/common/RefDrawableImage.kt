package com.example.ui.common

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import com.example.R

fun resolveRefDrawableId(resName: String?): Int {
    return when (resName) {
        "ic_ref_jetpack_red" -> R.drawable.ic_ref_jetpack_red
        "ic_ref_jetpack_lime" -> R.drawable.ic_ref_jetpack_lime
        "ic_ref_board_stripe" -> R.drawable.ic_ref_board_stripe
        "ic_ref_headstart" -> R.drawable.ic_ref_headstart
        "ic_ref_coin_bag" -> R.drawable.ic_ref_coin_bag
        "ic_ref_mystery_box" -> R.drawable.ic_ref_mystery_box
        "ic_ref_star_key" -> R.drawable.ic_ref_star_key
        "ic_ref_inspector" -> R.drawable.ic_ref_inspector
        "ic_ref_char_bug" -> R.drawable.ic_ref_char_bug
        "ic_ref_char_skater" -> R.drawable.ic_ref_char_skater
        "ic_ref_char_ninja" -> R.drawable.ic_ref_char_ninja
        "ic_ref_char_graffiti" -> R.drawable.ic_ref_char_graffiti
        "ic_ref_char_street" -> R.drawable.ic_ref_char_street
        "ic_ref_char_hoodie" -> R.drawable.ic_ref_char_hoodie
        "ic_ref_char_beanie" -> R.drawable.ic_ref_char_beanie
        "ic_ref_char_tank" -> R.drawable.ic_ref_char_tank
        "ic_ref_env_city" -> R.drawable.ic_ref_env_city
        "ic_ref_env_alley" -> R.drawable.ic_ref_env_alley
        else -> 0
    }
}

@Composable
fun RefDrawableImage(
    resName: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val ctx = LocalContext.current
    val resId = remember(resName, ctx) { resolveRefDrawableId(resName) }
    if (resId != 0) {
        Image(
            painter = painterResource(id = resId),
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    }
}
