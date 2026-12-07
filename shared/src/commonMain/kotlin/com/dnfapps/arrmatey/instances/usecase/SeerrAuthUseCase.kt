package com.dnfapps.arrmatey.instances.usecase

import com.dnfapps.arrmatey.arr.api.client.HttpClientFactory
import com.dnfapps.arrmatey.database.EncryptedString
import com.dnfapps.arrmatey.instances.model.Instance
import com.dnfapps.arrmatey.instances.model.InstanceHeader
import com.dnfapps.arrmatey.instances.model.InstanceType
import com.dnfapps.arrmatey.instances.model.SeerrAuthType
import com.dnfapps.arrmatey.instances.model.TlsTrustMode
import com.dnfapps.arrmatey.seerr.api.client.SeerrClientImpl
import com.dnfapps.arrmatey.seerr.api.model.QuickConnectCheckResponse
import com.dnfapps.arrmatey.seerr.api.model.QuickConnectInitiateResponse
import com.dnfapps.arrmatey.seerr.api.model.SeerrAuthResult
import com.dnfapps.networking.NetworkResult

class SeerrAuthUseCase(
    private val httpClientFactory: HttpClientFactory,
) {
    private fun createClient(
        url: String,
        headers: List<InstanceHeader>,
        tlsTrustMode: TlsTrustMode = TlsTrustMode.SystemDefault,
        customCaCertificate: String? = null,
    ): SeerrClientImpl {
        val tempInstance =
            Instance(
                type = InstanceType.Seerr,
                label = "SeerrAuth",
                url = url.trimEnd('/'),
                apiKey = EncryptedString(""),
                headers = headers,
                seerrAuthType = SeerrAuthType.Local,
                tlsTrustMode = tlsTrustMode,
                customCaCertificate = customCaCertificate,
            )
        val httpClient = httpClientFactory.create(tempInstance)
        return SeerrClientImpl(tempInstance, httpClient)
    }

    suspend fun loginLocal(
        url: String,
        headers: List<InstanceHeader>,
        email: String,
        password: String,
        tlsTrustMode: TlsTrustMode = TlsTrustMode.SystemDefault,
        customCaCertificate: String? = null,
    ): NetworkResult<SeerrAuthResult> = createClient(url, headers, tlsTrustMode, customCaCertificate).loginLocal(email, password)

    suspend fun loginPlex(
        url: String,
        headers: List<InstanceHeader>,
        authToken: String,
        tlsTrustMode: TlsTrustMode = TlsTrustMode.SystemDefault,
        customCaCertificate: String? = null,
    ): NetworkResult<SeerrAuthResult> = createClient(url, headers, tlsTrustMode, customCaCertificate).loginPlex(authToken)

    suspend fun loginJellyfin(
        url: String,
        headers: List<InstanceHeader>,
        username: String,
        password: String,
        tlsTrustMode: TlsTrustMode = TlsTrustMode.SystemDefault,
        customCaCertificate: String? = null,
    ): NetworkResult<SeerrAuthResult> = createClient(url, headers, tlsTrustMode, customCaCertificate).loginJellyfin(username, password)

    suspend fun initiateJellyfinQuickConnect(
        url: String,
        headers: List<InstanceHeader>,
        tlsTrustMode: TlsTrustMode = TlsTrustMode.SystemDefault,
        customCaCertificate: String? = null,
    ): NetworkResult<QuickConnectInitiateResponse> = createClient(url, headers, tlsTrustMode, customCaCertificate).initiateJellyfinQuickConnect()

    suspend fun checkJellyfinQuickConnect(
        url: String,
        headers: List<InstanceHeader>,
        secret: String,
        tlsTrustMode: TlsTrustMode = TlsTrustMode.SystemDefault,
        customCaCertificate: String? = null,
    ): NetworkResult<QuickConnectCheckResponse> = createClient(url, headers, tlsTrustMode, customCaCertificate).checkJellyfinQuickConnect(secret)

    suspend fun authenticateJellyfinQuickConnect(
        url: String,
        headers: List<InstanceHeader>,
        secret: String,
        tlsTrustMode: TlsTrustMode = TlsTrustMode.SystemDefault,
        customCaCertificate: String? = null,
    ): NetworkResult<SeerrAuthResult> = createClient(url, headers, tlsTrustMode, customCaCertificate).authenticateJellyfinQuickConnect(secret)
}
