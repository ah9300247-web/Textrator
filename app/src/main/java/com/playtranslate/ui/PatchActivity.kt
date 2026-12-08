package com.playtranslate.ui

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.playtranslate.translation.PatchMatcher
import com.playtranslate.translation.PatchStorage

class PatchActivity : Activity() {

    private lateinit var status: TextView
    private lateinit var box: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setPadding(48, 64, 48, 48)
        root.layoutDirection = View.LAYOUT_DIRECTION_RTL

        val title = TextView(this)
        title.textSize = 20f
        title.text = "پچ‌های ترجمه (انگلیسی ← فارسی)"
        root.addView(title)

        status = TextView(this)
        status.textSize = 15f
        status.setPadding(0, 16, 0, 16)
        root.addView(status)

        val add = Button(this)
        add.text = "افزودن پچ جدید (JSON)"
        add.setOnClickListener {
            val i = Intent(Intent.ACTION_OPEN_DOCUMENT)
            i.addCategory(Intent.CATEGORY_OPENABLE)
            i.type = "*/*"
            startActivityForResult(i, 7001)
        }
        root.addView(add)

        box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        root.addView(box)

        val note = TextView(this)
        note.textSize = 13f
        note.setPadding(0, 32, 0, 0)
        note.text = "زبان بازی را «انگلیسی» و زبان ترجمه را «فارسی» بگذارید. " +
            "جمله‌ای که در پچ نباشد، مثل قبل با سرویس‌های دیگر ترجمه می‌شود."
        root.addView(note)

        val scroll = ScrollView(this)
        scroll.addView(root)
        setContentView(scroll)

        PatchStorage.ensureLoaded(this)
        refresh()
    }

    private fun refresh() {
        box.removeAllViews()
        val active = PatchStorage.activeName(this)
        val names = PatchStorage.list(this)
        status.text = if (active != null)
            "پچ فعال: ${active.removeSuffix(".json")} (${PatchMatcher.size()} جمله)"
        else "هیچ پچی فعال نیست."
        if (names.isEmpty()) {
            val t = TextView(this)
            t.text = "هنوز پچی ذخیره نشده."
            box.addView(t)
            return
        }
        for (n in names) {
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            val b = Button(this)
            b.text = (if (n == active) "✔ " else "") + n.removeSuffix(".json")
            b.setOnClickListener {
                try {
                    PatchStorage.activate(this, n)
                } catch (e: Exception) {
                    status.text = "خطا در خواندن پچ: ${e.message}"
                    return@setOnClickListener
                }
                refresh()
            }
            val d = Button(this)
            d.text = "حذف"
            d.setOnClickListener {
                PatchStorage.delete(this, n)
                refresh()
            }
            row.addView(b, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            row.addView(d)
            box.addView(row)
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 7001 && resultCode == RESULT_OK && data?.data != null) {
            try {
                val name = PatchStorage.import(this, data.data!!)
                PatchStorage.activate(this, name)
                refresh()
            } catch (e: Exception) {
                status.text = "خطا در خواندن پچ: ${e.message}"
            }
        }
    }
}
