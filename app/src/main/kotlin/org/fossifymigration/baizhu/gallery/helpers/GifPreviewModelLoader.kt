package org.fossifymigration.baizhu.gallery.helpers

import android.content.Context
import android.net.Uri
import com.bumptech.glide.Priority
import com.bumptech.glide.load.DataSource
import com.bumptech.glide.load.Options
import com.bumptech.glide.load.data.DataFetcher
import com.bumptech.glide.load.model.ModelLoader
import com.bumptech.glide.load.model.ModelLoaderFactory
import com.bumptech.glide.load.model.MultiModelLoaderFactory
import com.bumptech.glide.signature.ObjectKey
import java.io.IOException
import java.nio.ByteBuffer

/** The bounded animation model only serves thumbnails. Ordinary and full-screen loads are unchanged. */
internal data class GifPreviewModel(val uri: Uri)

internal class GifPreviewModelLoader(private val context: Context) : ModelLoader<GifPreviewModel, ByteBuffer> {
    override fun handles(model: GifPreviewModel) = true

    override fun buildLoadData(
        model: GifPreviewModel, width: Int, height: Int, options: Options
    ): ModelLoader.LoadData<ByteBuffer> {
        val budget = GifPreviewBudget.forThumbnail(width, height)
        return ModelLoader.LoadData(ObjectKey(model), Fetcher(context, model.uri, budget))
    }

    class Factory(private val context: Context) : ModelLoaderFactory<GifPreviewModel, ByteBuffer> {
        override fun build(multiFactory: MultiModelLoaderFactory) = GifPreviewModelLoader(context)
        override fun teardown() = Unit
    }

    private class Fetcher(
        private val context: Context, private val uri: Uri, private val budget: GifPreviewBudget
    ) : DataFetcher<ByteBuffer> {
        @Volatile private var cancelled = false

        override fun loadData(priority: Priority, callback: DataFetcher.DataCallback<in ByteBuffer>) {
            if (cancelled) return
            val data = try {
                context.contentResolver.openInputStream(uri)?.use { readGifPreviewPayload(it, budget) { cancelled } }
            } catch (e: IOException) {
                callback.onLoadFailed(e)
                return
            } catch (e: SecurityException) {
                callback.onLoadFailed(e)
                return
            }
            if (!cancelled) callback.onDataReady(data)
        }

        override fun cleanup() = Unit // The worker closes the stream before delivering its result.
        override fun cancel() { cancelled = true }
        override fun getDataClass() = ByteBuffer::class.java
        override fun getDataSource() = DataSource.LOCAL
    }
}
