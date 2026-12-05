package io.appfactory.axlelog.platform

/**
 * Strict tenant boundary identifier for AxleLog inside Firebase project `fleet-01-maani`.
 * AxleLog uses dedicated Auth tenant `axlelog-ywrox` and named Firestore database `axlelog`,
 * never sharing local storage, config, or Firestore collections with sibling apps.
 */
object TenantConfig {
    const val APP_TENANT_ID: String = "axlelog"
    const val SCHEMA_VERSION: Int = 1
}
