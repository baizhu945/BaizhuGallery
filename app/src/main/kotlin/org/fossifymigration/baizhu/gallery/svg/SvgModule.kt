package org.fossifymigration.baizhu.gallery.svg

import android.content.Context
import android.graphics.drawable.PictureDrawable

import com.bumptech.glide.Glide
import com.bumptech.glide.Registry
import com.bumptech.glide.annotation.GlideModule
import com.bumptech.glide.module.AppGlideModule
import com.caverock.androidsvg.SVG
import org.fossifymigration.baizhu.gallery.helpers.GifPreviewModel
import org.fossifymigration.baizhu.gallery.helpers.GifPreviewModelLoader

import java.io.InputStream
import java.nio.ByteBuffer

@GlideModule
class SvgModule : AppGlideModule() {
    override fun registerComponents(context: Context, glide: Glide, registry: Registry) {
        registry.register(SVG::class.java, PictureDrawable::class.java, SvgDrawableTranscoder())
            .append(InputStream::class.java, SVG::class.java, SvgDecoder())
            .append(GifPreviewModel::class.java, ByteBuffer::class.java, GifPreviewModelLoader.Factory(context))
    }

    override fun isManifestParsingEnabled() = false
}
