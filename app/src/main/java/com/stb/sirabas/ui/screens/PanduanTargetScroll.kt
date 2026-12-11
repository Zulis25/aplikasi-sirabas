
package com.stb.sirabas.ui.screens

import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier


@Composable
internal fun Modifier.panduanTargetScroll(
    id: String
): Modifier {

    val targetAktif = LocalPanduanTargetAktif.current

    val requester = remember(id) {
        BringIntoViewRequester()
    }

    LaunchedEffect(targetAktif.value, id) {

        if (targetAktif.value == id) {

            requester.bringIntoView()
        }
    }

    return this
        .bringIntoViewRequester(requester)
        .panduanTarget(id)
}
