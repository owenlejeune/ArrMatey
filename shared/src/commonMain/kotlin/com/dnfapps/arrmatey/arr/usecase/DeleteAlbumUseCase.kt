package com.dnfapps.arrmatey.arr.usecase

import com.dnfapps.arrmatey.instances.repository.ArrInstanceRepository
import com.dnfapps.arrmatey.model.OperationStatus
import com.dnfapps.networking.onError
import com.dnfapps.networking.onSuccess
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

class DeleteAlbumUseCase {
    operator fun invoke(
        artistId: Long,
        albumId: Long,
        deleteFiles: Boolean,
        repository: ArrInstanceRepository,
    ): Flow<OperationStatus> = flow {
        emit(OperationStatus.InProgress)
        repository
            .deleteAlbum(artistId, albumId, deleteFiles)
            .onSuccess {
                repository.getArtistAlbums(artistId)
                repository.getArtistTracks(artistId)
                repository.getArtistTrackFiles(artistId)
                emit(OperationStatus.Success(message = "Album deleted successfully"))
            }.onError { code, message, cause ->
                emit(OperationStatus.Error(code, message, cause))
            }
    }
}
