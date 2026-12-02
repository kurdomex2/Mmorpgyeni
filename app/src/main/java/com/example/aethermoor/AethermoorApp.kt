package com.example.aethermoor

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.aethermoor.core.GraphicsQuality
import com.example.aethermoor.core.Language
import com.example.aethermoor.engine.AppScreen
import com.example.aethermoor.engine.GameViewModel
import com.example.aethermoor.engine.HudModal
import com.example.aethermoor.ui.hud.GameHudOverlay
import com.example.aethermoor.ui.panels.*
import com.example.aethermoor.ui.screens.CharacterCreateScreen
import com.example.aethermoor.ui.screens.CharacterSelectScreen
import com.example.aethermoor.ui.screens.TitleServerScreen
import com.example.aethermoor.world.WorldCanvasRenderer

@Composable
fun AethermoorApp(viewModel: GameViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val lang = state.settings.language

    // Proper BackHandler for custom screen/modal navigation
    BackHandler(enabled = state.screen != AppScreen.TITLE_SERVER) {
        when {
            state.activeDialogue != null -> viewModel.closeModal()
            state.activeModal != HudModal.NONE -> viewModel.closeModal()
            state.screen == AppScreen.CHAR_CREATE -> viewModel.goToCharacterSelect()
            state.screen == AppScreen.CHAR_SELECT -> viewModel.goToTitle()
            state.screen == AppScreen.IN_GAME -> viewModel.openModal(HudModal.ACHIEVEMENTS_SETTINGS)
        }
    }

    when (state.screen) {
        AppScreen.TITLE_SERVER -> {
            TitleServerScreen(
                servers = viewModel.serverGateway.availableServers(),
                selectedServerId = state.selectedServerId,
                language = lang,
                onSelectServer = viewModel::selectServer,
                onToggleLanguage = {
                    viewModel.updateSettings { s ->
                        s.copy(language = if (s.language == Language.TR) Language.EN else Language.TR)
                    }
                },
                onEnter = viewModel::goToCharacterSelect
            )
        }

        AppScreen.CHAR_SELECT -> {
            CharacterSelectScreen(
                characters = state.serverCharacters,
                serverId = state.selectedServerId,
                language = lang,
                onBack = viewModel::goToTitle,
                onPlayCharacter = viewModel::enterWorldWithProfile,
                onDeleteCharacter = viewModel::deleteCharacter,
                onCreateNew = viewModel::goToCharacterCreate
            )
        }

        AppScreen.CHAR_CREATE -> {
            CharacterCreateScreen(
                language = lang,
                onBack = viewModel::goToCharacterSelect,
                onCreate = viewModel::createAndEnterCharacter
            )
        }

        AppScreen.IN_GAME -> {
            val profile = state.activeProfile ?: return
            val stats = state.derivedStats ?: return
            val highLod = state.settings.graphics != GraphicsQuality.LOW && !state.settings.batterySaver

            Box(modifier = Modifier.fillMaxSize()) {
                WorldCanvasRenderer(
                    snapshot = state.world,
                    profile = profile,
                    catalog = viewModel.catalog,
                    language = lang,
                    highLod = highLod,
                    onTapWorld = viewModel::onTapWorld,
                    cameraState = state.camera,
                    onPinchZoom = viewModel::multiplyCameraZoom
                )

                GameHudOverlay(
                    state = state,
                    catalog = viewModel.catalog,
                    onJoystick = viewModel::setJoystick,
                    onBasicAttack = viewModel::onBasicAttack,
                    onSkillCast = viewModel::onSkillCast,
                    onDodge = viewModel::onDodge,
                    onCycleTarget = viewModel::onCycleTarget,
                    onToggleMount = viewModel::onToggleMount,
                    onFlightControl = viewModel::setFlightControls,
                    onQuickPotion = viewModel::onQuickPotion,
                    onInteract = viewModel::onInteractNearby,
                    onAutoWalkQuest = viewModel::startAutoWalkToQuest,
                    onStopAutoWalk = viewModel::stopAutoWalk,
                    onToggleQuestTracker = viewModel::toggleQuestTracker,
                    onOpenModal = viewModel::openModal,
                    onOpenSocialTab = viewModel::openSocialModal,
                    onZoomIn = { viewModel.adjustCameraZoom(0.18f) },
                    onZoomOut = { viewModel.adjustCameraZoom(-0.18f) },
                    onCycleCameraAngle = viewModel::cycleCameraAngle,
                    onQuickTravelWorldBoss = { viewModel.travelToZone("crimson_canyon") },
                    onLeaveArena = { viewModel.travelToZone(if (profile.faction == com.example.aethermoor.core.Faction.SOLARI) "solhaven" else "lunareach") },
                    onToggleChat = viewModel::toggleChatExpanded,
                    onSendChat = viewModel::sendChatMessage,
                    onTriggerEmote = viewModel::triggerEmote,
                    onAcceptQuest = viewModel::acceptQuest,
                    onTurnInQuest = viewModel::turnInQuest,
                    onCloseDialogue = viewModel::closeModal,
                    onHookFish = viewModel::onHookFish,
                    onCancelFish = viewModel::onCancelFish,
                    onRespawnAltar = viewModel::onRespawnAltar,
                    onRespawnCharm = viewModel::onRespawnCharm
                )

                when (state.activeModal) {
                    HudModal.NONE -> {}
                    HudModal.CHARACTER_BAG -> CharacterAndBagPanel(
                        profile = profile,
                        stats = stats,
                        catalog = viewModel.catalog,
                        lang = lang,
                        onEquipOrUse = viewModel::equipOrUseInventoryItem,
                        onUnequip = viewModel::unequipSlot,
                        onSellItem = viewModel::sellInventoryItem,
                        onSortBag = viewModel::sortInventory,
                        onRepairAll = viewModel::repairAllEquipment,
                        onClose = viewModel::closeModal
                    )
                    HudModal.SKILLS -> SkillsPanel(
                        profile = profile,
                        catalog = viewModel.catalog,
                        lang = lang,
                        onUpgradeSkill = viewModel::upgradeSkill,
                        onClose = viewModel::closeModal
                    )
                    HudModal.ENHANCE_CRAFT_SHOP -> EnhanceCraftShopPanel(
                        profile = profile,
                        catalog = viewModel.catalog,
                        lang = lang,
                        onEnhance = viewModel::enhanceEquippedSlot,
                        onSocketGem = viewModel::socketGemIntoSlot,
                        onFuseGems = viewModel::fuseGems,
                        onCraft = viewModel::craftItem,
                        onBuyItem = viewModel::buyShopItem,
                        onRepairAll = viewModel::repairAllEquipment,
                        onClose = viewModel::closeModal
                    )
                    HudModal.QUESTS -> QuestsPanel(
                        profile = profile,
                        catalog = viewModel.catalog,
                        lang = lang,
                        onAcceptQuest = viewModel::acceptQuest,
                        onTurnInQuest = viewModel::turnInQuest,
                        onAutoWalkQuest = viewModel::startAutoWalkToQuest,
                        onClose = viewModel::closeModal
                    )
                    HudModal.PETS_MOUNTS -> PetsMountsPanel(
                        profile = profile,
                        catalog = viewModel.catalog,
                        lang = lang,
                        onTogglePet = viewModel::togglePetActive,
                        onFeedPet = viewModel::feedPet,
                        onBuyPet = viewModel::buyPet,
                        onSelectOrBuyMount = viewModel::selectOrBuyMount,
                        onClose = viewModel::closeModal
                    )
                    HudModal.DUNGEON_MAP -> DungeonAndMapPanel(
                        profile = profile,
                        catalog = viewModel.catalog,
                        lang = lang,
                        onEnterZone = viewModel::travelToZone,
                        onClose = viewModel::closeModal
                    )
                    HudModal.SOCIAL_ARENA -> SocialEconomyArenaPanel(
                        profile = profile,
                        catalog = viewModel.catalog,
                        lang = lang,
                        initialTab = state.socialInitialTab,
                        onEnterArena = viewModel::enterPvpArena,
                        onBuyArenaItem = viewModel::buyArenaShopItem,
                        onCreateOrJoinGuild = viewModel::createOrJoinGuild,
                        onDonateGuild = viewModel::donateToGuild,
                        onBuyGuildItem = viewModel::buyGuildShopItem,
                        onBuyAuctionListing = viewModel::buyAuctionListing,
                        onListAuctionItem = viewModel::listItemOnAuction,
                        onInstantSellListing = viewModel::instantSellMyListing,
                        onClaimMail = viewModel::claimMail,
                        onClaimAllMail = viewModel::claimAllMail,
                        onClose = viewModel::closeModal
                    )
                    HudModal.ACHIEVEMENTS_SETTINGS -> AchievementsAndSettingsPanel(
                        profile = profile,
                        settings = state.settings,
                        onEquipTitle = viewModel::equipTitle,
                        onUpdateSettings = viewModel::updateSettings,
                        onSaveNow = viewModel::saveActiveProfileNow,
                        onReturnCharSelect = viewModel::goToCharacterSelect,
                        onClose = viewModel::closeModal
                    )
                }
            }
        }
    }
}
