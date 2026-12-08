package com.playtranslate.translation

/** تطبیق متن OCR با جمله‌های پچ. امن برای استفاده‌ی هم‌زمان از چند ترد. */
object PatchMatcher {

    private class Data(
        val keys: List<String>,
        val trs: List<String>,
        val exact: Map<String, String>
    )

    @Volatile private var data = Data(emptyList(), emptyList(), emptyMap())

    private val nonWord = Regex("[^a-z0-9' ]")
    private val spaces = Regex("\\s+")

    fun normalize(t: String): String = t.lowercase()
        .replace('’', '\'').replace('‘', '\'')
        .replace('“', '"').replace('”', '"')
        .replace("…", "...")
        .replace(nonWord, " ")
        .replace(spaces, " ").trim()

    private fun key(t: String): String =
        normalize(t).replace("'", "").replace(" ", "")

    fun size(): Int = data.keys.size

    fun load(list: List<Pair<String, String>>) {
        val seen = HashSet<String>()
        val ks = ArrayList<String>()
        val ts = ArrayList<String>()
        val ex = HashMap<String, String>()
        for ((s, t) in list) {
            val k = key(s)
            if (k.length < 4 || !seen.add(k)) continue
            ks.add(k)
            ts.add(t)
            ex[k] = t
        }
        data = Data(ks, ts, ex)
    }

    /** متن باید با «یک» جمله‌ی پچ جور باشه (دقیق یا با خطای کوچک OCR) */
    fun single(text: String): String? {
        val d = data
        val qk = key(text)
        if (qk.length < 4) return null
        d.exact[qk]?.let { return it }
        var best = -1
        var bestScore = 0.0
        for (i in d.keys.indices) {
            val s = score(qk, d.keys[i])
            if (s > bestScore) {
                bestScore = s
                best = i
            }
        }
        return if (best >= 0 && bestScore >= 0.82) d.trs[best] else null
    }

    /** جمله‌های پچ که داخل متن هستن، به ترتیب ظاهر شدن */
    fun multi(text: String): String? {
        val d = data
        val qk = key(text)
        if (qk.length < 6) return null
        val hits = ArrayList<Triple<Int, Int, String>>() // شروع، طول، ترجمه
        for (i in d.keys.indices) {
            val k = d.keys[i]
            if (k.length < 6) continue
            val idx = qk.indexOf(k)
            if (idx >= 0) hits.add(Triple(idx, k.length, d.trs[i]))
        }
        if (hits.isEmpty()) return null
        hits.sortWith(compareBy({ it.first }, { -it.second }))
        val kept = ArrayList<Triple<Int, Int, String>>()
        for (h in hits) {
            val s = h.first
            val e = s + h.second
            if (kept.none { s >= it.first && e <= it.first + it.second }) kept.add(h)
        }
        return kept.joinToString(" ") { it.third }
    }

    private fun score(a: String, b: String): Double {
        val maxLen = maxOf(a.length, b.length)
        if (maxLen == 0) return 0.0
        if (Math.abs(a.length - b.length).toDouble() / maxLen > 0.3) return 0.0
        return 1.0 - lev(a, b).toDouble() / maxLen
    }

    private fun lev(a: String, b: String): Int {
        var prev = IntArray(b.length + 1) { it }
        var cur = IntArray(b.length + 1)
        for (i in 1..a.length) {
            cur[0] = i
            for (j in 1..b.length) {
                val c = if (a[i - 1] == b[j - 1]) 0 else 1
                cur[j] = minOf(cur[j - 1] + 1, prev[j] + 1, prev[j - 1] + c)
            }
            val t = prev
            prev = cur
            cur = t
        }
        return prev[b.length]
    }
}
