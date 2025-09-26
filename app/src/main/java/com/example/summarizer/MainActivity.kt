package com.example.summarizer

import android.content.Context
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.example.summarizer.network.RetrofitInstance
import com.example.summarizer.network.api_interface.FeedbackRequest
import com.example.summarizer.network.api_interface.SummarizerRequest
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : AppCompatActivity() {

    private lateinit var inputText: EditText
    private lateinit var tvSummary: TextView
    private lateinit var btnSummarize: Button
    private lateinit var btnThumbsUp: Button
    private lateinit var btnThumbsDown: Button
    private lateinit var progressBar: ProgressBar

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        inputText = findViewById(R.id.inputText)
        tvSummary = findViewById(R.id.tvSummary)
        btnSummarize = findViewById(R.id.btnSummarize)
        btnThumbsUp = findViewById(R.id.btnThumbsUp)
        btnThumbsDown = findViewById(R.id.btnThumbsDown)
        progressBar = findViewById(R.id.progressBar)

        progressBar.visibility = View.GONE
        btnSummarize.isEnabled = false  // Disable initially

        inputText.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                btnSummarize.isEnabled = !s.isNullOrBlank()
            }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })

        btnSummarize.setOnClickListener {
            val text = inputText.text.toString()
            if (text.isNotEmpty()) {
                hideKeyboard()
                progressBar.visibility = View.VISIBLE
                summarizeText(text)
            }
        }

        btnThumbsUp.setOnClickListener { showFeedbackDialog(true) }
        btnThumbsDown.setOnClickListener { showFeedbackDialog(false) }
    }

    private fun summarizeText(text: String) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val response = RetrofitInstance.api.summarizeText(
                    SummarizerRequest(text = text, max_length = 100)
                )
                withContext(Dispatchers.Main) {
                    progressBar.visibility = View.GONE
                    tvSummary.fadeInText(response.summary)
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    progressBar.visibility = View.GONE
                    Snackbar.make(findViewById(android.R.id.content), "Error: ${e.message}", Snackbar.LENGTH_INDEFINITE)
                        .setAction("Retry") { summarizeText(text) }
                        .show()
                }
            }
        }
    }

    private fun showFeedbackDialog(isPositive: Boolean) {
        val currentSummary = tvSummary.text.toString()
        if (currentSummary.isEmpty()) {
            Toast.makeText(this, "No summary to give feedback on", Toast.LENGTH_SHORT).show()
            return
        }

        val editText = EditText(this)
        editText.setText(currentSummary)

        AlertDialog.Builder(this)
            .setTitle(if (isPositive) "Thumbs Up Feedback" else "Thumbs Down Feedback")
            .setMessage("You can edit the summary if needed before sending feedback.")
            .setView(editText)
            .setPositiveButton("Send") { dialog, _ ->
                val correctedSummary = editText.text.toString().trim()
                sendFeedback(isPositive, correctedSummary)
                dialog.dismiss()
            }
            .setNegativeButton("Cancel") { dialog, _ -> dialog.dismiss() }
            .show()
    }

    private fun sendFeedback(isPositive: Boolean, userSummary: String?) {
        val text = inputText.text.toString()
        val feedbackRequest = FeedbackRequest(
            text = text,
            model_summary = tvSummary.text.toString(),
            user_summary = if (userSummary == tvSummary.text.toString()) null else userSummary,
            rating = if (isPositive) 1 else 0
        )

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val response = RetrofitInstance.api.sendFeedback(feedbackRequest)
                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@MainActivity,
                        response.message ?: "Feedback sent",
                        Toast.LENGTH_SHORT
                    ).show()
                    btnThumbsUp.isEnabled = false
                    btnThumbsDown.isEnabled = false
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@MainActivity, "Error sending feedback: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun hideKeyboard() {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(inputText.windowToken, 0)
    }

    private fun TextView.fadeInText(text: String) {
        this.alpha = 0f
        this.text = text
        this.animate().alpha(1f).setDuration(300).start()
    }
}
