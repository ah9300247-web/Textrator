package com.playtranslate.translation

import android.content.Context

/** جمله‌ی پچ پیدا نشد؛ ثبت‌کننده از این خطا می‌فهمه باید سراغ سرویس بعدی بره */
class PatchMissException : Exception("no patch entry")

/**
 * سرویس ترجمه‌ی «پچ انسانی»: انگلیسی → فارسی، آفلاین.
 * اولین سرویس توی زنجیره‌ست (priority خیلی کم).
 */
class PatchBackend(context: Context) : TranslationBackend {

    private val appContext: Context = context.applicationContext

    override val id: BackendId = "patchlayer"
    override val displayName: String = "PatchLayer (human patch)"
    override val priority: Int = -1000
    override val requiresInternet: Boolean = false
    override val isDegradedFallback: Boolean = false
    override val qualityStars: StarRating get() = 5.0f

    override fun isUsable(source: String, target: String): Boolean {
        PatchStorage.ensureLoaded(appContext)
        return PatchMatcher.size() > 0 &&
            source.lowercase().startsWith("en") &&
            target.lowercase().startsWith("fa")
    }

    override suspend fun translate(text: String, source: String, target: String): String {
        PatchStorage.ensureLoaded(appContext)
        return PatchMatcher.single(text)
            ?: PatchMatcher.multi(text)
            ?: throw PatchMissException()
    }
}
