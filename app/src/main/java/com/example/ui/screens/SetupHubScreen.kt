package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.AppPreferences
import com.example.domain.ChannelConfig
import com.example.domain.ChassisType
import com.example.domain.ControlLayer
import com.example.domain.GamepadBinding
import com.example.domain.GamepadLiveState
import com.example.domain.GamepadType
import com.example.domain.MogKitVariant
import com.example.domain.TelemetrySession
import com.example.domain.UnitSystem
import com.example.domain.VehicleProfile
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.ui.theme.AmberBright
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.BorderSteel
import com.example.ui.theme.SurfaceArmored
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidCharcoal

@Composable
fun SetupHubScreen(
    vehicles: List<VehicleProfile>,
    activeVehicle: VehicleProfile?,
    sessions: List<TelemetrySession>,
    preferences: AppPreferences,
    activeLayer: ControlLayer,
    gamepadLive: GamepadLiveState,
    livePwmProvider: (ChannelConfig) -> Int,
    onSelectVehicle: (Long) -> Unit,
    onSaveVehicle: (VehicleProfile) -> Unit,
    onDeleteVehicle: (Long) -> Unit,
    onSaveChannel: (ChannelConfig, Boolean) -> Unit,
    onSelectLayer: (ControlLayer) -> Unit,
    onSelectGamepadType: (GamepadType) -> Unit,
    onSaveGamepadBinding: (GamepadBinding) -> Unit,
    onResetGamepadLayer: (ControlLayer) -> Unit,
    onOpenSession: (Long) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetUnits: (UnitSystem) -> Unit,
    onSetShowJoysticks: (Boolean) -> Unit,
    onSetSimplifiedMode: (Boolean) -> Unit,
    onSetHaptics: (Boolean) -> Unit,
    onSetKeepScreenOn: (Boolean) -> Unit,
    onClearConsole: () -> Unit,
    onSeedTestFleet: () -> Unit,
    onAddMogProfile: (MogKitVariant) -> Unit = {},
    onImportConfig: (VehicleProfile) -> Unit = {},
    onConfigExported: () -> Unit = {},
    onConfigImportError: () -> Unit = {},
    onLaunchWizard: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(VoidCharcoal),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf(
                0 to strings.navGarage,
                1 to strings.navChannels,
                2 to strings.navGamepad,
                3 to strings.navLogs,
                4 to strings.navSettings,
            ).forEach { (idx, label) ->
                val active = selectedTab == idx
                Surface(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { selectedTab = idx }
                        .testTag("setup_tab_$idx"),
                    color = if (active) AmberContainer else SurfaceArmored,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.5.dp, if (active) AmberPrimary else BorderSteel),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) AmberBright else TextSecondary,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            when (selectedTab) {
                0 -> GarageScreen(
                    vehicles = vehicles,
                    activeVehicleId = activeVehicle?.id,
                    onSelectVehicle = onSelectVehicle,
                    onSaveVehicle = onSaveVehicle,
                    onDeleteVehicle = onDeleteVehicle,
                    onImportConfig = onImportConfig,
                    onConfigExported = onConfigExported,
                    onConfigImportError = onConfigImportError,
                )
                1 -> ChannelsScreen(
                    activeVehicle = activeVehicle,
                    livePwmProvider = livePwmProvider,
                    onSaveChannel = onSaveChannel,
                )
                2 -> GamepadConfigScreen(
                    activeVehicle = activeVehicle,
                    gamepadType = preferences.gamepadType,
                    activeLayer = activeLayer,
                    liveState = gamepadLive,
                    onSelectGamepadType = onSelectGamepadType,
                    onSelectLayer = onSelectLayer,
                    onSaveBinding = onSaveGamepadBinding,
                    onResetLayer = onResetGamepadLayer,
                )
                3 -> LogsListTab(
                    sessions = sessions,
                    preferences = preferences,
                    onOpenSession = onOpenSession,
                )
                else -> SettingsTab(
                    preferences = preferences,
                    presentClassCount = vehicles.map { it.chassisType }.toSet().size,
                    totalClassCount = ChassisType.entries.size,
                    onSetLanguage = onSetLanguage,
                    onSetUnits = onSetUnits,
                    onSetShowJoysticks = onSetShowJoysticks,
                    onSetSimplifiedMode = onSetSimplifiedMode,
                    onSetHaptics = onSetHaptics,
                    onSetKeepScreenOn = onSetKeepScreenOn,
                    onClearConsole = onClearConsole,
                    onSeedTestFleet = onSeedTestFleet,
                    onAddMogProfile = onAddMogProfile,
                    onLaunchWizard = onLaunchWizard,
                )
            }
        }
    }
}
