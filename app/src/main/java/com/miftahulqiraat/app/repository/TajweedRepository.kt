
package com.miftahulqiraat.app.repository

import android.content.Context
import com.miftahulqiraat.app.models.TajweedExample
import com.miftahulqiraat.app.models.TajweedRule
import com.miftahulqiraat.app.models.TajweedLocalizedText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

class TajweedRepository(
    private val context: Context
) {

    private var cachedRules: List<TajweedRule>? = null

    suspend fun getRules(): List<TajweedRule> =
        withContext(Dispatchers.IO) {

            cachedRules?.let {
                return@withContext it
            }

            val jsonString = context.assets
                .open("tajweed_rules.json")
                .bufferedReader()
                .use { it.readText() }

            val root = JSONObject(jsonString)
            val rulesArray = root.getJSONArray("rules")

            val rules = mutableListOf<TajweedRule>()

            for (i in 0 until rulesArray.length()) {

                val item = rulesArray.getJSONObject(i)

                val nameObject = item.getJSONObject("name")
                val definitionObject =
                    item.getJSONObject("definition")

                val applyObject =
                    item.getJSONObject("when_to_apply")

                val tipObject =
                    item.getJSONObject("reading_tip")

                val lettersArray =
                    item.getJSONArray("letters")

                val examplesArray =
                    item.getJSONArray("examples")

                val letters = mutableListOf<String>()

                for (j in 0 until lettersArray.length()) {
                    letters.add(lettersArray.getString(j))
                }

                val examples = mutableListOf<TajweedExample>()

                for (j in 0 until examplesArray.length()) {

                    val example = examplesArray.getJSONObject(j)

                    examples.add(
                        TajweedExample(
                            arabic = example.getString("arabic"),
                            focus = example.getString("focus"),
                            english = example.getString("english"),
                            urdu = example.getString("urdu")
                        )
                    )
                }

                rules.add(
                    TajweedRule(
                        id = item.getString("id"),
                        order = item.getInt("order"),

                        name = TajweedLocalizedText(
                            english = nameObject.getString("english"),
                            urdu = nameObject.getString("urdu")
                        ),

                        arabicName = item.getString("arabic_name"),

                        transliteration =
                            item.getString("transliteration"),

                        definition = TajweedLocalizedText(
                            english =
                                definitionObject.getString("english"),
                            urdu =
                                definitionObject.getString("urdu")
                        ),

                        whenToApply = TajweedLocalizedText(
                            english =
                                applyObject.getString("english"),
                            urdu =
                                applyObject.getString("urdu")
                        ),

                        readingTip = TajweedLocalizedText(
                            english =
                                tipObject.getString("english"),
                            urdu =
                                tipObject.getString("urdu")
                        ),

                        letters = letters,
                        examples = examples
                    )
                )
            }

            val sortedRules = rules.sortedBy { it.order }

            cachedRules = sortedRules

            sortedRules
        }
}
