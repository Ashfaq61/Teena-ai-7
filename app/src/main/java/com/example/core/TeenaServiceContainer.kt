package com.example.core

import android.content.Context
import com.example.ai.AiBrainEngine
import com.example.ai.ErrorDoctorEngine
import com.example.ai.ExternalAgentHub
import com.example.ai.LiveSocialTaskDriver
import com.example.ai.LyriaMusicEngine
import com.example.ai.MultiAgentOrchestrator
import com.example.ai.OfflineCapabilitiesEngine
import com.example.ai.Router
import com.example.ai.SafeToolInterpreter
import com.example.ai.ScreenVisionAgentEngine
import com.example.ai.SocialTaskEngine
import com.example.ai.TeenaLiveKitRoomController
import com.example.ai.ToolCreationPipelineEngine
import com.example.ai.VoiceRoomConnectorEngine
import com.example.ai.WebsiteForgeEngine
import com.example.core.security.EmergencyStopController
import com.example.core.security.KeystoreSecretVault
import com.example.core.security.OriginalCodeVaultManager
import com.example.data.local.TeenaDatabase
import com.example.data.local.TeenaPreferences
import com.example.data.remote.GitHubActionsBuildClient
import com.example.data.remote.TeenaNetworkClients
import com.example.system.ApkBuildEngine
import com.example.system.CameraMediaEngine
import com.example.system.DevApkBuildManager
import com.example.system.DevStudioEngine
import com.example.system.DocumentKnowledgeEngine
import com.example.system.MapsLocationEngine
import com.example.system.PermissionStatusManager
import com.example.system.PhoneCallEngine
import com.example.system.SocialAutomationEngine
import com.example.system.TeenaFirebaseBridge
import com.example.system.TeenaSpeechHelper

class TeenaServiceContainer(context: Context) {
    private val appContext = context.applicationContext
    val applicationContext: Context get() = appContext

    val emergencyStopController: EmergencyStopController by lazy { EmergencyStopController() }
    val database: TeenaDatabase by lazy { TeenaDatabase.getInstance(appContext) }
    val preferences: TeenaPreferences by lazy { TeenaPreferences(appContext) }
    val vault: KeystoreSecretVault by lazy { KeystoreSecretVault(appContext) }
    val networkClients: TeenaNetworkClients by lazy {
        TeenaNetworkClients(
            geminiModelDao = database.geminiModelDao(),
            emergencyStopController = emergencyStopController
        )
    }
    val offlineEngine: OfflineCapabilitiesEngine by lazy { OfflineCapabilitiesEngine(appContext) }
    val permissionManager: PermissionStatusManager by lazy { PermissionStatusManager(appContext) }
    val phoneEngine: PhoneCallEngine by lazy { PhoneCallEngine(appContext) }
    val cameraMediaEngine: CameraMediaEngine by lazy { CameraMediaEngine(appContext) }
    val mapsEngine: MapsLocationEngine by lazy { MapsLocationEngine(appContext) }
    val socialEngine: SocialAutomationEngine by lazy { SocialAutomationEngine(appContext) }
    val documentEngine: DocumentKnowledgeEngine by lazy { DocumentKnowledgeEngine(appContext) }
    val apkBuildEngine: ApkBuildEngine by lazy { ApkBuildEngine(appContext) }
    val originalCodeVaultManager: OriginalCodeVaultManager by lazy { OriginalCodeVaultManager(appContext) }
    val voiceRoomConnector: VoiceRoomConnectorEngine by lazy {
        VoiceRoomConnectorEngine(networkClients.httpClient, emergencyStopController)
    }
    val liveKitRoomController: TeenaLiveKitRoomController by lazy {
        TeenaLiveKitRoomController(appContext, emergencyStopController)
    }
    val firebaseBridge: TeenaFirebaseBridge by lazy {
        TeenaFirebaseBridge(appContext)
    }
    val lyriaMusicEngine: LyriaMusicEngine by lazy {
        LyriaMusicEngine(appContext, networkClients.httpClient, emergencyStopController)
    }
    val websiteForgeEngine: WebsiteForgeEngine by lazy {
        WebsiteForgeEngine(appContext)
    }
    val speechHelper: TeenaSpeechHelper by lazy {
        TeenaSpeechHelper(appContext)
    }
    val devStudioEngine: DevStudioEngine by lazy {
        DevStudioEngine(appContext, networkClients.httpClient, emergencyStopController)
    }
    val gitHubActionsBuildClient: GitHubActionsBuildClient by lazy {
        GitHubActionsBuildClient(networkClients.httpClient, emergencyStopController)
    }
    val devApkBuildManager: DevApkBuildManager by lazy {
        DevApkBuildManager(appContext, vault)
    }

