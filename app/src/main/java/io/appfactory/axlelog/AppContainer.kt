package io.appfactory.axlelog

import android.content.Context
import io.appfactory.axlelog.data.local.AxleLogDatabase
import io.appfactory.axlelog.data.preferences.UserPreferencesRepository
import io.appfactory.axlelog.data.repository.AxleLogRepository
import io.appfactory.axlelog.platform.AccountAuthRepository
import io.appfactory.axlelog.platform.CloudSyncRepository
import io.appfactory.axlelog.platform.EntitlementRepository
import io.appfactory.axlelog.platform.InAppReviewHelper
import io.appfactory.axlelog.platform.LocalPreviewEntitlementRepository
import io.appfactory.axlelog.platform.PlatformFactory
import io.appfactory.axlelog.platform.ocr.OcrEngine

/**
 * Lightweight manual dependency injection container for AxleLog.
 */
class AppContainer(private val context: Context, private val useInMemoryDb: Boolean = false) {
    val database: AxleLogDatabase by lazy {
        if (useInMemoryDb) AxleLogDatabase.buildInMemory(context) else AxleLogDatabase.build(context)
    }

    val preferencesRepository: UserPreferencesRepository by lazy {
        UserPreferencesRepository(context)
    }

    val repository: AxleLogRepository by lazy {
        AxleLogRepository(
            context = context,
            db = database,
            prefs = preferencesRepository,
        )
    }

    val entitlementRepository: EntitlementRepository by lazy {
        LocalPreviewEntitlementRepository(context)
    }

    val accountAuthRepository: AccountAuthRepository by lazy {
        PlatformFactory.createAccountAuthRepository(context)
    }

    val cloudSyncRepository: CloudSyncRepository by lazy {
        PlatformFactory.createCloudSyncRepository(context)
    }

    val ocrEngine: OcrEngine by lazy {
        PlatformFactory.createOcrEngine(context)
    }

    val inAppReviewHelper: InAppReviewHelper by lazy {
        PlatformFactory.createInAppReviewHelper()
    }
}
