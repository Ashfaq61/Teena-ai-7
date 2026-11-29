package com.example

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import android.Manifest
import android.content.pm.PackageManager
import androidx.camera.core.ImageProxy
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.isSelected
import com.example.ai.OfflineCapabilitiesEngine
import com.example.core.security.KeystoreSecretVault
import com.example.system.DevApkBuildManager
import com.example.system.DevStudioEngine
import com.example.system.DevStudioPhase
import com.example.system.SketchFileProvider
import com.example.system.SketchPoint
import com.example.system.SketchStroke
import com.example.system.TeenaBootReceiver
import com.example.system.TeenaDevStudioService
import com.example.system.TeenaDeviceAdminReceiver
import com.example.system.TeenaFaceDetectionEngine
import com.example.system.TeenaFirebaseBridge
import com.example.system.TeenaFirebaseMessagingService
import com.example.system.TeenaKeyboardService
import com.example.system.TeenaScreenShareService
import com.example.system.TransientFaceDetectionState
import com.example.ui.ShareToTeenaActivity
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import java.lang.reflect.Proxy
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun readAppNameFromContext() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Teena AI", appName)
    }

    @Test
    fun mainNavigationAndDashboardRender() {
        composeRule.waitForIdle()
        composeRule.onNodeWithText("TEENA AI").assertIsDisplayed()
        composeRule.onNodeWithTag("emergency_stop_btn").assertDoesNotExist()
        composeRule.onNodeWithTag("nav_chat").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chat_input_field").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_voice").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Gemini Live Voice Assistant").assertIsDisplayed()
        composeRule.onNodeWithTag("voice_assistant_list").performScrollToNode(hasTestTag("voice_orb_canvas"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("voice_orb_canvas").assertIsDisplayed()
        composeRule.onNodeWithTag("voice_assistant_list").performScrollToNode(hasTestTag("voice_toggle_btn"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("voice_toggle_btn").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("voice_assistant_list").performScrollToNode(hasTestTag("voice_live_vision_card"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("voice_live_vision_card").assertIsDisplayed()
        composeRule.onNodeWithTag("voice_camera_toggle_btn").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("voice_photo_live_btn").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("nav_agents").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("agent_run_mission_btn").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("nav_hub").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hub_tile_automation").assertIsDisplayed()
        composeRule.onNodeWithTag("hub_grid").performScrollToNode(hasTestTag("hub_tile_api_manager"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hub_tile_api_manager").assertIsDisplayed()

        // Verify Research Center ScrollableTabRow renders cleanly
        composeRule.onNodeWithTag("hub_grid").performScrollToNode(hasTestTag("hub_tile_research"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hub_tile_research").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("research_tabs").assertIsDisplayed()
        composeRule.onNodeWithTag("github_search_btn").assertIsDisplayed()

        // Navigate back to Hub and open Marketplace to verify Auto Mode & Gap Detector controls
        composeRule.onNodeWithTag("nav_hub").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hub_grid").performScrollToNode(hasTestTag("hub_tile_marketplace"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hub_tile_marketplace").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("marketplace_auto_mode_switch").assertIsDisplayed()
        composeRule.onNodeWithTag("detect_gaps_propose_btn").assertIsDisplayed()

        // Navigate back to Hub and open Automation & Device -> Screen UI tab
        composeRule.onNodeWithTag("nav_hub").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hub_tile_automation").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("screen_automation_status_pill").assertIsDisplayed()
        composeRule.onNodeWithTag("screen_blocked_reason_text").assertIsDisplayed()
        composeRule.onNodeWithTag("screen_automation_list").performScrollToNode(hasTestTag("screen_describe_btn"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("screen_describe_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("screen_automation_list").performScrollToNode(hasTestTag("screen_goal_input"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("screen_goal_input").assertIsDisplayed()
        composeRule.onNodeWithTag("screen_automation_list").performScrollToNode(hasTestTag("screen_goal_run_btn"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("screen_goal_run_btn").assertIsDisplayed()

        // Navigate back to Hub and open Identity & Persona (Phase 2)
        composeRule.onNodeWithTag("nav_hub").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hub_grid").performScrollToNode(hasTestTag("hub_tile_identity"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hub_tile_identity").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("identity_greeting_preview").assertIsDisplayed()
        composeRule.onNodeWithTag("identity_list").performScrollToNode(hasTestTag("identity_save_btn"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("identity_save_btn").performScrollTo().assertIsDisplayed()

        // Navigate back to Hub and open Voice Rooms (Phase 4)
        composeRule.onNodeWithTag("nav_hub").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hub_grid").performScrollToNode(hasTestTag("hub_tile_voice_rooms"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hub_tile_voice_rooms").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("voice_rooms_toggle_config_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("voice_rooms_list").performScrollToNode(hasTestTag("voice_rooms_refresh_btn"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("voice_rooms_refresh_btn").performScrollTo().assertIsDisplayed()

        // Navigate back to Hub and open Music Studio (Lyria 3)
        composeRule.onNodeWithTag("nav_hub").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hub_grid").performScrollToNode(hasTestTag("hub_tile_music_studio"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hub_tile_music_studio").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("music_mode_clip_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("music_mode_pro_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("music_prompt_input").assertIsDisplayed()
        composeRule.onNodeWithTag("music_studio_list").performScrollToNode(hasTestTag("music_generate_btn"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("music_generate_btn").performScrollTo().assertIsDisplayed()

        // Navigate back to Hub and open Website Forge (Phase 5)
        composeRule.onNodeWithTag("nav_hub").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hub_grid").performScrollToNode(hasTestTag("hub_tile_website_forge"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hub_tile_website_forge").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("website_forge_prompt_input").assertIsDisplayed()
        composeRule.onNodeWithTag("website_forge_list").performScrollToNode(hasTestTag("website_forge_tab_preview"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("website_forge_tab_preview").assertIsDisplayed()
        composeRule.onNodeWithTag("website_forge_tab_code").assertIsDisplayed()
        composeRule.onNodeWithTag("website_forge_list").performScrollToNode(hasTestTag("website_forge_webview_container"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("website_forge_webview_container").assertIsDisplayed()
        composeRule.onNodeWithTag("website_forge_tab_code").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("website_forge_list").performScrollToNode(hasTestTag("website_forge_source_editor"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("website_forge_source_editor").assertIsDisplayed()

        // Navigate back to Hub -> Automation -> Social (6) tab and test Phase 6 State Machine UI
        composeRule.onNodeWithTag("nav_hub").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hub_tile_automation").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("automation_tab_1").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("social_task_status_pill").assertIsDisplayed()
        composeRule.onNodeWithTag("social_automation_list").performScrollToNode(hasTestTag("social_task_text_input"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("social_task_text_input").performScrollTo()
        composeRule.onNodeWithTag("social_task_text_input").performTextInput("Teena launch post")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("social_stage_task_btn").performScrollTo()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("social_stage_task_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("social_automation_list").performScrollToNode(hasTestTag("social_task_status_pill"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("social_task_status_pill").assertTextContains("WAITING FOR CONFIRMATION")
        composeRule.onNodeWithTag("social_automation_list").performScrollToNode(hasTestTag("social_task_reject_btn"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("social_task_reject_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("social_automation_list").performScrollToNode(hasTestTag("social_task_status_pill"))
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            runCatching {
                composeRule.onNodeWithTag("social_task_status_pill").assertTextContains("FAILED")
                true
            }.getOrDefault(false)
        }
        composeRule.onNodeWithTag("social_task_status_pill").assertTextContains("FAILED")
    }

    @Test
    fun shareToTeenaActivityExtractsTextAndImageAndHandlesNullIntentSafely() {
        val emptyParsed = ShareToTeenaActivity.extractShareFromIntent(null)
        assertEquals("", emptyParsed.text)
        assertTrue(emptyParsed.imageUris.isEmpty())

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/*"
            putExtra(Intent.EXTRA_SUBJECT, "Lahore Sunset")
            putExtra(Intent.EXTRA_TEXT, "Check this photo in Teena")
            putExtra(Intent.EXTRA_STREAM, Uri.parse("content://media/external/images/media/42"))
        }
        val parsed = ShareToTeenaActivity.extractShareFromIntent(shareIntent)
        assertEquals("Lahore Sunset", parsed.subject)
        assertEquals("Check this photo in Teena", parsed.text)
        assertEquals(1, parsed.imageUris.size)

        val controller = Robolectric.buildActivity(ShareToTeenaActivity::class.java, shareIntent).setup()
        assertEquals(false, controller.get().isFinishing)
        controller.pause().stop().destroy()
    }

    @Test
    fun phase7NotificationsTriggersAndKeyboardRenderSafely() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()

        // BootReceiver & TeenaKeyboardService must initialize/handle null or boot actions without crashing
        val bootReceiver = TeenaBootReceiver()
        bootReceiver.onReceive(ctx, null)
        bootReceiver.onReceive(ctx, Intent("com.example.UNKNOWN_ACTION"))
        val kbController = Robolectric.buildService(TeenaKeyboardService::class.java).create()
        val kbView = kbController.get().onCreateInputView()
        assertNotNull(kbView)
        kbController.destroy()

        // Navigate to Hub -> Notifications -> Triggers & Keyboard
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_hub").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hub_grid").performScrollToNode(hasTestTag("hub_tile_notifications"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hub_tile_notifications").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("whatsapp_read_aloud_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("open_triggers_from_notif_btn").performClick()
        composeRule.waitForIdle()

        // Create a scheduled trigger and verify it appears in list
        composeRule.onNodeWithTag("triggers_list").performScrollToNode(hasTestTag("trigger_title_input"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("trigger_title_input").performTextInput("Morning Brief")
        composeRule.onNodeWithTag("triggers_list").performScrollToNode(hasTestTag("trigger_payload_input"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("trigger_payload_input").performTextInput("Summarize today reminders")
        composeRule.onNodeWithTag("triggers_list").performScrollToNode(hasTestTag("trigger_save_btn"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("trigger_save_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        var foundTrigger = false
        val deadline = System.currentTimeMillis() + 8_000L
        while (System.currentTimeMillis() < deadline && !foundTrigger) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            composeRule.waitForIdle()
            foundTrigger = runCatching {
                composeRule.onNodeWithTag("triggers_list").performScrollToNode(hasText("Morning Brief"))
                composeRule.onNodeWithText("Morning Brief").assertIsDisplayed()
                true
            }.getOrDefault(false)
            if (!foundTrigger) Thread.sleep(50)
        }
        assertTrue("Expected saved trigger 'Morning Brief' to appear in triggers list", foundTrigger)
        composeRule.onNodeWithTag("triggers_list").performScrollToNode(hasTestTag("keyboard_test_input"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("keyboard_enable_settings_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("keyboard_picker_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("keyboard_test_input").assertIsDisplayed()
    }

    @Test
    fun phase8MapsSketchLatexAndDeviceAdminRenderAndWorkSafely() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()

        // 1. Optional Device Admin must default inactive and reject screen lock until user manually enables
        assertFalse(TeenaDeviceAdminReceiver.isAdminActive(ctx))
        assertTrue(TeenaDeviceAdminReceiver.lockScreenIfAuthorized(ctx, featureEnabled = false).isFailure)
        assertTrue(TeenaDeviceAdminReceiver.lockScreenIfAuthorized(ctx, featureEnabled = true).isFailure)
        val adminIntent = TeenaDeviceAdminReceiver.buildEnableAdminIntent(ctx)
        assertEquals(android.app.admin.DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN, adminIntent.action)
        val adminReceiver = TeenaDeviceAdminReceiver()
        assertNotNull(adminReceiver.onDisableRequested(ctx, Intent()))

        // 2. SketchFileProvider renders strokes to Bitmap, saves PNG, and resolves content:// URI without FileProvider clash
        val sampleStrokes = listOf(
            SketchStroke(
                points = listOf(SketchPoint(0.1f, 0.2f), SketchPoint(0.8f, 0.7f)),
                colorArgb = android.graphics.Color.BLUE,
                strokeWidthPx = 8f
            )
        )
        val savedSketch = SketchFileProvider.saveSketchPng(ctx, sampleStrokes).getOrThrow()
        assertTrue(savedSketch.file.exists())
        assertTrue(savedSketch.file.length() > 0L)
        assertTrue(savedSketch.contentUri.toString().contains(SketchFileProvider.AUTHORITY_SUFFIX))
        assertEquals(Intent.ACTION_CHOOSER, savedSketch.shareIntent.action)
        SketchFileProvider.deleteSketch(savedSketch.file)

        // 3. Navigate Hub -> Interactive Maps (works with no location permission granted)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_hub").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hub_grid").performScrollToNode(hasTestTag("hub_tile_maps"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hub_tile_maps").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("maps_webview_container").assertIsDisplayed()
        composeRule.onNodeWithTag("maps_gps_btn").performScrollTo().assertIsDisplayed()

        // 4. Navigate Hub -> Sketch Pad and save a sketch via UI button
        composeRule.onNodeWithTag("nav_hub").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hub_grid").performScrollToNode(hasTestTag("hub_tile_sketch"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hub_tile_sketch").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("sketch_canvas_box").assertIsDisplayed()
        composeRule.onNodeWithTag("sketch_screen_list").performScrollToNode(hasTestTag("sketch_save_btn"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("sketch_save_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("sketch_screen_list").performScrollToNode(hasTestTag("sketch_feedback_text"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("sketch_feedback_text").assertTextContains("Saved:", substring = true)
    }

    @Test
    fun phase9FaceDetectionRequiresCameraPermissionAndDoesNotCrash() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val app = ctx as android.app.Application
        val shadowApp = org.robolectric.Shadows.shadowOf(app)

        // 1. Ensure CAMERA permission is denied by default -> explicit check must fail
        shadowApp.denyPermissions(Manifest.permission.CAMERA)
        assertFalse(TeenaFaceDetectionEngine.hasExplicitCameraPermission(ctx))

        // 2. Analyzer must close ImageProxy immediately without reading image data when permission is missing
        val engine = TeenaFaceDetectionEngine(ctx)
        var lastState: TransientFaceDetectionState? = null
        val analyzer = engine.createAnalyzer(
            isFrontCameraProvider = { false },
            isEnabledProvider = { true }
        ) { state ->
            lastState = state
        }

        var closedCount = 0
        val fakeProxy = Proxy.newProxyInstance(
            ImageProxy::class.java.classLoader,
            arrayOf(ImageProxy::class.java)
        ) { _, method, _ ->
            when (method.name) {
                "close" -> {
                    closedCount++
                    null
                }
                "getImage" -> throw AssertionError("Must never access ImageProxy.image without CAMERA permission")
                else -> null
            }
        } as ImageProxy

        analyzer.analyze(fakeProxy)
        assertEquals(1, closedCount)
        assertNotNull(lastState)
        assertFalse(lastState!!.enabled)
        assertFalse(lastState!!.permissionGranted)

        // 3. When CAMERA permission is granted but toggle is OFF, analyzer also closes ImageProxy without processing
        shadowApp.grantPermissions(Manifest.permission.CAMERA)
        assertEquals(PackageManager.PERMISSION_GRANTED, ctx.checkSelfPermission(Manifest.permission.CAMERA))
        val disabledAnalyzer = engine.createAnalyzer(
            isFrontCameraProvider = { false },
            isEnabledProvider = { false }
        ) { state ->
            lastState = state
        }
        disabledAnalyzer.analyze(fakeProxy)
        assertEquals(2, closedCount)
        val disabledState = requireNotNull(lastState)
        assertFalse(disabledState.enabled)
        assertTrue(disabledState.permissionGranted)
        engine.closeDetector()

        // 4. Reset CAMERA to denied and verify Camera & Media tab renders BLOCKED status and disabled switch safely
        shadowApp.denyPermissions(Manifest.permission.CAMERA)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_hub").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hub_tile_automation").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("automation_tab_3").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("camera_media_list").performScrollToNode(hasTestTag("camera_face_detection_status"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("camera_face_detection_status").assertIsDisplayed()
        composeRule.onNodeWithTag("camera_face_detection_status").assertTextContains("BLOCKED", substring = true)
        composeRule.onNodeWithTag("camera_face_detection_switch").performScrollTo().assertIsOff()
    }

    @Test
    fun phase10RoomsMediaProjectionFgsAndOptionalFirebaseWorkWithoutCrash() = kotlinx.coroutines.test.runTest {
        val ctx = ApplicationProvider.getApplicationContext<Context>()

        // 1. Optional Firebase Auth & FCM stay safely DISABLED when google-services.json is absent
        assertFalse(TeenaFirebaseBridge.isGoogleServicesConfigured(ctx))
        val fbBridge = TeenaFirebaseBridge(ctx)
        assertEquals("DISABLED", fbBridge.state.value.statusLabel)
        assertTrue(fbBridge.signInWithEmailPassword("user@example.com", "secret12").isFailure)
        assertTrue(fbBridge.refreshFcmToken().isFailure)

        // 2. TeenaFirebaseMessagingService no-ops safely when unconfigured
        val fcmSvc = Robolectric.buildService(TeenaFirebaseMessagingService::class.java).create()
        fcmSvc.get().onNewToken("fake_token_should_ignore")
        fcmSvc.destroy()

        // 3. ScreenShare Foreground Service builds ongoing notification cleanly
        val notif = TeenaScreenShareService.buildOngoingNotification(ctx)
        assertNotNull(notif)

        // 4. Rooms screen disables unconfigured backend & Firebase controls cleanly
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_hub").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hub_grid").performScrollToNode(hasTestTag("hub_tile_voice_rooms"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hub_tile_voice_rooms").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("voice_rooms_list").performScrollToNode(hasTestTag("livekit_diagnostics_card"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("livekit_diag_status_pill").assertTextContains("DISCONNECTED", substring = true)
        composeRule.onNodeWithTag("livekit_diag_quality_label").assertTextContains("UNKNOWN", substring = true)
        composeRule.onNodeWithTag("livekit_diag_participant_count").assertTextContains("0 active", substring = true)

        composeRule.onNodeWithTag("voice_rooms_list").performScrollToNode(hasTestTag("voice_rooms_refresh_btn"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("voice_rooms_refresh_btn").assertIsNotEnabled()
        composeRule.onNodeWithTag("voice_rooms_direct_join_btn").assertIsNotEnabled()

        composeRule.onNodeWithTag("voice_rooms_list").performScrollToNode(hasTestTag("rooms_firebase_card"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rooms_firebase_status_pill").assertTextContains("DISABLED", substring = true)
        composeRule.onNodeWithTag("rooms_firebase_signin_btn").assertIsNotEnabled()
        composeRule.onNodeWithTag("rooms_firebase_fcm_btn").assertIsNotEnabled()
    }

    @Test
    fun phase11ADevStudioSetupWizardAndServiceWorkWithoutCrash() = kotlinx.coroutines.test.runTest {
        val ctx = ApplicationProvider.getApplicationContext<Context>()

        // 1. Foreground service notification builds cleanly
        val fgNotif = TeenaDevStudioService.buildOngoingNotification(ctx, "Downloading rootfs 50%")
        assertNotNull(fgNotif)

        // 2. DevStudioEngine inspects nativeLibraryDir gracefully (no crash when libproot.so absent),
        // enforces sandbox boundaries, and runs autoRepair()
        val engine = DevStudioEngine(ctx, OkHttpClient())
        val initial = engine.state.value
        assertEquals(DevStudioPhase.UNINSTALLED, initial.phase)
        assertFalse(initial.nativeBinaries.hasProot)
        assertTrue(engine.createSandboxFile("hello_test.py", "print('hi')").isSuccess)
        assertTrue(engine.createSandboxFile("../escape.py", "nope").isFailure)

        val repairRes = engine.autoRepair()
        assertTrue(repairRes.isSuccess)
        assertTrue(engine.state.value.bridgeStatus.isRunning)
        val pingRes = engine.pingBridge()
        assertTrue(pingRes.isSuccess)

        // Phase 11: sandbox CRUD + built-in terminal commands
        val touchRes = engine.runSandboxCommand("touch demo.py").getOrThrow()
        assertEquals(0, touchRes.exitCode)
        engine.saveSandboxFile("demo.py", "print('phase11')\n").getOrThrow()
        val catRes = engine.runSandboxCommand("cat demo.py").getOrThrow()
        assertEquals(0, catRes.exitCode)
        assertTrue(catRes.output.contains("phase11"))
        val envRes = engine.runSandboxCommand("env").getOrThrow()
        assertTrue(envRes.output.contains("Phase 11"))

        engine.stopBridge()
        engine.killAllProcesses()

        // 3. Navigate via Hub -> Dev Studio Home -> Engine Settings & Project Workspace tabs
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_hub").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hub_grid").performScrollToNode(hasTestTag("hub_tile_dev_studio"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hub_tile_dev_studio").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("dev_studio_status_pill").assertIsDisplayed()
        composeRule.onNodeWithTag("dev_studio_home_engine_chip").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("dev_studio_install_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("dev_studio_repair_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("dev_studio_kill_btn").assertIsDisplayed()

        composeRule.onNodeWithTag("dev_studio_settings_sheet_list").performScrollToNode(hasTestTag("dev_studio_proot_pill"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dev_studio_proot_pill").assertTextContains("SANDBOX FALLBACK", substring = true)

        composeRule.onNodeWithTag("dev_studio_settings_sheet_list").performScrollToNode(hasTestTag("dev_studio_bridge_toggle_btn"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dev_studio_bridge_toggle_btn").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodes(hasTestTag("dev_studio_bridge_pill") and hasText("LISTENING", substring = true))
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("dev_studio_bridge_pill").assertTextContains("LISTENING", substring = true)
        composeRule.onNodeWithText("Close").performClick()
        composeRule.waitForIdle()

        // Enter Active Sandbox Project -> Chat tab (AI Co-Pilot) -> Files tab (Create + Terminal) -> Code tab (Editor)
        composeRule.onNodeWithTag("dev_studio_home_list").performScrollToNode(hasTestTag("dev_studio_home_resume_card"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dev_studio_resume_active_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dev_studio_ai_card").assertIsDisplayed()
        composeRule.onNodeWithTag("dev_studio_router_pill").assertIsDisplayed()

        composeRule.onNodeWithTag("dev_studio_tab_files").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dev_studio_create_file_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dev_studio_workspace_file_sandbox_test.py").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("dev_studio_tab_content_files").performScrollToNode(hasTestTag("dev_studio_terminal_card"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dev_studio_term_preset_ls").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodes(hasTestTag("dev_studio_terminal_output") and hasText("sandbox_test.py", substring = true))
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("dev_studio_terminal_output").assertTextContains("sandbox_test.py", substring = true)

        composeRule.onNodeWithTag("dev_studio_tab_code").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dev_studio_editor_title").performScrollTo().assertTextContains("sandbox_test.py", substring = true)
    }

    @Test
    fun routerUiShowsPillInChatAndStrategyChipsInSettings() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_chat").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("chat_router_pill").assertIsDisplayed()
        composeRule.onNodeWithTag("chat_router_pill").assertTextContains("BALANCED", substring = true)
        composeRule.onNodeWithTag("chat_router_pill").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodes(hasTestTag("chat_router_pill") and hasText("COST FIRST", substring = true))
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("chat_router_pill").assertTextContains("COST FIRST", substring = true)

        composeRule.onNodeWithTag("nav_hub").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hub_grid").performScrollToNode(hasTestTag("hub_tile_settings"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hub_tile_settings").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("settings_router_strategy_quality_first"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_router_strategy_quality_first").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodes(hasTestTag("settings_router_strategy_quality_first") and isSelected())
                .fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("nav_chat").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodes(hasTestTag("chat_router_pill") and hasText("QUALITY FIRST", substring = true))
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("chat_router_pill").assertTextContains("QUALITY FIRST", substring = true)
    }

    @Test
    fun devStudioGeminiErrorRetrySettingsTestAndActiveStopButtonWorkCleanly() {
        composeRule.waitForIdle()
        // 1. Red STOP button stays hidden at idle
        composeRule.onNodeWithTag("emergency_stop_btn").assertDoesNotExist()

        // 2. Active Dev Studio Ask with no API key fails cleanly in Hinglish with Retry (never Wikipedia/Offline Knowledge Retrieval)
        composeRule.onNodeWithTag("nav_hub").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hub_grid").performScrollToNode(hasTestTag("hub_tile_dev_studio"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hub_tile_dev_studio").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("dev_studio_home_list").performScrollToNode(hasTestTag("dev_studio_home_resume_card"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dev_studio_resume_active_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dev_studio_tab_content_chat").performScrollToNode(hasTestTag("dev_studio_ai_card"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dev_studio_ai_prompt_input").performScrollTo().performTextInput("hi")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dev_studio_ai_run_btn").performScrollTo().performClick()

        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodes(hasTestTag("dev_studio_ai_error_text")).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("dev_studio_ai_error").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("dev_studio_ai_error_text").performScrollTo().assertTextContains("Gemini is not available", substring = true)
        composeRule.onNodeWithTag("dev_studio_ai_error_text").assertTextContains("API key set nahi hai", substring = true)
        composeRule.onNodeWithTag("dev_studio_ai_retry_btn").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("dev_studio_ai_output").assertDoesNotExist()

        // Return to Dev Studio Home so Teena bottom nav is visible, then visit Settings
        composeRule.onNodeWithTag("dev_studio_project_back_btn").performClick()
        composeRule.waitForIdle()

        // 3. Settings shows configurable Gemini model field and "Test Gemini" button
        composeRule.onNodeWithTag("nav_hub").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hub_grid").performScrollToNode(hasTestTag("hub_tile_settings"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hub_tile_settings").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("settings_gemini_model_input"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_gemini_model_input").assertTextContains("gemini-2.5-flash", substring = true)
        composeRule.onNodeWithTag("settings_test_gemini_btn").performScrollTo().performClick()

        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodes(hasTestTag("settings_test_gemini_result") and hasText("Gemini is not available", substring = true))
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("settings_test_gemini_result").performScrollTo().assertTextContains("Raw:", substring = true)

        // 4. Red STOP button appears while an active request/process runs and cancels + resets UI when clicked
        composeRule.onNodeWithTag("nav_hub").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hub_grid").performScrollToNode(hasTestTag("hub_tile_dev_studio"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hub_tile_dev_studio").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dev_studio_home_list").performScrollToNode(hasTestTag("dev_studio_home_resume_card"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dev_studio_resume_active_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dev_studio_tab_files").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dev_studio_tab_content_files").performScrollToNode(hasTestTag("dev_studio_terminal_input"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dev_studio_terminal_input").performScrollTo().performTextInput("sleep 10")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dev_studio_terminal_run_btn").performScrollTo().performClick()

        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodes(hasTestTag("emergency_stop_btn") and hasText("STOP", substring = true))
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("emergency_stop_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodes(hasTestTag("emergency_stop_btn")).fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithTag("emergency_stop_btn").assertDoesNotExist()
    }

    @Test
    fun phase11DDevStudioApkBuildUiSettingsKeystoreZipAndVoiceIntentWorkCleanly() = kotlinx.coroutines.test.runTest {
        val ctx = ApplicationProvider.getApplicationContext<Context>()

        // 1. Voice/chat command "apk banao" maps cleanly to BUILD_APK local action
        val offline = OfflineCapabilitiesEngine(ctx)
        val intent = offline.evaluateLocalCommandOrKnowledge("apk banao", emptyList(), emptyList())
        assertTrue(intent.handledLocally)
        assertEquals("BUILD_APK", intent.actionKey)

        // 2. DevApkBuildManager: scaffold project, low-memory gradle.properties, pure-Java PKCS12 keystore & Zip-Slip defense
        val vault = KeystoreSecretVault(ctx)
        val mgr = DevApkBuildManager(ctx, vault)
        val ws = java.io.File(ctx.filesDir, "test_ws_apk_${System.currentTimeMillis()}").apply { mkdirs() }
        try {
            mgr.ensureAndroidGradleProjectInWorkspace(ws, appName = "TestApp", versionCode = 3, versionName = "1.0.3")
            assertTrue(java.io.File(ws, ".github/workflows/build.yml").exists())
            assertTrue(java.io.File(ws, "app/build.gradle.kts").readText().contains("versionCode = 3"))

            val props = mgr.applyLowMemoryGradleProperties(ws)
            assertTrue(props.readText().contains("org.gradle.daemon=false"))
            assertTrue(props.readText().contains("org.gradle.jvmargs=-Xmx1g"))

            val ksStatus = mgr.ensureProjectSigningKeystore().getOrThrow()
            assertTrue(ksStatus.isGenerated)
            assertTrue(ksStatus.sizeBytes > 100L)
            assertTrue(ksStatus.certSha256.contains(":"))

            val evilZip = java.io.File(ws, "evil.zip")
            java.util.zip.ZipOutputStream(java.io.FileOutputStream(evilZip)).use { zos ->
                zos.putNextEntry(java.util.zip.ZipEntry("../../evil.apk"))
                zos.write(byteArrayOf(0x50, 0x4B, 0x03, 0x04) + ByteArray(200))
                zos.closeEntry()
            }
            // Safe basename extraction lands inside canonicalOut without escaping
            val safeExtract = mgr.extractApkFromArtifactZip(evilZip, 999L)
            assertTrue(safeExtract.isSuccess)
            val extracted = safeExtract.getOrThrow()
            assertTrue(extracted.apkFile.canonicalPath.startsWith(mgr.apkBuildsDirectory().canonicalPath))
        } finally {
            ws.deleteRecursively()
        }

        // 3. UI check: Dev Studio Home -> Project -> Build APK button, Export/GitHub config + Test Token, Files Keystore & History
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_hub").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hub_grid").performScrollToNode(hasTestTag("hub_tile_dev_studio"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hub_tile_dev_studio").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("dev_studio_home_list").performScrollToNode(hasTestTag("dev_studio_home_resume_card"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dev_studio_resume_active_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dev_studio_build_apk_btn").assertIsDisplayed()

        composeRule.onNodeWithTag("dev_studio_more_menu_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dev_studio_menu_export").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("dev_studio_gh_toggle_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dev_studio_gh_test_btn").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("dev_studio_gh_test_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodes(hasTestTag("dev_studio_gh_test_result")).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("dev_studio_gh_test_result").performScrollTo().assertTextContains("token", substring = true, ignoreCase = true)
        composeRule.onNodeWithText("Done").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("dev_studio_tab_files").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dev_studio_tab_content_files").performScrollToNode(hasTestTag("dev_studio_keystore_card"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dev_studio_keystore_card").assertIsDisplayed()
        composeRule.onNodeWithTag("dev_studio_tab_content_files").performScrollToNode(hasTestTag("dev_studio_build_history_card"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dev_studio_build_history_card").assertIsDisplayed()

        composeRule.onNodeWithTag("dev_studio_project_back_btn").performClick()
        composeRule.waitForIdle()

        // 4. Settings shows GitHub Username, Repo, Token, and Test token button
        composeRule.onNodeWithTag("nav_hub").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hub_grid").performScrollToNode(hasTestTag("hub_tile_settings"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hub_tile_settings").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("settings_github_owner_input"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_github_owner_input").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_test_github_token_btn").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun phase1DevStudioHomeCardsNewProjectModalAndProjectTabsWorkCleanly() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_hub").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hub_grid").performScrollToNode(hasTestTag("hub_tile_dev_studio"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hub_tile_dev_studio").performClick()
        composeRule.waitForIdle()

        // 4 Big Home Cards
        composeRule.onNodeWithTag("dev_studio_home_card_build").assertIsDisplayed()
        composeRule.onNodeWithTag("dev_studio_home_card_chat").assertIsDisplayed()
        composeRule.onNodeWithTag("dev_studio_home_list").performScrollToNode(hasTestTag("dev_studio_home_card_gallery"))
        composeRule.onNodeWithTag("dev_studio_home_card_gallery").assertIsDisplayed()
        composeRule.onNodeWithTag("dev_studio_home_card_projects").assertIsDisplayed()

        // 1-Question New Project Modal (Web app vs Android app)
        composeRule.onNodeWithTag("dev_studio_home_card_build").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dev_studio_new_project_modal").assertIsDisplayed()
        composeRule.onNodeWithTag("dev_studio_new_project_name_input").performTextInput("Kiran Store")
        composeRule.onNodeWithTag("dev_studio_new_project_web_btn").performClick()
        composeRule.waitForIdle()

        // Project Top Bar & Bottom Tabs
        composeRule.onNodeWithTag("dev_studio_project_title").assertTextContains("Kiran Store", substring = true)
        composeRule.onNodeWithTag("dev_studio_top_run_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("dev_studio_build_apk_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("dev_studio_model_chip").assertIsDisplayed()

        composeRule.onNodeWithTag("dev_studio_tab_chat").assertIsDisplayed()
        composeRule.onNodeWithTag("dev_studio_tab_preview").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dev_studio_web_preview_card").assertIsDisplayed()

        composeRule.onNodeWithTag("dev_studio_tab_code").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dev_studio_code_editor_card").assertIsDisplayed()

        composeRule.onNodeWithTag("dev_studio_tab_files").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dev_studio_workspace_card").assertIsDisplayed()

        // Overflow Menu (Versions, Export, Settings)
        composeRule.onNodeWithTag("dev_studio_more_menu_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dev_studio_menu_versions").assertIsDisplayed()
        composeRule.onNodeWithTag("dev_studio_menu_export").assertIsDisplayed()
        composeRule.onNodeWithTag("dev_studio_menu_settings").assertIsDisplayed()
    }

    @Test
    fun phase13ShortsCreatorNavigationPreviewSceneEditingAndGeminiErrorFlowWorkCleanly() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()

        // 1. Offline voice/chat command "shorts banao" maps to OPEN_SHORTS
        val offline = OfflineCapabilitiesEngine(ctx)
        val intent = offline.evaluateLocalCommandOrKnowledge("shorts banao", emptyList(), emptyList())
        assertTrue(intent.handledLocally)
        assertEquals("OPEN_SHORTS", intent.actionKey)

        // 2. Navigate via Hub -> Shorts Creator
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_hub").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hub_grid").performScrollToNode(hasTestTag("hub_tile_shorts_creator"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hub_tile_shorts_creator").performClick()
        composeRule.waitForIdle()

        // 3. 9:16 preview stage & play control render cleanly
        composeRule.onNodeWithTag("shorts_preview_stage").assertIsDisplayed()
        composeRule.onNodeWithTag("shorts_preview_play_btn").performScrollTo().assertIsDisplayed()

        // 4. Generate script with no Gemini key shows clear Hinglish error + Retry button
        composeRule.onNodeWithTag("shorts_creator_list").performScrollToNode(hasTestTag("shorts_topic_input"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("shorts_topic_input").performScrollTo().performTextInput("3 AI Productivity Hacks")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("shorts_generate_script_btn").performScrollTo().performClick()

        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodes(hasTestTag("shorts_script_error_text")).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("shorts_script_error_text").performScrollTo()
            .assertTextContains("Gemini is not available", substring = true)
        composeRule.onNodeWithTag("shorts_script_retry_btn").performScrollTo().assertIsDisplayed()

        // 5. Add a scene and verify scene chip 4 appears + Export button is accessible
        composeRule.onNodeWithTag("shorts_creator_list").performScrollToNode(hasTestTag("shorts_add_scene_btn"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("shorts_add_scene_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("shorts_scene_chip_4").assertIsDisplayed()

        composeRule.onNodeWithTag("shorts_creator_list").performScrollToNode(hasTestTag("shorts_export_mp4_btn"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("shorts_export_mp4_btn").assertIsDisplayed()
    }

    @Test
    fun phase2DevStudioBuilderMultiFileVersioningAndPreviewQuickEditWorkCleanly() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val engine = DevStudioEngine(ctx, OkHttpClient())
        val ws = engine.workspaceDirectory()
        val proj = com.example.ui.viewmodel.DevStudioProjectSummary(
            id = "proj_phase2_test",
            name = "Phase2 Shop",
            type = com.example.ui.viewmodel.DevStudioProjectType.WEB_APP,
            entryFile = "projects/proj_phase2_test/index.html",
            updatedAtMillis = System.currentTimeMillis(),
            subtitle = "Test web app",
            folderPrefix = "projects/proj_phase2_test"
        )

        // 1. Parse multi-file AI response & block unsafe traversal
        val aiOutput = """
            Mainne dark theme landing page aur styles banaye hain.
            === FILE: index.html ===
            ```html
            <!DOCTYPE html><html><body><h1>Shop v1</h1></body></html>
            ```
            === FILE: ../../evil.js ===
            ```js
            alert('bad')
            ```
        """.trimIndent()
        val parsed = com.example.system.DevStudioBuilderEngine.parseGeneratedFilesFromAiReply(
            rawReply = aiOutput,
            project = proj,
            defaultTargetFile = proj.entryFile
        )
        assertEquals(1, parsed.size)
        assertEquals("projects/proj_phase2_test/index.html", parsed.first().relativePath)

        // 2. Apply v1 and v2 with immutable snapshots & restore v1
        val v1 = com.example.system.DevStudioBuilderEngine.applyChangesWithImmutableVersion(
            workspaceRoot = ws,
            projectId = proj.id,
            promptSummary = "Create Shop v1",
            modelUsed = "test-model",
            changes = parsed,
            devEngine = engine
        ).getOrThrow()
        assertEquals(1, v1.versionNumber)
        assertTrue(engine.readSandboxFile(proj.entryFile).getOrThrow().contains("Shop v1"))

        val v2 = com.example.system.DevStudioBuilderEngine.applyChangesWithImmutableVersion(
            workspaceRoot = ws,
            projectId = proj.id,
            promptSummary = "Upgrade Shop v2",
            modelUsed = "test-model",
            changes = listOf(
                com.example.system.DevStudioParsedFileChange(
                    proj.entryFile,
                    "<!DOCTYPE html><html><body><h1>Shop v2</h1></body></html>"
                )
            ),
            devEngine = engine
        ).getOrThrow()
        assertEquals(2, v2.versionNumber)
        assertTrue(v2.fileSnapshots.first().previousContent!!.contains("Shop v1"))

        val restored = com.example.system.DevStudioBuilderEngine.restoreVersion(
            workspaceRoot = ws,
            projectId = proj.id,
            versionId = v1.versionId,
            devEngine = engine
        ).getOrThrow()
        assertEquals(3, restored.versionNumber)
        assertTrue(engine.readSandboxFile(proj.entryFile).getOrThrow().contains("Shop v1"))

        // 3. UI check: Web app Auto-Preview chip, Preview quick-edit bar, and Playground system prompt
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_hub").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hub_grid").performScrollToNode(hasTestTag("hub_tile_dev_studio"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hub_tile_dev_studio").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("dev_studio_home_card_build").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dev_studio_new_project_name_input").performTextInput("Billing Mini")
        composeRule.onNodeWithTag("dev_studio_new_project_web_btn").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("dev_studio_auto_preview_chip").assertIsDisplayed()
        composeRule.onNodeWithTag("dev_studio_tab_preview").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dev_studio_tab_content_preview")
            .performScrollToNode(hasTestTag("dev_studio_preview_quick_edit_card"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dev_studio_preview_quick_edit_input").assertIsDisplayed()
        composeRule.onNodeWithTag("dev_studio_preview_quick_edit_btn").assertIsDisplayed()

        // Navigate back Home -> Playground Chat -> verify System Prompt chip & input
        composeRule.onNodeWithTag("dev_studio_project_back_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dev_studio_home_card_chat").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dev_studio_tab_content_chat")
            .performScrollToNode(hasTestTag("dev_studio_ai_card"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dev_studio_sys_prompt_chip").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dev_studio_playground_sys_prompt").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun phase3DevStudioVersionsDiffCheckpointZipExportAndProjectManagementWorkCleanly() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val engine = DevStudioEngine(ctx, OkHttpClient())
        val ws = engine.workspaceDirectory()

        // 1. Line diff calculation
        val diff = com.example.system.DevStudioExportAndDiff.computeLineDiff(
            previous = "line A\nline B\nline C",
            current = "line A\nline B updated\nline C\nline D"
        )
        assertEquals(2, diff.addedCount)
        assertEquals(1, diff.removedCount)
        assertTrue(diff.lines.any { it.marker == '+' && it.text == "line B updated" })
        assertTrue(diff.lines.any { it.marker == '-' && it.text == "line B" })

        // 2. Real project ZIP export excluding .teena_versions & binaries
        val proj = com.example.ui.viewmodel.DevStudioProjectSummary(
            id = "proj_phase3_zip",
            name = "Zip Demo App",
            type = com.example.ui.viewmodel.DevStudioProjectType.WEB_APP,
            entryFile = "projects/proj_phase3_zip/index.html",
            updatedAtMillis = System.currentTimeMillis(),
            subtitle = "Test zip",
            folderPrefix = "projects/proj_phase3_zip"
        )
        engine.createSandboxFile("projects/proj_phase3_zip/index.html", "<html><body>Hi</body></html>").getOrThrow()
        engine.createSandboxFile("projects/proj_phase3_zip/app.js", "console.log('ok');").getOrThrow()
        engine.createSandboxFile(".teena_versions/proj_phase3_zip/versions.json", "[]").getOrThrow()

        val zipRes = com.example.system.DevStudioExportAndDiff.exportProjectToZip(ctx, ws, proj).getOrThrow()
        assertEquals(2, zipRes.includedFilesCount)
        assertTrue(zipRes.zipFile.exists())
        val zipEntries = mutableListOf<String>()
        java.util.zip.ZipInputStream(java.io.FileInputStream(zipRes.zipFile)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                zipEntries.add(entry.name)
                entry = zis.nextEntry
            }
        }
        assertTrue("index.html" in zipEntries)
        assertTrue("app.js" in zipEntries)
        assertFalse(zipEntries.any { it.contains(".teena_versions") })

        // 3. UI check: New Web Project -> Versions Checkpoint + Diff -> Export ZIP
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_hub").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hub_grid").performScrollToNode(hasTestTag("hub_tile_dev_studio"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hub_tile_dev_studio").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("dev_studio_home_card_build").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dev_studio_new_project_name_input").performTextInput("Export App")
        composeRule.onNodeWithTag("dev_studio_new_project_web_btn").performClick()
        composeRule.waitForIdle()

        // Versions -> Save Checkpoint -> View Diff
        composeRule.onNodeWithTag("dev_studio_more_menu_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dev_studio_menu_versions").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dev_studio_versions_modal").assertIsDisplayed()
        composeRule.onNodeWithTag("dev_studio_save_checkpoint_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodes(hasTestTag("dev_studio_version_diff_btn_1")).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("dev_studio_version_diff_btn_1").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dev_studio_version_diff_box_1").assertIsDisplayed()
        composeRule.onNodeWithText("Close").performClick()
        composeRule.waitForIdle()

        // Export -> Export ZIP
        composeRule.onNodeWithTag("dev_studio_more_menu_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dev_studio_menu_export").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dev_studio_export_modal").assertIsDisplayed()
        composeRule.onNodeWithTag("dev_studio_export_zip_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodes(hasTestTag("dev_studio_zip_export_status")).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("dev_studio_zip_export_status").assertTextContains(".zip", substring = true)
    }

    @Test
    fun phase4DevStudioMultimodalSketchMicPlanPipelineAndPlaygroundControlsWorkCleanly() {
        // 1. Plan extraction & contextual prompt with multimodal attachment
        val aiSample = """
            ### Plan
            - Dark card layout with neon cyan accents
            - Real JS timer and reset handler

            ```html
            <!DOCTYPE html><html><body><h1>App</h1></body></html>
            ```
        """.trimIndent()
        val bullets = com.example.system.DevStudioBuilderEngine.extractPlanBullets(aiSample)
        assertEquals(2, bullets.size)
        assertTrue(bullets[0].contains("Dark card layout"))

        val proj = com.example.ui.viewmodel.DevStudioProjectSummary(
            id = "proj_p4",
            name = "Phase4 Web",
            type = com.example.ui.viewmodel.DevStudioProjectType.WEB_APP,
            entryFile = "projects/proj_p4/index.html",
            updatedAtMillis = 0L,
            subtitle = "Test"
        )
        val builtPrompt = com.example.system.DevStudioBuilderEngine.buildContextualPrompt(
            userPrompt = "Build from sketch",
            project = proj,
            activeFile = proj.entryFile,
            currentFileContent = "",
            recentHistory = emptyList(),
            attachedImageLabel = "UI Sketch",
            attachedFileName = "spec.txt",
            attachedFileSnippet = "Must include dark toggle"
        )
        assertTrue(builtPrompt.contains("UI Sketch"))
        assertTrue(builtPrompt.contains("spec.txt"))
        assertTrue(builtPrompt.contains("Must include dark toggle"))

        // 2. Navigate to Dev Studio -> Build Web App -> Example chip + Sketch Attach + Clear + Mic
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_hub").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hub_grid").performScrollToNode(hasTestTag("hub_tile_dev_studio"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hub_tile_dev_studio").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("dev_studio_home_card_build").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dev_studio_new_project_name_input").performTextInput("Multimodal App")
        composeRule.onNodeWithTag("dev_studio_new_project_web_btn").performClick()
        composeRule.waitForIdle()

        // Example chip "Todo app" & Mic button & "+" Attach menu -> Sketch
        composeRule.onNodeWithTag("dev_studio_tab_content_chat")
            .performScrollToNode(hasTestTag("dev_studio_ai_card"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dev_studio_example_chip_todo_app").performScrollTo()
        composeRule.onNodeWithTag("dev_studio_example_chip_todo_app").assertIsDisplayed()
        composeRule.onNodeWithTag("dev_studio_ai_run_btn").performScrollTo()
        composeRule.onNodeWithTag("dev_studio_ai_mic_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("dev_studio_ai_attach_btn").performScrollTo()
        composeRule.onNodeWithTag("dev_studio_ai_attach_btn").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("dev_studio_attach_photo_item").performScrollTo()
        composeRule.onNodeWithTag("dev_studio_attach_photo_item").assertIsDisplayed()
        composeRule.onNodeWithTag("dev_studio_attach_file_item").performScrollTo()
        composeRule.onNodeWithTag("dev_studio_attach_file_item").assertIsDisplayed()
        composeRule.onNodeWithTag("dev_studio_attach_camera_item").performScrollTo()
        composeRule.onNodeWithTag("dev_studio_attach_camera_item").assertIsDisplayed()
        composeRule.onNodeWithTag("dev_studio_attach_sketch_item").performScrollTo()
        composeRule.onNodeWithTag("dev_studio_attach_sketch_item").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("dev_studio_sketch_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("dev_studio_sketch_attach_btn").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("dev_studio_attachment_bar").performScrollTo()
        composeRule.onNodeWithTag("dev_studio_attachment_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("dev_studio_clear_attachment_btn").performClick()
        composeRule.waitForIdle()
        assertEquals(
            0,
            composeRule.onAllNodes(hasTestTag("dev_studio_attachment_bar")).fetchSemanticsNodes().size
        )

        // 3. Playground Temperature chips
        composeRule.onNodeWithTag("dev_studio_project_back_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dev_studio_home_card_chat").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dev_studio_tab_content_chat")
            .performScrollToNode(hasTestTag("dev_studio_ai_card"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dev_studio_temp_chip_creative").performScrollTo()
        composeRule.onNodeWithTag("dev_studio_temp_chip_creative").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dev_studio_ai_decision_text").performScrollTo()
        composeRule.onNodeWithTag("dev_studio_ai_decision_text").assertTextContains("temp 1.2", substring = true)
    }
}
