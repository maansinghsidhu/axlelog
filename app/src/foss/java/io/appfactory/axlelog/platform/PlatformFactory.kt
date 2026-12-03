package io.appfactory.axlelog.platform

import android.content.Context
import io.appfactory.axlelog.platform.ocr.OcrEngine
import io.appfactory.axlelog.platform.ocr.PlatformOcrEngine

object PlatformFactory {
    fun createAccountAuthRepository(@Suppress("unused") context: Context): AccountAuthRepository =
        PlatformAccountAuthRepository()

    fun createCloudSyncRepository(@Suppress("unused") context: Context): CloudSyncRepository =
        PlatformCloudSyncRepository()

    fun createOcrEngine(context: Context): OcrEngine = PlatformOcrEngine(context)

    fun createInAppReviewHelper(): InAppReviewHelper = PlatformInAppReviewHelper()
}
