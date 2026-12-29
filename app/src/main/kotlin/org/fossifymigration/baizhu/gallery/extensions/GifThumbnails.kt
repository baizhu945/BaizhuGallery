package org.fossifymigration.baizhu.gallery.extensions

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import android.net.Uri
import android.widget.ImageView
import com.bumptech.glide.Glide
import com.bumptech.glide.Priority
import com.bumptech.glide.load.DataSource
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.load.engine.GlideException
import com.bumptech.glide.load.resource.bitmap.CenterCrop
import com.bumptech.glide.load.resource.bitmap.DownsampleStrategy
import com.bumptech.glide.load.resource.bitmap.FitCenter
import com.bumptech.glide.load.resource.bitmap.RoundedCorners
import com.bumptech.glide.load.resource.gif.GifDrawable
import com.bumptech.glide.request.RequestListener
import com.bumptech.glide.request.RequestOptions
import com.bumptech.glide.request.target.DrawableImageViewTarget
import com.bumptech.glide.request.target.Target
import com.bumptech.glide.signature.ObjectKey
import org.fossifymigration.baizhu.gallery.helpers.GifPreviewModel
import org.fossifymigration.baizhu.gallery.helpers.ROUNDED_CORNERS_NONE
import org.fossifymigration.baizhu.gallery.helpers.ROUNDED_CORNERS_SMALL
import java.io.File

internal fun Context.loadGifThumbnail(
    path: String,
    target: ImageView,
    animate: Boolean,
    crop: Boolean,
    roundCorners: Int,
    signature: ObjectKey,
    skipMemoryCache: Boolean,
    onError: (() -> Unit)?
) {
    val manager = Glide.with(this)
    val uri = if (path.startsWith("content://")) Uri.parse(path) else Uri.fromFile(File(path))
    val options = gifThumbnailOptions(crop, roundCorners, signature, skipMemoryCache)
    target.scaleType = if (crop || roundCorners != ROUNDED_CORNERS_NONE) {
        ImageView.ScaleType.CENTER_CROP
    } else ImageView.ScaleType.FIT_CENTER
    val still = manager.load(uri)
        .apply(options)
        .decode(Bitmap::class.java)
        .downsample(DownsampleStrategy.AT_MOST)
        .dontAnimate()
        .listener(gifThumbnailErrorListener(onError))
    val request = if (animate && roundCorners == ROUNDED_CORNERS_NONE) {
        // This fetcher refuses expensive animation before a decoder is allocated. The error
        // request is an ordinary sampled still image, not an indication that the file is broken.
        manager.load(GifPreviewModel(uri))
            .apply(options)
            .decode(GifDrawable::class.java)
            .skipMemoryCache(true)
            .diskCacheStrategy(DiskCacheStrategy.NONE)
            .error(still)
    } else still
    request.into(DrawableImageViewTarget(target).clearOnDetach())
}

private fun Context.gifThumbnailOptions(
    crop: Boolean, roundCorners: Int, signature: ObjectKey, skipMemoryCache: Boolean
): RequestOptions {
    val options = RequestOptions()
        .signature(signature)
        .skipMemoryCache(skipMemoryCache)
        .priority(Priority.LOW)
        .diskCacheStrategy(DiskCacheStrategy.RESOURCE)
    return if (roundCorners != ROUNDED_CORNERS_NONE) {
        val radius = if (roundCorners == ROUNDED_CORNERS_SMALL) {
            org.fossify.commons.R.dimen.rounded_corner_radius_small
        } else org.fossify.commons.R.dimen.rounded_corner_radius_big
        options.transform(CenterCrop(), RoundedCorners(resources.getDimensionPixelSize(radius)))
    } else if (crop) {
        options.centerCrop()
    } else {
        options.fitCenter()
    }
}

private fun gifThumbnailErrorListener(onError: (() -> Unit)?) = object : RequestListener<Drawable> {
    override fun onLoadFailed(
        e: GlideException?, model: Any?, target: Target<Drawable>, isFirstResource: Boolean
    ): Boolean {
        onError?.invoke()
        return true
    }

    override fun onResourceReady(
        resource: Drawable, model: Any, target: Target<Drawable>, dataSource: DataSource, isFirstResource: Boolean
    ) = false
}
