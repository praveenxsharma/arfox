/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.components.menu

import android.animation.ValueAnimator
import android.app.Dialog
import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager.LayoutParams.FLAG_SECURE
import android.view.animation.PathInterpolator
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventTimeoutCancellationException
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat.Type.systemBars
import androidx.fragment.compose.content
import androidx.lifecycle.coroutineScope
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.google.android.material.R as materialR
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import java.net.URI
import kotlin.getValue
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import mozilla.components.browser.state.selector.selectedTab
import mozilla.components.compose.base.text.Text
import mozilla.components.compose.base.theme.ArdiaTokens
import mozilla.components.compose.menu.Menu
import mozilla.components.compose.menu.data.MenuAttribution
import mozilla.components.compose.menu.store.MenuAction as MenuStoreAction
import mozilla.components.compose.menu.store.MenuState
import mozilla.components.compose.menu.store.MenuStore
import mozilla.components.compose.menu.ui.MenuItemIconRes
import mozilla.components.feature.automotive.isAndroidAutomotiveAvailable
import mozilla.components.lib.state.ext.observeAsComposableState
import mozilla.components.lib.state.helpers.StoreProvider.Companion.composableStore
import mozilla.components.support.base.feature.ViewBoundFeatureWrapper
import mozilla.components.support.ktx.android.util.dpToPx
import mozilla.components.support.utils.ext.getWindowInsets
import mozilla.components.support.utils.ext.isLandscape
import mozilla.components.support.utils.ext.pixelSizeFor
import mozilla.components.support.utils.ext.top
import mozilla.telemetry.glean.private.NoExtras
import org.mozilla.fenix.GleanMetrics.Events
import org.mozilla.fenix.HomeActivity
import org.mozilla.fenix.R
import org.mozilla.fenix.components.menu.compose.CustomizeMenuPopup
import org.mozilla.fenix.components.menu.compose.MenuDialogBottomSheet
import org.mozilla.fenix.components.menu.compose.MenuHandleState
import org.mozilla.fenix.components.menu.configuration.BrowserMenuConfiguration
import org.mozilla.fenix.components.menu.configuration.CustomTabMenuConfiguration
import org.mozilla.fenix.components.menu.configuration.FenixMenuItem
import org.mozilla.fenix.components.menu.configuration.HomeMenuConfiguration
import org.mozilla.fenix.components.menu.middleware.MenuMiddleware
import org.mozilla.fenix.components.menu.middleware.MenuTelemetryMiddleware
import org.mozilla.fenix.components.menu.middleware.ToolbarMenuHighlightMiddleware
import org.mozilla.fenix.components.menu.store.MenuAction
import org.mozilla.fenix.ext.components
import org.mozilla.fenix.ext.isToolbarAtBottom
import org.mozilla.fenix.ext.openSetDefaultBrowserOption
import org.mozilla.fenix.ext.requireComponents
import org.mozilla.fenix.ipprotection.ui.IPProtectionSnackbarBinding
import org.mozilla.fenix.snackbar.FenixSnackbarDelegate
import org.mozilla.fenix.theme.FirefoxTheme
import org.mozilla.fenix.translations.TranslationsEnabledSettings

private const val EXPANDED_OFFSET = 56
private const val HIDING_FRICTION = 0.25f
private const val MENU_DRAG_DISMISS_VELOCITY_PX = 900f
private const val MENU_DRAG_DISMISS_RATIO = 0.22f
private const val MENU_DRAG_EXPAND_DP = 44
private const val MENU_TOP_HANDLE_GUARD_DP = 48
private const val MENU_BOTTOM_BAR_GUARD_DP = 92
private const val MENU_ANIMATION_DURATION = 320L
private const val MENU_SETTLE_DURATION = 260L
private const val MENU_DISMISS_DURATION = 200L
private const val MENU_ANIMATION_START_OFFSET_RATIO = 0.16f
private val MENU_EMPHASIZED_DECEL = PathInterpolator(0.05f, 0.7f, 0.1f, 1.0f)
private val MENU_EMPHASIZED_ACCEL = PathInterpolator(0.3f, 0.0f, 0.8f, 0.15f)
private const val PRIVATE_HOME_MENU_BACKGROUND_ALPHA = 100
private const val KEY_CUSTOMIZE_MENU_BANNER_SHOWN = "customize_menu_banner_shown"

