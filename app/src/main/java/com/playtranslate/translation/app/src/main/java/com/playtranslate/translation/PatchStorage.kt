package com.playtranslate.translation

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import org.json.JSONObject
import java.io.File

/** ذخیره و مدیریت پچ‌ها توی حافظه‌ی خود اپ */
object PatchStorage {
    private const val PREFS = "patchlayer_patches"
    private const val KEY_ACTIVE = "active"

    private fun dir(ctx: Context): File =
        File(ctx.applicationContext.filesDir, "patches").apply { mkdirs() }

    private fun prefs(ctx: Context) =
        ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun list(ctx: Context): List<String> =
        dir(ctx).listFiles()?.filter { it.name.endsWith(".json") }
            ?.map { it.name }?.sorted() ?: emptyList()

    fun activeName(ctx: Context): String? {
        val n = prefs(ctx).getString(KEY_ACTIVE, null)
        return if (n != null && File(dir(ctx), n).exists()) n else null
    }

    private fun parse(textIn: String): List<Pair<String, String>> {
        val text = textIn.trimStart('\uFEFF')
        val arr = JSONObject(text).getJSONArray("entries")
        val out = ArrayList<Pair<String, String>>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val tr = o.getString("tr")
            if (tr.isNotBlank()) out.add(o.getString("src") to tr)
        }
        return out
    }

    /** پچ رو توی حافظه‌ی اپ کپی می‌کنه و اسم فایل رو برمی‌گردونه */
    fun import(ctx: Context, uri: Uri): String {
        val text = ctx.contentResolver.openInputStream(uri)!!
            .bufferedReader().use { it.readText() }
        parse(text) // اگه فایل خراب باشه همین‌جا خطا می‌ده
        var name: String? = null
        ctx.contentResolver.query(
            uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null
        )?.use { c -> if (c.moveToFirst()) name = c.getString(0) }
        var n = (name ?: "patch_${System.currentTimeMillis()}.json").replace("/", "_")
        if (!n.endsWith(".json")) n += ".json"
        File(dir(ctx), n).writeText(text)
        return n
    }

    /** پچ رو فعال می‌کنه و تعداد جمله‌ها رو برمی‌گردونه */
    fun activate(ctx: Context, name: String): Int {
        val list = parse(File(dir(ctx), name).readText())
        PatchMatcher.load(list)
        prefs(ctx).edit().putString(KEY_ACTIVE, name).apply()
        return PatchMatcher.size()
    }

    fun delete(ctx: Context, name: String) {
        File(dir(ctx), name).delete()
        if (prefs(ctx).getString(KEY_ACTIVE, null) == name) {
            prefs(ctx).edit().remove(KEY_ACTIVE).apply()
            PatchMatcher.load(emptyList())
        }
    }

    /** اگه چیزی توی حافظه نیست، آخرین پچ فعال رو لود می‌کنه */
    fun ensureLoaded(ctx: Context) {
        if (PatchMatcher.size() > 0) return
        val n = activeName(ctx) ?: return
        try { activate(ctx, n) } catch (_: Exception) {}
    }
}