    val promptRouter: Router by lazy { Router() }

    val geminiRepository: com.example.ai.GeminiRepository by lazy {
        com.example.ai.GeminiRepository(database, vault, networkClients, offlineEngine, emergencyStopController)
    }

    val errorDoctorEngine: ErrorDoctorEngine by lazy {
        ErrorDoctorEngine(geminiRepository)
    }

    val shortsProjectStore: com.example.system.ShortsProjectStore by lazy {
        com.example.system.ShortsProjectStore(appContext)
    }

    val shortsScriptEngine: com.example.ai.ShortsScriptEngine by lazy {
        com.example.ai.ShortsScriptEngine(geminiRepository)
    }

    val shortsVideoExporter: com.example.system.ShortsVideoExporter by lazy {
        com.example.system.ShortsVideoExporter(appContext, shortsProjectStore)
    }

    val aiBrain: AiBrainEngine by lazy {
        AiBrainEngine(database, vault, networkClients, offlineEngine, emergencyStopController, promptRouter, geminiRepository)
    }

    val externalAgentHub: ExternalAgentHub by lazy {
        ExternalAgentHub(database, vault, networkClients, emergencyStopController)
    }

    val safeToolInterpreter: SafeToolInterpreter by lazy {
        SafeToolInterpreter(networkClients, emergencyStopController)
    }

    val screenVisionAgent: ScreenVisionAgentEngine by lazy {
        ScreenVisionAgentEngine(
            context = appContext,
            db = database,
            aiBrain = aiBrain,
            emergencyStopController = emergencyStopController
        )
    }

    val socialTaskEngine: SocialTaskEngine by lazy {
        SocialTaskEngine(
            db = database,
            emergencyStopController = emergencyStopController,
            driver = LiveSocialTaskDriver(
                context = appContext,
                socialEngine = socialEngine,
                phoneEngine = phoneEngine
            )
        )
    }

    val toolPipelineEngine: ToolCreationPipelineEngine by lazy {
        ToolCreationPipelineEngine(
            db = database,
            aiBrain = aiBrain,
            externalHub = externalAgentHub,
            safeInterpreter = safeToolInterpreter,
            network = networkClients,
            vault = vault,
            prefs = preferences,
            emergencyStopController = emergencyStopController,
            appContext = appContext
        )
    }

    val orchestrator: MultiAgentOrchestrator by lazy {
        MultiAgentOrchestrator(
            db = database,
            aiBrain = aiBrain,
            network = networkClients,
            vault = vault,
            permissionManager = permissionManager,
            offlineEngine = offlineEngine,
            emergencyStopController = emergencyStopController,
            cameraMediaEngine = cameraMediaEngine,
            apkBuildEngine = apkBuildEngine
        )
    }

    companion object {
        @Volatile
        private var sharedInstance: TeenaServiceContainer? = null

        fun getShared(context: Context): TeenaServiceContainer {
            return sharedInstance ?: synchronized(this) {
                sharedInstance ?: TeenaServiceContainer(context.applicationContext).also {
                    sharedInstance = it
                }
            }
        }
    }
}