/** A bottom sheet fragment hosting the customizable menu. */
class MenuFragment : BottomSheetDialogFragment() {
    private val args by navArgs<MenuFragmentArgs>()
    private val snackbarHostState = SnackbarHostState()
    private var bottomSheetBehavior: BottomSheetBehavior<View>? = null
    private var wasCustomizeMenuBannerShown = false

    private val ipProtectionSnackbarBinding = ViewBoundFeatureWrapper<IPProtectionSnackbarBinding>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        wasCustomizeMenuBannerShown = savedInstanceState?.getBoolean(KEY_CUSTOMIZE_MENU_BANNER_SHOWN, false) ?: false
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_CUSTOMIZE_MENU_BANNER_SHOWN, wasCustomizeMenuBannerShown)
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        if (args.accessPoint != MenuAccessPoint.Preview) {
            Events.toolbarMenuVisible.record(NoExtras())
        }

        return MenuBottomSheetDialog(requireContext(), theme).apply {
            setOnShowListener { setupBottomSheet(this) }
        }
    }

    private fun setupBottomSheet(dialog: BottomSheetDialog) {
        val safeActivity = activity ?: return
        val isPrivate = safeActivity.components.appStore.state.mode.isPrivate

        if (isPrivate && args.accessPoint == MenuAccessPoint.Home) {
            dialog.window?.setBackgroundDrawable(
                Color.BLACK.toDrawable().mutate().apply {
                    alpha = PRIVATE_HOME_MENU_BACKGROUND_ALPHA
                }
            )
        }

        val bottomSheet = dialog.findViewById<View?>(materialR.id.design_bottom_sheet) ?: return

        ViewCompat.setOnApplyWindowInsetsListener(bottomSheet) { view, insets ->
            val systemBarInsets = insets.getInsets(systemBars())
            view.setPadding(0, systemBarInsets.top, 0, systemBarInsets.bottom)
            insets
        }
        if (args.accessPoint != MenuAccessPoint.External) {
            // Compose owns the inset, rounded panel. An opaque Android sheet drawable would
            // otherwise obscure its translucent edge and the system's background blur.
            bottomSheet.setBackgroundColor(Color.TRANSPARENT)
        } else {
            bottomSheet.setBackgroundResource(R.drawable.bottom_sheet_with_top_rounded_corners)
        }

        // Smooth M3 emphasized decelerate entrance without jarring cartoon overshoot.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM && ValueAnimator.areAnimatorsEnabled()) {
            bottomSheet.translationY = bottomSheet.height * MENU_ANIMATION_START_OFFSET_RATIO
            bottomSheet.alpha = 0.90f
            bottomSheet
                .animate()
                .translationY(0f)
                .alpha(1f)
                .setInterpolator(MENU_EMPHASIZED_DECEL)
                .setDuration(MENU_ANIMATION_DURATION)
                .start()
        }

        bottomSheetBehavior =
            BottomSheetBehavior.from(bottomSheet).apply {
                maxWidth = calculateMenuSheetWidth()
                peekHeight = (resources.displayMetrics.heightPixels * MENU_HALF_HEIGHT_RATIO).toInt()
                maxHeight = calculateMenuSheetHeight()
                skipCollapsed = false
                state = BottomSheetBehavior.STATE_COLLAPSED
                hideFriction = HIDING_FRICTION
            }
        refreshWindowFlags()
    }

    override fun onStart() {
        super.onStart()
        refreshWindowFlags()
    }

    private fun refreshWindowFlags() {
        hostSecureFlag = (activity?.window?.attributes?.flags ?: FLAG_SECURE) and FLAG_SECURE
        dialogSecureFlag = (dialog?.window?.attributes?.flags ?: FLAG_SECURE) and FLAG_SECURE
    }

    private var hostSecureFlag by mutableIntStateOf(FLAG_SECURE)
    private var dialogSecureFlag by mutableIntStateOf(FLAG_SECURE)

    private var sheetDragStartTranslationY = 0f
    private var sheetDragDeltaTotal = 0f

    private fun sheetView(): View? = dialog?.findViewById(materialR.id.design_bottom_sheet)

    private fun handleSheetDragStart() {
        val sheet = sheetView() ?: return
        sheet.animate().cancel()
        sheetDragStartTranslationY = sheet.translationY
        sheetDragDeltaTotal = 0f
    }

    private fun handleSheetDrag(deltaY: Float) {
        val sheet = sheetView() ?: return
        sheetDragDeltaTotal += deltaY
        val target = (sheet.translationY + deltaY).coerceAtLeast(0f)
        sheet.translationY = target
        val fadeRange = sheet.height.toFloat().coerceAtLeast(400f)
        sheet.alpha = (1f - (target / fadeRange) * 0.25f).coerceIn(0.75f, 1f)
    }

    private fun handleSheetDragEnd(velocityY: Float) {
        val sheet = sheetView() ?: return
        val behavior = bottomSheetBehavior
        val density = resources.displayMetrics.density
        val dismissThreshold = (sheet.height * MENU_DRAG_DISMISS_RATIO).coerceAtLeast(96f * density)
        val draggedDistance = sheet.translationY - sheetDragStartTranslationY

        when {
            velocityY > MENU_DRAG_DISMISS_VELOCITY_PX || sheet.translationY > dismissThreshold -> {
                sheet.animate()
                    .translationY(sheet.height.toFloat().coerceAtLeast(600f))
                    .alpha(0.6f)
                    .setInterpolator(MENU_EMPHASIZED_ACCEL)
                    .setDuration(MENU_DISMISS_DURATION)
                    .withEndAction {
                        if (isAdded) {
                            dismissAllowingStateLoss()
                        }
                    }
                    .start()
            }
            sheetDragDeltaTotal < -(MENU_DRAG_EXPAND_DP * density) &&
                behavior?.state == BottomSheetBehavior.STATE_COLLAPSED -> {
                sheet.animate()
                    .translationY(0f)
                    .alpha(1f)
                    .setInterpolator(MENU_EMPHASIZED_DECEL)
                    .setDuration(MENU_SETTLE_DURATION)
                    .start()
                behavior.state = BottomSheetBehavior.STATE_EXPANDED
            }
            behavior?.state == BottomSheetBehavior.STATE_EXPANDED && draggedDistance > (48f * density) -> {
                sheet.animate()
                    .translationY(0f)
                    .alpha(1f)
                    .setInterpolator(MENU_EMPHASIZED_DECEL)
                    .setDuration(MENU_SETTLE_DURATION)
                    .start()
                behavior.state = BottomSheetBehavior.STATE_COLLAPSED
            }
            else -> {
                sheet.animate()
                    .translationY(0f)
                    .alpha(1f)
                    .setInterpolator(MENU_EMPHASIZED_DECEL)
                    .setDuration(MENU_SETTLE_DURATION)
                    .start()
            }
        }
        sheetDragDeltaTotal = 0f
    }

    override fun onDestroyView() {
        bottomSheetBehavior = null
        super.onDestroyView()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        bottomSheetBehavior?.apply {
            maxWidth = calculateMenuSheetWidth()
            peekHeight = (resources.displayMetrics.heightPixels * MENU_HALF_HEIGHT_RATIO).toInt()
            maxHeight = calculateMenuSheetHeight()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ) = content {
        val context = requireContext()

        val menuStore by
            composableStore(
                MenuState(
                    menuGroups = emptyList(),
                    attribution =
                        if (args.accessPoint == MenuAccessPoint.External) {
                            MenuAttribution(
                                title =
                                    Text.Resource(
                                        R.string.browser_menu_powered_by2,
                                        listOf(context.getString(R.string.app_name)),
                                    ),
                                icon = MenuItemIconRes(R.drawable.ic_firefox),
                                showAtTop = context.isToolbarAtBottom(),
                            )
                        } else {
                            null
                        },
                )
            ) {
                buildMenuStore(initialState = it, isRestored = savedInstanceState != null)
            }

        MenuFragmentContent(menuStore = menuStore)
    }

    @Composable
    private fun MenuFragmentContent(menuStore: MenuStore) {
        val context = requireContext()
        val haptics = LocalHapticFeedback.current
        val floatingChrome = args.accessPoint != MenuAccessPoint.External
        val privateMode = context.components.appStore.observeAsComposableState { it.mode.isPrivate }.value
        val secureHost = hostSecureFlag != 0
        val secureDialog = dialogSecureFlag != 0
        val selectedTabPrivate = if (args.accessPoint == MenuAccessPoint.Browser || args.accessPoint == MenuAccessPoint.Home) {
            context.components.core.store.observeAsComposableState { it.selectedTab?.content?.private }.value
        } else {
            null
        }
        val allowSiteContext = arfoxMenuTintAllowed(
            accessPoint = args.accessPoint,
            privateMode = privateMode,
            selectedTabPrivate = selectedTabPrivate,
            secureWindow = secureHost || secureDialog,
        )
        val currentUrl = if (args.accessPoint == MenuAccessPoint.Browser && allowSiteContext) {
            context.components.core.store.observeAsComposableState {
                it.selectedTab?.takeUnless { tab -> tab.content.private }?.content?.url
            }.value
        } else {
            null
        }
        val siteContextLabel = remember(currentUrl) { arfoxMenuHost(currentUrl) }
        val isMenuCustomizationAllowed = remember {
            (args.accessPoint == MenuAccessPoint.Browser || args.accessPoint == MenuAccessPoint.Home) &&
                context.components.settings.isMenuCustomizationScreenEnabled
        }

        FirefoxTheme {
            BackHandler { dismissAllowingStateLoss() }

            var isHeaderDark by remember { mutableStateOf(false) }
            var showCustomizeMenuPopup by remember { mutableStateOf(false) }
            var popupOffset by remember { mutableStateOf<Offset?>(null) }

            Box(
                modifier =
                    Modifier.then(
                        if (isMenuCustomizationAllowed) {
                            Modifier.pointerInput(Unit) {
                                detectLongPress(haptics) { offset ->
                                    popupOffset = offset
                                    showCustomizeMenuPopup = true
                                }
                            }
                        } else {
                            Modifier
                        }
                    )
            ) {
                MenuDialogBottomSheet(
                    modifier =
                        Modifier.padding(vertical = FirefoxTheme.layout.space.static200)
                            .width(FirefoxTheme.layout.space.static400),
                    onRequestDismiss = ::dismiss,
                    menuHandleState =
                        MenuHandleState(
                            contentDescription =
                                stringResource(
                                    when (args.accessPoint) {
                                        MenuAccessPoint.External ->
                                            R.string.browser_custom_tab_menu_handlebar_content_description_2
                                        MenuAccessPoint.Preview ->
                                            R.string.browser_close_custom_menu_preview_handlebar_content_description
                                        else -> R.string.browser_close_main_menu_handlebar_content_description
                                    }
                                ),
                            useDarkBackground = isHeaderDark,
                        ),
                    snackbarHostState = snackbarHostState,
                    floatingChrome = floatingChrome,
                    translucentChrome = false,
                    cornerShape =
                        RoundedCornerShape(
                            topStart = ArdiaTokens.Corners.sheet,
                            topEnd = ArdiaTokens.Corners.sheet,
                        ),
                    onSheetDragStart = ::handleSheetDragStart,
                    onSheetDrag = ::handleSheetDrag,
                    onSheetDragEnd = ::handleSheetDragEnd,
                ) {
                    Menu(
                        store = menuStore,
                        modifier = Modifier.testTag(MenuTestTag.MAIN_MENU),
                        onHeaderDarkBackgroundChanged = { isHeaderDark = it },
                        layeredChrome = true,
                        floatingChrome = floatingChrome,
                        stickyContextLabel = siteContextLabel,
                        primaryActionsGroupId = ARFOX_MENU_ACTIONS,
                        primaryActionShortLabels =
                            listOf(
                                stringResource(R.string.arfox_menu_tile_reader),
                                stringResource(R.string.arfox_menu_tile_find),
                                stringResource(R.string.arfox_menu_tile_share),
                                stringResource(R.string.arfox_menu_tile_copy),
                            ),
                        onChromeDragStart = ::handleSheetDragStart,
                        onChromeDrag = ::handleSheetDrag,
                        onChromeDragEnd = ::handleSheetDragEnd,
                    )
                }

                CustomizeMenuPopupContainer(
                    popupOffset = popupOffset,
                    showPopup = showCustomizeMenuPopup,
                    onDismiss = { showCustomizeMenuPopup = false },
                    onCustomizeMenuClick = {
                        showCustomizeMenuPopup = false
                        menuStore.dispatch(MenuAction.CustomizeMenuPopupClicked)
                    },
                )
            }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        if (args.accessPoint == MenuAccessPoint.Preview) {
            view.contentDescription = getString(R.string.browser_menu_preview_heading_content_description)
            ViewCompat.setAccessibilityHeading(view, true)
            ViewCompat.setScreenReaderFocusable(view, true)
        }

        ipProtectionSnackbarBinding.set(
            feature =
                IPProtectionSnackbarBinding(
                    appStore = requireComponents.appStore,
                    context = requireContext(),
                    navController = findNavController(),
                    snackbarDelegate =
                        FenixSnackbarDelegate(
                            snackbarHostState = snackbarHostState,
                            scope = viewLifecycleOwner.lifecycleScope,
                            context = requireContext(),
                        ),
                ),
            owner = this,
            view = view,
        )
    }

    private fun calculateMenuSheetWidth(): Int {
        val isLandscape = requireContext().isLandscape()
        val screenWidthPx = requireContext().resources.configuration.screenWidthDp.dpToPx(resources.displayMetrics)
        val totalHorizontalPadding = 2 * pixelSizeFor(R.dimen.browser_menu_padding)
        val minScreenWidth = pixelSizeFor(R.dimen.browser_menu_max_width) + totalHorizontalPadding

        // We only want to restrict the width of the menu if the device is in landscape mode AND the
        // device's screen width is smaller than the menu's max width and total horizontal padding combined.
        // Otherwise, the menu being at max width would still leave sufficient padding on each side in landscape mode.
        return if (isLandscape && screenWidthPx < minScreenWidth) {
            screenWidthPx - totalHorizontalPadding
        } else {
            pixelSizeFor(R.dimen.browser_menu_max_width)
        }
    }

    private fun calculateMenuSheetHeight(): Int {
        val bottomSheet = dialog?.findViewById<View?>(materialR.id.design_bottom_sheet)
        val topBarHeight = bottomSheet?.getWindowInsets()?.top() ?: 0

        val orientationMaxHeight =
            if (requireContext().isLandscape()) {
                resources.displayMetrics.heightPixels
            } else {
                resources.displayMetrics.heightPixels - EXPANDED_OFFSET.dpToPx(resources.displayMetrics)
            }

        return orientationMaxHeight - topBarHeight
    }

    private fun buildMenuItemProvidersFactory(
        customizeMenuBannerSession: CustomizeMenuBannerSession
    ): MenuItemProvidersFactory {
        val components = requireComponents
        val context = requireContext()
        val activity = requireActivity()

        return MenuItemProvidersFactory(
            context = context,
            accessPoint = args.accessPoint,
            target =
                when (args.accessPoint) {
                    MenuAccessPoint.Home -> MenuTarget.Home
                    MenuAccessPoint.Browser -> MenuTarget.BrowserTab
                    MenuAccessPoint.External ->
                        args.customTabSessionId?.let { MenuTarget.CustomTab(it, args.isSandboxCustomTab) }
                            ?: MenuTarget.BrowserTab
                    MenuAccessPoint.Preview -> MenuTarget.Preview
                },
            browserStore = components.core.store,
            appStore = components.appStore,
            ipProtectionStore = components.ipProtection.store,
            syncStore = components.backgroundServices.syncStore,
            httpClient = components.core.client,
            historyStorage = components.core.historyStorage,
            bookmarksStorage = components.core.bookmarksStorage,
            pinnedSiteStorage = components.core.pinnedSiteStorage,
            permissionStorage = components.core.permissionStorage,
            useCases = components.useCases,
            addonManager = components.addonManager,
            engine = components.core.engine,
            settings = components.settings,
            summarizeFeatureSettings = components.core.summarizeFeatureSettings,
            summarizeEligibilityChecker = components.core.summarizationEligibilityChecker,
            translationsSettings = TranslationsEnabledSettings.dataStore(context),
            isAndroidAutomotiveAvailable = context.isAndroidAutomotiveAvailable(),
            quitApplicationDelegate = activity::finishAndRemoveTask,
            setAsDefaultBrowserDelegate = activity::openSetDefaultBrowserOption,
            menuViewScope = viewLifecycleOwner.lifecycle.coroutineScope,
            tabDataCoordinator = components.tabDataCoordinator,
            applicationScope = components.applicationScope,
            browsingModeManager = (activity as HomeActivity).browsingModeManager,
            tabGroupFeatureConfiguration = components.core.tabGroupDiscoveryFeatureConfiguration,
            customizeMenuBannerSession = customizeMenuBannerSession,
        )
    }

    private fun buildMenuStore(initialState: MenuState, isRestored: Boolean) =
        MenuStore(
            initialState = initialState,
            middleware =
                listOf(
                    MenuMiddleware(
                        menuItemsRegistry = { dispatch -> buildMenuItemsRegistry(isRestored, dispatch) },
                        host = DefaultMenuHost(findNavController()),
                        scope = viewLifecycleOwner.lifecycle.coroutineScope,
                        allowItemInteractions = args.accessPoint != MenuAccessPoint.Preview,
                    ),
                    MenuTelemetryMiddleware(accessPoint = args.accessPoint),
                    ToolbarMenuHighlightMiddleware(
                        accessPoint = args.accessPoint,
                        isRestored = isRestored,
                        appStore = requireComponents.appStore,
                        customizedMenuInfo = {
                            requireComponents.menuCustomizationRepository.customizedMenuInfo.value
                        },
                        tabGroupsDiscovery = requireComponents.core.tabGroupDiscoveryFeatureConfiguration,
                        summarizeDiscovery = requireComponents.core.summarizeFeatureSettings,
                    ),
                ),
        )

    private suspend fun buildMenuItemsRegistry(
        isRestored: Boolean,
        dispatch: (MenuStoreAction) -> Unit,
    ): MenuItemsRegistry {
        val followsBrowserMenu =
            when (args.accessPoint) {
                MenuAccessPoint.Browser,
                MenuAccessPoint.Preview,
                MenuAccessPoint.Home -> true
                MenuAccessPoint.External -> false
            }
        val customizationInfo = if (followsBrowserMenu) readMenuCustomization() else null
        val customizedSectionsInfo = if (followsBrowserMenu) readSectionsCustomization() else emptyMap()
        val customizeMenuBannerSession =
            CustomizeMenuBannerSession(
                customizationInfo = customizationInfo,
                customizedSectionsInfo = customizedSectionsInfo,
                isRestored = isRestored,
                wasShown = wasCustomizeMenuBannerShown,
                onViewCounted = { dispatch(MenuAction.CustomizeMenuBannerShown) },
                onShownDecided = { wasCustomizeMenuBannerShown = it },
            )
        val original = buildMenuConfigurationFor(args.accessPoint, customizationInfo, customizedSectionsInfo)
        val factory = buildMenuItemProvidersFactory(customizeMenuBannerSession)
        val pageActionTarget = when (args.accessPoint) {
            MenuAccessPoint.Browser -> MenuTarget.BrowserTab
            MenuAccessPoint.Home -> MenuTarget.Home
            MenuAccessPoint.Preview -> MenuTarget.Preview
            MenuAccessPoint.External -> null
        }
        return MenuItemsRegistry(
            configuration = arfoxMenuLayoutForAccessPoint(original, args.accessPoint),
            resolver = { item ->
                val provider = factory.buildProviderFor(item)
                if (pageActionTarget != null && (item == FenixMenuItem.Share || item == FenixMenuItem.FindInPage)) {
                    ArfoxPageAvailabilityProvider(
                        delegate = provider,
                        browserStore = requireComponents.core.store,
                        target = pageActionTarget,
                        scope = viewLifecycleOwner.lifecycle.coroutineScope,
                    )
                } else {
                    provider
                }
            },
        )
    }

    private fun buildMenuConfigurationFor(
        menuAccessPoint: MenuAccessPoint,
        customizationInfo: CustomizedMenuInfo?,
        customizedSectionsInfo: Map<String, CustomizedSectionInfo>,
    ) =
        when (menuAccessPoint) {
            MenuAccessPoint.Browser,
            MenuAccessPoint.Preview ->
                BrowserMenuConfiguration.sections(
                    isToolbarAtBottom = requireContext().isToolbarAtBottom(),
                    isExpandedToolbarEnabled = requireComponents.settings.shouldUseExpandedToolbar,
                    customizationInfo = customizationInfo,
                    customizedSectionsInfo = customizedSectionsInfo,
                )
            MenuAccessPoint.Home ->
                HomeMenuConfiguration.sections(
                    customizationInfo = customizationInfo,
                    customizedSectionsInfo = customizedSectionsInfo,
                )
            MenuAccessPoint.External ->
                CustomTabMenuConfiguration.sections(
                    isToolbarAtBottom = requireContext().isToolbarAtBottom(),
                    shouldShowExtensions = requireComponents.settings.shouldShowCustomTabExtensions,
                )
        }

    /** The user's customization of the browser menu, waiting for it to be read if it can be customized. */
    private suspend fun readMenuCustomization(): CustomizedMenuInfo? {
        val customizedMenuInfo = requireComponents.menuCustomizationRepository.customizedMenuInfo
        return if (requireComponents.settings.isMenuCustomizationScreenEnabled) {
            customizedMenuInfo.filterNotNull().first()
        } else {
            customizedMenuInfo.value
        }
    }

    /** The user's customization of the items of the browser menu sections, waiting for it to be read if enabled. */
    private suspend fun readSectionsCustomization(): Map<String, CustomizedSectionInfo> =
        if (requireComponents.settings.isMenuCustomizationScreenEnabled) {
            requireComponents.menuCustomizationRepository.customizedSectionsInfo.filterNotNull().first()
        } else {
            emptyMap()
        }
}

@Composable
private fun CustomizeMenuPopupContainer(
    popupOffset: Offset?,
    showPopup: Boolean,
    onDismiss: () -> Unit,
    onCustomizeMenuClick: () -> Unit,
) {
    if (showPopup) {
        CustomizeMenuPopup(
            popupOffset = popupOffset,
            onDismissRequest = onDismiss,
            onCustomizeMenuClick = onCustomizeMenuClick,
        )
    }
}

private suspend fun PointerInputScope.detectLongPress(
    haptics: HapticFeedback,
    onLongPress: (Offset) -> Unit,
) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        val startPosition = down.position
        // Leave the top handle and bottom sticky navigation bar free for press-and-drag gestures.
        val topGuardPx = MENU_TOP_HANDLE_GUARD_DP.dp.toPx()
        val bottomGuardPx = MENU_BOTTOM_BAR_GUARD_DP.dp.toPx()
        if (startPosition.y < topGuardPx || startPosition.y > size.height - bottomGuardPx) {
            return@awaitEachGesture
        }

        if (awaitLongPressOrCancellation(down.id, startPosition)) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            onLongPress(startPosition)
            consumeRemainingPointerEvents()
        }
    }
}

