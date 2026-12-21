package lt.zodziai.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Loads the bundled vocabulary (assets/words.json). */
object WordRepository {

    class Content(val words: List<Word>, val pronunciationKey: List<PronKey>)

    fun load(context: Context, assetName: String = "words.json"): Content {
        val text = context.assets.open(assetName).bufferedReader(Charsets.UTF_8).use { it.readText() }
        return parse(text)
    }

    /** Pure parser (no Android dependencies beyond org.json). Malformed entries are skipped. */
    fun parse(json: String): Content {
        val root = JSONObject(json)

        val wordsArr = root.optJSONArray("words") ?: JSONArray()
        val words = ArrayList<Word>(wordsArr.length())
        for (i in 0 until wordsArr.length()) {
            val o = wordsArr.optJSONObject(i) ?: continue
            if (!o.has("id") || !o.has("lt")) continue
            try {
                words += Word(
                    id = o.getInt("id"),
                    lt = o.str("lt"),
                    en = o.str("en"),
                    exampleEn = o.str("exampleEn"),
                    hi = o.str("hi"),
                    pa = o.str("pa"),
                    say = o.str("say"),
                    anchor = o.str("anchor"),
                    root = o.str("root"),
                    phraseLt = o.str("phraseLt"),
                    phraseEn = o.str("phraseEn"),
                    grammar = o.str("grammar"),
                    type = o.str("type"),
                    priority = o.str("priority"),
                    day = o.optInt("day", 1),
                    rank = o.optInt("rank", o.optInt("id")),
                    tip = o.str("tip"),
                    order = o.optInt("order", i),
                )
            } catch (_: Exception) {
                // skip a malformed row rather than failing the whole app
            }
        }

        val keyArr = root.optJSONArray("pronunciationKey") ?: JSONArray()
        val keys = ArrayList<PronKey>(keyArr.length())
        for (i in 0 until keyArr.length()) {
            val o = keyArr.optJSONObject(i) ?: continue
            keys += PronKey(o.str("letter"), o.str("devanagari"), o.str("sounds"))
        }

        return Content(words.distinctBy { it.id }.sortedBy { it.order }, keys)
    }

    private fun JSONObject.str(key: String): String =
        if (!has(key) || isNull(key)) "" else optString(key, "")
}
