package com.dnfapps.arrmatey.arr.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dnfapps.arrmatey.database.EncryptedString
import com.dnfapps.arrmatey.datastore.PreferencesStore
import com.dnfapps.arrmatey.instances.model.Instance
import com.dnfapps.arrmatey.instances.model.InstanceHeader
import com.dnfapps.arrmatey.instances.model.InstanceType
import com.dnfapps.arrmatey.instances.model.SeerrAuthType
import com.dnfapps.arrmatey.instances.model.TlsTrustMode
import com.dnfapps.arrmatey.instances.state.AddInstanceUiState
import com.dnfapps.arrmatey.instances.usecase.CreateInstanceUseCase
import com.dnfapps.arrmatey.instances.usecase.DismissInfoCardUseCase
import com.dnfapps.arrmatey.instances.usecase.PlexAuthUseCase
import com.dnfapps.arrmatey.instances.usecase.SeerrAuthUseCase
import com.dnfapps.arrmatey.instances.usecase.TestNewInstanceConnectionUseCase
import com.dnfapps.arrmatey.utils.isValidUrl
import com.dnfapps.networking.NetworkResult
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Clock

class AddInstanceViewModel(
    private val testNewInstanceConnectionUseCase: TestNewInstanceConnectionUseCase,
    private val createInstanceUseCase: CreateInstanceUseCase,
    private val dismissInfoCardUseCase: DismissInfoCardUseCase,
    private val seerrAuthUseCase: SeerrAuthUseCase,
    private val plexAuthUseCase: PlexAuthUseCase,
    preferencesStore: PreferencesStore,
) : ViewModel() {
    private val _uiState = MutableStateFlow(AddInstanceUiState())
    val uiState: StateFlow<AddInstanceUiState> = _uiState.asStateFlow()

    private var testJob: Job? = null
    private var localTestJob: Job? = null
    private var createJob: Job? = null
    private var initialized: Boolean = false

    init {
        viewModelScope.launch {
            preferencesStore.showInfoCards.collect { map ->
                _uiState.update { it.copy(infoCardMaps = map) }
            }
        }
    }

    private fun cancelActiveTesting() {
        if (_uiState.value.testing || testJob?.isActive == true || createJob?.isActive == true) {
            testJob?.cancel()
            testJob = null
            createJob?.cancel()
            createJob = null
            _uiState.update { it.copy(testing = false, testResult = null) }
        }
        if (_uiState.value.localTesting || localTestJob?.isActive == true) {
            localTestJob?.cancel()
            localTestJob = null
            _uiState.update { it.copy(localTesting = false, localTestResult = null) }
        }
    }

    fun setApiEndpoint(endpoint: String) {
        cancelActiveTesting()
        _uiState.update {
            it
                .copy(
                    apiEndpoint = endpoint,
                    testResult = null,
                    endpointError = false,
                ).validate()
        }
    }

    fun setApiKey(value: String) {
        cancelActiveTesting()
        _uiState.update {
            it
                .copy(
                    apiKey = if (it.noApiKeyRequired) "" else value,
                    testResult = null,
                ).validate()
        }
    }

    fun setNoApiKeyRequired(enabled: Boolean) {
        cancelActiveTesting()
        _uiState.update {
            it
                .copy(
                    noApiKeyRequired = enabled,
                    apiKey = if (enabled) "" else it.apiKey,
                    testResult = null,
                ).validate()
        }
    }

    fun setIsSlowInstance(value: Boolean) {
        cancelActiveTesting()
        _uiState.update { it.copy(isSlowInstance = value, testResult = null).validate() }
    }

    fun setCustomTimeout(value: Long?) {
        cancelActiveTesting()
        _uiState.update { it.copy(customTimeout = value?.takeIf { v -> v > 0L }, testResult = null).validate() }
    }

    fun setInstanceLabel(value: String) {
        cancelActiveTesting()
        _uiState.update {
            it.copy(instanceLabel = value, testResult = null).validate()
        }
    }

    fun updateHeaders(headers: List<InstanceHeader>) {
        cancelActiveTesting()
        _uiState.update {
            it.copy(headers = headers, testResult = null).validate()
        }
    }

    fun setLocalNetworkEnabled(enabled: Boolean) {
        cancelActiveTesting()
        _uiState.update { it.copy(localNetworkEnabled = enabled, localTestResult = null).validate() }
    }

    fun setLocalNetworkUrl(url: String) {
        cancelActiveTesting()
        _uiState.update { it.copy(localNetworkUrl = url, localNetworkUrlError = false, localTestResult = null).validate() }
    }

    fun setLocalNetworkSsid(ssids: List<String>) {
        cancelActiveTesting()
        _uiState.update { it.copy(localNetworkSsids = ssids, localTestResult = null).validate() }
    }

    fun setTlsTrustMode(mode: TlsTrustMode) {
        cancelActiveTesting()
        _uiState.update { it.copy(tlsTrustMode = mode, testResult = null).validate() }
    }

    fun setCustomCaCertificate(pem: String?) {
        cancelActiveTesting()
        _uiState.update { it.copy(customCaCertificate = pem, testResult = null).validate() }
    }

    fun toggleNotificationsEnabled() {
        cancelActiveTesting()
        _uiState.update {
            it.copy(notificationsEnabled = !it.notificationsEnabled)
        }
    }

    fun ensureInitialized(
        initialType: InstanceType,
        isTypeLocked: Boolean,
    ) {
        if (!initialized) {
            initialized = true
            _uiState.update { state ->
                val defaultLabel = state.instanceLabel.ifBlank { initialType.name }
                state.copy(
                    selectedInstanceType = initialType,
                    instanceLabel = defaultLabel,
                ).validate()
            }
        } else if (isTypeLocked && _uiState.value.selectedInstanceType != initialType) {
            selectInstanceType(initialType)
        }
    }

    fun selectInstanceType(type: InstanceType) {
        cancelActiveTesting()
        _uiState.update { state ->
            val defaultNames = InstanceType.entries.map { it.name }.toSet()
            val updatedLabel = if (state.instanceLabel.isBlank() || state.instanceLabel in defaultNames) {
                type.name
            } else {
                state.instanceLabel
            }
            state.copy(
                selectedInstanceType = type,
                instanceLabel = updatedLabel,
                testResult = null,
                localTestResult = null,
            ).validate()
        }
    }

    fun clearForm(type: InstanceType = _uiState.value.selectedInstanceType) {
        cancelActiveTesting()
        quickConnectJob?.cancel()
        quickConnectJob = null
        plexAuthJob?.cancel()
        plexAuthJob = null
        initialized = true
        _uiState.value =
            AddInstanceUiState(
                infoCardMaps = _uiState.value.infoCardMaps,
                selectedInstanceType = type,
                instanceLabel = type.name,
            ).validate()
    }

    fun reset() {
        cancelActiveTesting()
        quickConnectJob?.cancel()
        quickConnectJob = null
        plexAuthJob?.cancel()
        plexAuthJob = null
        initialized = false
        _uiState.value =
            AddInstanceUiState(
                infoCardMaps = _uiState.value.infoCardMaps,
            )
    }

    fun dismissInfoCard(instanceType: InstanceType) {
        dismissInfoCardUseCase(instanceType)
    }

    private var quickConnectJob: Job? = null
    private var plexAuthJob: Job? = null

    fun setSeerrAuthType(type: SeerrAuthType) {
        cancelActiveTesting()
        cancelJellyfinQuickConnect()
        cancelPlexSignIn()
        _uiState.update {
            it.copy(
                seerrAuthType = type,
                authError = null,
                testResult = null,
                plexAuthUrl = null,
                isPlexWaiting = false,
            ).validate()
        }
    }

    fun loginLocal(email: String, pass: String) {
        val state = _uiState.value
        if (!state.apiEndpoint.isValidUrl()) {
            _uiState.update { it.copy(endpointError = true, authError = "Invalid server URL") }
            return
        }
        _uiState.update { it.copy(isAuthenticating = true, authError = null) }
        viewModelScope.launch {
            when (val res = seerrAuthUseCase.loginLocal(state.apiEndpoint, state.headers, email, pass, state.tlsTrustMode, state.customCaCertificate)) {
                is NetworkResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isAuthenticating = false,
                            sessionToken = res.data.sessionToken.orEmpty(),
                            authenticatedUserDisplayName = res.data.user.effectiveDisplayName,
                            authError = null,
                        ).validate()
                    }
                }
                is NetworkResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isAuthenticating = false,
                            authError = res.message ?: "Authentication failed",
                        )
                    }
                }
                is NetworkResult.Loading -> Unit
            }
        }
    }

    fun setPlexToken(token: String) {
        _uiState.update { it.copy(plexToken = token) }
    }

    fun startPlexSignIn(onOpenUrl: ((String) -> Unit)? = null) {
        plexAuthJob?.cancel()
        _uiState.update { it.copy(isPlexWaiting = true, authError = null) }
        plexAuthJob = viewModelScope.launch {
            val clientId = plexAuthUseCase.generateClientIdentifier()
            when (val pinRes = plexAuthUseCase.createPin(clientId)) {
                is NetworkResult.Success -> {
                    val pin = pinRes.data
                    val authUrl = plexAuthUseCase.getAuthUrl(clientId, pin.code)
                    _uiState.update { it.copy(plexAuthUrl = authUrl, isPlexWaiting = true) }
                    onOpenUrl?.invoke(authUrl)
                    var authenticated = false
                    val startTime = Clock.System.now().toEpochMilliseconds()
                    while (!authenticated && (Clock.System.now().toEpochMilliseconds() - startTime < 1_800_000)) {
                        delay(2000)
                        when (val checkRes = plexAuthUseCase.checkPin(pin.id, pin.code, clientId)) {
                            is NetworkResult.Success -> {
                                val token = checkRes.data.authToken
                                if (!token.isNullOrBlank()) {
                                    authenticated = true
                                    _uiState.update {
                                        it.copy(
                                            plexToken = token,
                                            plexAuthUrl = null,
                                            isPlexWaiting = false,
                                        )
                                    }
                                    val currentState = _uiState.value
                                    if (currentState.apiEndpoint.isValidUrl()) {
                                        loginPlex(token)
                                    }
                                    break
                                }
                            }
                            is NetworkResult.Error -> break
                            is NetworkResult.Loading -> Unit
                        }
                    }
                    if (!authenticated) {
                        _uiState.update {
                            it.copy(
                                plexAuthUrl = null,
                                isPlexWaiting = false,
                                authError = "Plex sign in expired or cancelled",
                            )
                        }
                    }
                }
                is NetworkResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isPlexWaiting = false,
                            authError = pinRes.message ?: "Failed to start Plex sign in",
                        )
                    }
                }
                is NetworkResult.Loading -> Unit
            }
        }
    }

    fun cancelPlexSignIn() {
        plexAuthJob?.cancel()
        plexAuthJob = null
        _uiState.update { it.copy(plexAuthUrl = null, isPlexWaiting = false) }
    }

    fun loginPlex(token: String) {
        val state = _uiState.value
        if (!state.apiEndpoint.isValidUrl()) {
            _uiState.update { it.copy(endpointError = true, authError = "Invalid server URL") }
            return
        }
        _uiState.update { it.copy(isAuthenticating = true, authError = null) }
        viewModelScope.launch {
            when (val res = seerrAuthUseCase.loginPlex(state.apiEndpoint, state.headers, token, state.tlsTrustMode, state.customCaCertificate)) {
                is NetworkResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isAuthenticating = false,
                            sessionToken = res.data.sessionToken.orEmpty(),
                            authenticatedUserDisplayName = res.data.user.effectiveDisplayName,
                            authError = null,
                        ).validate()
                    }
                }
                is NetworkResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isAuthenticating = false,
                            authError = res.message ?: "Plex authentication failed",
                        )
                    }
                }
                is NetworkResult.Loading -> Unit
            }
        }
    }

    fun loginJellyfin(username: String, pass: String) {
        val state = _uiState.value
        if (!state.apiEndpoint.isValidUrl()) {
            _uiState.update { it.copy(endpointError = true, authError = "Invalid server URL") }
            return
        }
        _uiState.update { it.copy(isAuthenticating = true, authError = null) }
        viewModelScope.launch {
            when (val res = seerrAuthUseCase.loginJellyfin(state.apiEndpoint, state.headers, username, pass, state.tlsTrustMode, state.customCaCertificate)) {
                is NetworkResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isAuthenticating = false,
                            sessionToken = res.data.sessionToken.orEmpty(),
                            authenticatedUserDisplayName = res.data.user.effectiveDisplayName,
                            authError = null,
                        ).validate()
                    }
                }
                is NetworkResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isAuthenticating = false,
                            authError = res.message ?: "Jellyfin authentication failed",
                        )
                    }
                }
                is NetworkResult.Loading -> Unit
            }
        }
    }

    fun startJellyfinQuickConnect() {
        val state = _uiState.value
        if (!state.apiEndpoint.isValidUrl()) {
            _uiState.update { it.copy(endpointError = true, authError = "Invalid server URL") }
            return
        }
        quickConnectJob?.cancel()
        _uiState.update {
            it.copy(
                isAuthenticating = true,
                authError = null,
                quickConnectCode = null,
                quickConnectSecret = null,
            )
        }
        quickConnectJob = viewModelScope.launch {
            when (val initRes = seerrAuthUseCase.initiateJellyfinQuickConnect(state.apiEndpoint, state.headers, state.tlsTrustMode, state.customCaCertificate)) {
                is NetworkResult.Success -> {
                    val secret = initRes.data.secret
                    _uiState.update {
                        it.copy(
                            quickConnectCode = initRes.data.code,
                            quickConnectSecret = secret,
                        )
                    }
                    var authenticated = false
                    val startTime = Clock.System.now().toEpochMilliseconds()
                    while (!authenticated && (Clock.System.now().toEpochMilliseconds() - startTime < 300_000)) {
                        delay(3000)
                        when (val checkRes = seerrAuthUseCase.checkJellyfinQuickConnect(state.apiEndpoint, state.headers, secret, state.tlsTrustMode, state.customCaCertificate)) {
                            is NetworkResult.Success -> {
                                if (checkRes.data.authenticated) {
                                    authenticated = true
                                    break
                                }
                            }
                            is NetworkResult.Error -> break
                            is NetworkResult.Loading -> Unit
                        }
                    }
                    if (authenticated) {
                        when (val authRes = seerrAuthUseCase.authenticateJellyfinQuickConnect(state.apiEndpoint, state.headers, secret, state.tlsTrustMode, state.customCaCertificate)) {
                            is NetworkResult.Success -> {
                                _uiState.update {
                                    it.copy(
                                        isAuthenticating = false,
                                        sessionToken = authRes.data.sessionToken.orEmpty(),
                                        authenticatedUserDisplayName = authRes.data.user.effectiveDisplayName,
                                        quickConnectCode = null,
                                        quickConnectSecret = null,
                                    ).validate()
                                }
                            }
                            is NetworkResult.Error -> {
                                _uiState.update {
                                    it.copy(
                                        isAuthenticating = false,
                                        authError = "Quick Connect authentication failed",
                                        quickConnectCode = null,
                                        quickConnectSecret = null,
                                    )
                                }
                            }
                            is NetworkResult.Loading -> Unit
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                isAuthenticating = false,
                                authError = "Quick Connect authorization expired or cancelled",
                                quickConnectCode = null,
                                quickConnectSecret = null,
                            )
                        }
                    }
                }
                is NetworkResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isAuthenticating = false,
                            authError = "Failed to initiate Quick Connect",
                        )
                    }
                }
                is NetworkResult.Loading -> Unit
            }
        }
    }

    fun cancelJellyfinQuickConnect() {
        quickConnectJob?.cancel()
        quickConnectJob = null
        _uiState.update {
            it.copy(
                isAuthenticating = false,
                quickConnectCode = null,
                quickConnectSecret = null,
            )
        }
    }

    fun clearAuthSession() {
        cancelJellyfinQuickConnect()
        cancelPlexSignIn()
        _uiState.update {
            it.copy(
                sessionToken = "",
                authenticatedUserDisplayName = null,
                authError = null,
                plexToken = "",
            ).validate()
        }
    }

    fun testConnection(type: InstanceType) {
        val state = _uiState.value
        if (state.testing) return

        testJob = viewModelScope.launch {
            if (!state.apiEndpoint.isValidUrl()) {
                _uiState.update { it.copy(endpointError = true, testing = false) }
                return@launch
            }

            _uiState.update { it.copy(testing = true, endpointError = false) }

            val success =
                testNewInstanceConnectionUseCase(
                    state.apiEndpoint,
                    state.apiKey,
                    type,
                    state.headers,
                    state.noApiKeyRequired,
                    state.sessionToken,
                    state.tlsTrustMode,
                    state.customCaCertificate,
                )

            _uiState.update {
                it
                    .copy(
                        testing = false,
                        testResult = success,
                    ).validate()
            }
        }
    }

    fun testLocalConnection(type: InstanceType) {
        val state = _uiState.value
        if (state.localTesting || state.localNetworkUrl.isBlank()) return

        localTestJob = viewModelScope.launch {
            if (!state.localNetworkUrl.isValidUrl()) {
                _uiState.update { it.copy(localNetworkUrlError = true, localTesting = false) }
                return@launch
            }

            _uiState.update { it.copy(localTesting = true, localNetworkUrlError = false) }

            val success =
                testNewInstanceConnectionUseCase(
                    state.localNetworkUrl,
                    state.apiKey,
                    type,
                    state.headers,
                    state.noApiKeyRequired,
                    state.sessionToken,
                    state.tlsTrustMode,
                    state.customCaCertificate,
                )

            _uiState.update {
                it.copy(
                    localTesting = false,
                    localTestResult = success,
                )
            }
        }
    }

    fun createInstance(type: InstanceType) {
        val s = _uiState.value
        if (s.testing) return

        createJob = viewModelScope.launch {
            if (!s.apiEndpoint.isValidUrl()) {
                _uiState.update { it.copy(endpointError = true, testing = false) }
                return@launch
            }

            _uiState.update { it.copy(testing = true, endpointError = false, testResult = null) }

            val success =
                testNewInstanceConnectionUseCase(
                    s.apiEndpoint,
                    s.apiKey,
                    type,
                    s.headers,
                    s.noApiKeyRequired,
                    s.sessionToken,
                    s.tlsTrustMode,
                    s.customCaCertificate,
                )

            if (!success) {
                _uiState.update {
                    it.copy(
                        testing = false,
                        testResult = false,
                    ).validate()
                }
                return@launch
            }

            val instance =
                Instance(
                    type = type,
                    label = s.instanceLabel,
                    url = s.apiEndpoint.trimEnd('/'),
                    apiKey = EncryptedString(s.apiKey),
                    noApiKeyRequired = s.noApiKeyRequired,
                    slowInstance = s.isSlowInstance,
                    customTimeout = if (s.isSlowInstance) s.customTimeout else null,
                    headers = s.headers.filter { it.key.isNotEmpty() && it.value.isNotEmpty() },
                    localNetworkEnabled = s.localNetworkEnabled,
                    localNetworkEndpoint = s.localNetworkUrl.takeIf { s.localNetworkEnabled && it.isNotBlank() }?.trimEnd('/'),
                    localNetworkSsids = s.localNetworkSsids.filter { it.isNotBlank() },
                    seerrAuthType = s.seerrAuthType,
                    sessionToken = EncryptedString(s.sessionToken),
                    tlsTrustMode = s.tlsTrustMode,
                    customCaCertificate = s.customCaCertificate,
                )

            val result = createInstanceUseCase(instance)
            _uiState.update {
                it.copy(
                    testing = false,
                    testResult = true,
                    createResult = result,
                ).validate()
            }
        }
    }
}
