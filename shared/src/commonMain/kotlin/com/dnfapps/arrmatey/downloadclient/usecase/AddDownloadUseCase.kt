package com.dnfapps.arrmatey.downloadclient.usecase

import com.dnfapps.arrmatey.downloadclient.repository.DownloadClientManager
import com.dnfapps.arrmatey.model.OperationStatus
import com.dnfapps.networking.NetworkResult
import dev.shivathapaa.logger.api.Logger
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

class AddDownloadUseCase(
    private val downloadClientManager: DownloadClientManager,
    private val logger: Logger,
) {
    operator fun invoke(
        clientId: Long,
        urlOrMagnet: String? = null,
        fileBytes: ByteArray? = null,
        fileName: String? = null,
        category: String? = null,
        savePath: String? = null,
        paused: Boolean = false,
    ): Flow<OperationStatus> = flow {
        emit(OperationStatus.InProgress)

        val api = downloadClientManager.getOrCreateApi(clientId)
        if (api == null) {
            logger.error { "Add download failed: no download-client API for id $clientId" }
            emit(OperationStatus.Error(message = "Download client not available"))
            return@flow
        }

        when (
            val result = api.addDownload(
                urlOrMagnet = urlOrMagnet,
                fileBytes = fileBytes,
                fileName = fileName,
                category = category,
                savePath = savePath,
                paused = paused,
            )
        ) {
            is NetworkResult.Success -> emit(OperationStatus.Success("Download added"))
            is NetworkResult.Error -> {
                logger.error(result.cause) {
                    "Add download failed on client $clientId: ${result.message} (code=${result.code})"
                }
                emit(OperationStatus.Error(result.code, result.message, result.cause))
            }
            is NetworkResult.Loading -> emit(OperationStatus.InProgress)
        }
    }
}
