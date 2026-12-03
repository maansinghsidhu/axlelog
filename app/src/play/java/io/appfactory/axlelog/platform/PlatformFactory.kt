package io.appfactory.axlelog.platform

import android.content.Context
import io.appfactory.axlelog.platform.ocr.OcrEngine
import io.appfactory.axlelog.platform.ocr.PlatformOcrEngine

object PlatformFactory {
    fun createAccountAuthRepository(context: Context): AccountAuthRepository = PlatformAccountAuthRepository(context)

    fun createCloudSyncRepository(context: Context): CloudSyncRepository = PlatformCloudSyncRepository(context)

    fun createOcrEngine(context: Context): OcrEngine = PlatformOcrEngine(context)

    fun createInAppReviewHelper(): InAppReviewHelper = PlatformInAppReviewHelper()
}
