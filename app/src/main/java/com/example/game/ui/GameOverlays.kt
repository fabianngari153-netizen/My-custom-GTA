package com.example.game.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.model.HudSnapshot
import com.example.game.model.OverlayOutcome
import com.example.ui.theme.AlertRed
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.ElectricTurquoise
import com.example.ui.theme.IvoryLight
import com.example.ui.theme.MistLavender
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonCoral
import com.example.ui.theme.PalmEmerald
import com.example.ui.theme.SunsetAmber
import com.example.ui.theme.TwilightDeep
import com.example.ui.theme.TwilightNight

@Composable
fun OutcomeOverlay(
    hud: HudSnapshot,
    onResume: () -> Unit,
    onRespawn: () -> Unit,
    onOpenGarage: () -> Unit,
    onReturnMenu: () -> Unit,
    onOpenJobs: () -> Unit
) {
    val accent = when (hud.overlay) {
        OverlayOutcome.JOB_COMPLETE -> PalmEmerald
        OverlayOutcome.BUSTED, OverlayOutcome.WRECKED, OverlayOutcome.JOB_FAILED -> AlertRed
        else -> ElectricTurquoise
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TwilightNight.copy(alpha = 0.78f)),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = TwilightDeep,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 380.dp)
                .padding(horizontal = 24.dp)
                .border(2.dp, accent.copy(alpha = 0.85f), RoundedCornerShape(24.dp))
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (hud.overlay == OverlayOutcome.PAUSED) "PAUSED" else hud.overlayTitle,
                    color = accent,
                    fontFamily = DisplayFontFamily,
                    fontSize = 30.sp,
                    letterSpacing = 1.5.sp,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = if (hud.overlay == OverlayOutcome.PAUSED) {
                        "${hud.districtName} • ${hud.timeOfDayLabel}"
                    } else {
                        hud.overlaySubtitle
                    },
                    color = MistLavender,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )

                if (hud.overlayReward != 0) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = TwilightNight,
                        modifier = Modifier.border(
                            1.dp,
                            if (hud.overlayReward > 0) SunsetAmber else AlertRed,
                            RoundedCornerShape(12.dp)
                        )
                    ) {
                        Text(
                            text = if (hud.overlayReward > 0) {
                                "+$${formatCash(hud.overlayReward)}"
                            } else {
                                "-$${formatCash(-hud.overlayReward)} FINE"
                            },
                            color = if (hud.overlayReward > 0) SunsetAmber else AlertRed,
                            fontFamily = DisplayFontFamily,
                            fontSize = 20.sp,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                } else {
                    Text(
                        text = "BANK $${formatCash(hud.cash)}",
                        color = SunsetAmber,
                        fontFamily = MonoFontFamily,
                        fontSize = 12.sp
                    )
                }

                Spacer(Modifier.height(4.dp))

                if (hud.overlay == OverlayOutcome.PAUSED) {
                    Button(
                        onClick = onResume,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCoral, contentColor = IvoryLight),
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("overlay_resume_button")
                    ) {
                        Text(stringResource(R.string.resume), fontFamily = DisplayFontFamily, fontSize = 16.sp)
                    }
                } else {
                    Button(
                        onClick = onRespawn,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = TwilightNight),
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("overlay_respawn_button")
                    ) {
                        Text(
                            text = when (hud.overlay) {
                                OverlayOutcome.JOB_COMPLETE -> "FREE ROAM"
                                OverlayOutcome.JOB_FAILED -> "RETRY JOB"
                                else -> stringResource(R.string.respawn)
                            },
                            fontFamily = DisplayFontFamily,
                            fontSize = 16.sp
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onOpenJobs,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TwilightNight,
                            contentColor = ElectricTurquoise
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .border(1.dp, ElectricTurquoise.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                    ) {
                        Text(stringResource(R.string.contracts_label), fontFamily = DisplayFontFamily, fontSize = 12.sp)
                    }
                    Button(
                        onClick = onOpenGarage,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TwilightNight,
                            contentColor = SunsetAmber
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .border(1.dp, SunsetAmber.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                    ) {
                        Text(stringResource(R.string.garage_label), fontFamily = DisplayFontFamily, fontSize = 12.sp)
                    }
                }

                Button(
                    onClick = onReturnMenu,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ColorTransparent,
                        contentColor = MistLavender
                    ),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("overlay_menu_button")
                ) {
                    Text(stringResource(R.string.home), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

private val ColorTransparent = androidx.compose.ui.graphics.Color.Transparent
