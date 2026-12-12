package com.miftahulqiraat.app.ui.tajweed

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.miftahulqiraat.app.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class AiTajweedLabFragment : Fragment() {

    private lateinit var passageInput: EditText
    private lateinit var targetInput: EditText
    private lateinit var identifyButton: Button
    private lateinit var loadingProgress: ProgressBar
    private lateinit var statusText: TextView
    private lateinit var resultCard: View
    private lateinit var resultRuleText: TextView
    private lateinit var resultExplanationText: TextView

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(
            R.layout.fragment_ai_tajweed_lab,
            container,
            false
        )
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {
        super.onViewCreated(view, savedInstanceState)

        passageInput = view.findViewById(R.id.passage_input)
        targetInput = view.findViewById(R.id.target_input)
        identifyButton = view.findViewById(R.id.identify_button)
        loadingProgress = view.findViewById(R.id.loading_progress)
        statusText = view.findViewById(R.id.status_text)
        resultCard = view.findViewById(R.id.result_card)
        resultRuleText = view.findViewById(R.id.result_rule_text)
        resultExplanationText =
            view.findViewById(R.id.result_explanation_text)

        view.findViewById<View>(R.id.back_button)
            .setOnClickListener {
                findNavController().navigateUp()
            }

        identifyButton.setOnClickListener {
            identifyTajweedRule()
        }
    }

    private fun identifyTajweedRule() {

        val passage = passageInput.text.toString().trim()
        val target = targetInput.text.toString().trim()

        if (passage.isEmpty()) {
            showStatus("Please enter an Arabic passage.")
            return
        }

        if (target.isEmpty()) {
            showStatus("Please enter the target Arabic text.")
            return
        }

        if (passage.split(target).size != 2) {
            showStatus(
                "The target text must appear exactly once in the passage. Check the Arabic marks and spaces."
            )
            return
        }

        hidePreviousResult()
        setLoading(true)

        viewLifecycleOwner.lifecycleScope.launch {

            try {

                val prediction = withContext(Dispatchers.IO) {
                    requestDecisionTreePrediction(
                        passage,
                        target
                    )
                }

                if (!isAdded) return@launch

                displayPrediction(prediction)

            } catch (exception: Exception) {

                if (!isAdded) return@launch

                showStatus(
                    exception.message
                        ?: "Unable to connect to the AI server."
                )

            } finally {

                if (isAdded) {
                    setLoading(false)
                }
            }
        }
    }

    private fun requestDecisionTreePrediction(
        passage: String,
        target: String
    ): String {

        val jsonBody = JSONObject().apply {
            put("arabic_text", passage)
            put("target_text", target)
        }

        val connection = URL(DECISION_TREE_API_URL)
            .openConnection() as HttpURLConnection

        try {

            connection.requestMethod = "POST"
            connection.connectTimeout = 15000
            connection.readTimeout = 15000
            connection.doOutput = true

            connection.setRequestProperty(
                "Content-Type",
                "application/json"
            )

            connection.setRequestProperty(
                "Accept",
                "application/json"
            )

            connection.outputStream.use { output ->
                output.write(
                    jsonBody.toString()
                        .toByteArray(Charsets.UTF_8)
                )
            }

            val responseCode = connection.responseCode

            val responseText =
                if (responseCode in 200..299) {

                    connection.inputStream
                        .bufferedReader()
                        .use { it.readText() }

                } else {

                    connection.errorStream
                        ?.bufferedReader()
                        ?.use { it.readText() }
                        ?: "HTTP error $responseCode"
                }

            if (responseCode !in 200..299) {
                throw Exception(
                    "Server error ($responseCode): $responseText"
                )
            }

            val response = JSONObject(responseText)

            if (!response.optBoolean("success", false)) {
                throw Exception(
                    response.optString(
                        "message",
                        "The AI prediction failed."
                    )
                )
            }

            return response.optString(
                "predicted_rule",
                ""
            ).trim()

        } finally {

            connection.disconnect()
        }
    }

    private fun displayPrediction(ruleId: String) {

        val normalizedRule = normalizeRuleId(ruleId)

        when (normalizedRule) {

            "no_rule" -> {
                showStatus(
                    "No supported Tajweed rule applies to the selected text. Please select a different Arabic segment."
                )
                return
            }

            "ambiguous" -> {
                showStatus(
                    "More than one Tajweed rule may apply to the selected text. Please select a smaller, more specific Arabic segment."
                )
                return
            }

            "" -> {
                showStatus(
                    "The server did not return a Tajweed rule. Please try again."
                )
                return
            }
        }

        val rule = getRuleDetails(normalizedRule)

        resultRuleText.text = rule.first
        resultExplanationText.text = rule.second

        statusText.visibility = View.GONE
        resultCard.visibility = View.VISIBLE
    }

    private fun normalizeRuleId(ruleId: String): String {

        return ruleId
            .trim()
            .lowercase()
            .replace("-", "_")
            .replace(" ", "_")
            .replace("__", "_")
    }

    private fun getRuleDetails(ruleId: String): Pair<String, String> {

        return when (normalizeRuleId(ruleId)) {

            "ikhfa" -> Pair(
                "Ikhfa (اخفاء)",
                "Noon Sakinah or Tanween is followed by one of the Ikhfa letters. The sound is concealed with Ghunnah."
            )

            "iqlab" -> Pair(
                "Iqlab (اقلاب)",
                "Noon Sakinah or Tanween is followed by the letter Ba. The sound changes to a concealed Meem with Ghunnah."
            )

            "idghaam_no_ghunnah",
            "idgham_no_ghunnah",
            "idghaam_without_ghunnah" -> Pair(
                "Idghaam without Ghunnah (ادغام بغیر غنہ)",
                "Noon Sakinah or Tanween is followed by Lam or Ra. The sound merges without Ghunnah."
            )

            "idghaam_ghunnah",
            "idgham_ghunnah",
            "idghaam_with_ghunnah" -> Pair(
                "Idghaam with Ghunnah (ادغام مع الغنہ)",
                "Noon Sakinah or Tanween is followed by one of the Idghaam letters Ya, Noon, Meem or Waw. The sound merges with Ghunnah."
            )

            "ikhfa_shafawi" -> Pair(
                "Ikhfa Shafawi (اخفاء شفوی)",
                "Meem Sakinah is followed by Ba. The Meem sound is concealed with Ghunnah."
            )

            "idghaam_shafawi",
            "idgham_shafawi" -> Pair(
                "Idghaam Shafawi (ادغام شفوی)",
                "Meem Sakinah is followed by another Meem. The two Meems merge with Ghunnah."
            )

            "ghunnah" -> Pair(
                "Ghunnah (غنہ)",
                "A nasal sound produced through the nose, commonly associated with a Mushaddad Noon or Meem."
            )

            "qalqalah" -> Pair(
                "Qalqalah (قلقلہ)",
                "A slight echoing or bouncing sound produced when one of the Qalqalah letters has Sukun."
            )

            else -> Pair(
                "Unrecognized Rule: $ruleId",
                "The server returned a rule identifier that is not included in the application's eight supported Tajweed rules. Please check the backend response."
            )
        }
    }

    private fun showStatus(message: String) {
        statusText.text = message
        statusText.visibility = View.VISIBLE
        resultCard.visibility = View.GONE
    }

    private fun hidePreviousResult() {
        statusText.visibility = View.GONE
        resultCard.visibility = View.GONE
    }

    private fun setLoading(loading: Boolean) {

        loadingProgress.visibility =
            if (loading) View.VISIBLE else View.GONE

        identifyButton.isEnabled = !loading

        identifyButton.text =
            if (loading) "Analyzing..." else "Identify Tajweed Rule"
    }

    companion object {
        private const val DECISION_TREE_API_URL =
            "https://miftah-ul-qiraat.vercel.app/predict/tajweed-text"
    }
}