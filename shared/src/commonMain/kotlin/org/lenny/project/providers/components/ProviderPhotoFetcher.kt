package org.lenny.project.providers.components

import coil3.ImageLoader
import coil3.decode.DataSource
import coil3.decode.ImageSource
import coil3.fetch.Fetcher
import coil3.fetch.SourceFetchResult
import coil3.request.Options
import okio.Buffer
import org.lenny.project.providers.domain.repository.ProvidersRepository

internal data class ProtectedProviderPhoto(val path: String)

internal class ProviderPhotoFetcherFactory(
    private val repository: ProvidersRepository
) : Fetcher.Factory<ProtectedProviderPhoto> {
    override fun create(data: ProtectedProviderPhoto, options: Options, imageLoader: ImageLoader): Fetcher =
        Fetcher {
            val bytes = repository.getProfilePhoto(data.path)
            SourceFetchResult(
                source = ImageSource(Buffer().write(bytes), options.fileSystem),
                mimeType = null,
                dataSource = DataSource.NETWORK
            )
        }
}