private suspend fun AwaitPointerEventScope.awaitLongPressOrCancellation(
    pointerId: PointerId,
    startPosition: Offset,
): Boolean {
    return try {
        withTimeout(viewConfiguration.longPressTimeoutMillis) {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val pointerChange = event.changes.firstOrNull { it.id == pointerId } ?: event.changes.firstOrNull()

                if (pointerChange == null || !pointerChange.pressed) {
                    return@withTimeout false
                }

                val dx = pointerChange.position.x - startPosition.x
                val dy = pointerChange.position.y - startPosition.y
                val touchSlop = viewConfiguration.touchSlop
                if (dx * dx + dy * dy > touchSlop * touchSlop) {
                    return@withTimeout false
                }
            }
        }
        false
    } catch (_: PointerEventTimeoutCancellationException) {
        true
    }
}

private suspend fun AwaitPointerEventScope.consumeRemainingPointerEvents() {
    do {
        val event = awaitPointerEvent(PointerEventPass.Initial)
        event.changes.forEach { it.consume() }
    } while (event.changes.any { it.pressed })
}

private class MenuBottomSheetDialog(
    context: Context,
    theme: Int,
) : BottomSheetDialog(context, theme) {
    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN && event.keyCode == KeyEvent.KEYCODE_MENU) {
            // Repeats from a held down hardware key would otherwise keep dismissing and reopening the menu.
            if (event.repeatCount == 0) {
                dismiss()
            }
            return true
        }
        return super.onKeyDown(keyCode, event)
    }
}

private const val MENU_HALF_HEIGHT_RATIO = 0.56f

/** The menu shows only the web host, never credentials, query, file URLs or private page contents. */
internal fun arfoxMenuHost(url: String?): String? = url?.let {
    runCatching {
        val uri = URI(it)
        if (uri.scheme.equals("http", ignoreCase = true) || uri.scheme.equals("https", ignoreCase = true)) uri.host else null
    }.getOrNull()
}
