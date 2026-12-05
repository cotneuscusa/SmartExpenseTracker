
package com.example.smartexpensetracker

import android.net.Uri
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.smartexpensetracker.data.Expense
import com.example.smartexpensetracker.data.ExpenseDatabase
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale

class ReceiptScannerActivity : AppCompatActivity() {

    private lateinit var tvStatus: TextView
    private lateinit var tvScanResult: TextView
    private lateinit var etMerchant: EditText
    private lateinit var etAmount: EditText
    private lateinit var spinnerCategory: Spinner
    private lateinit var tvAIConfidence: TextView
    private lateinit var btnSave: Button
    private lateinit var expenseClassifier: ExpenseClassifier

    private var selectedDate = System.currentTimeMillis()
    private var receiptScanned = false
    private var cameraImageUri: Uri? = null

    private val categories = listOf(
        "Food", "Travel", "Bills", "Shopping",
        "Entertainment", "Health", "Other"
    )

    private val recognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    private val imagePicker =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) processReceipt(uri)
        }

    private val cameraLauncher =
        registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
            val uri = cameraImageUri

            if (success && uri != null) {
                processReceipt(uri)
            } else {
                tvStatus.text = "Photo capture cancelled."
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_receipt_scanner)

        tvStatus = findViewById(R.id.tvStatus)
        tvScanResult = findViewById(R.id.tvScanResult)
        etMerchant = findViewById(R.id.etReceiptMerchant)
        etAmount = findViewById(R.id.etReceiptAmount)
        spinnerCategory = findViewById(R.id.spinnerReceiptCategory)
        tvAIConfidence = findViewById(R.id.tvAIConfidence)
        btnSave = findViewById(R.id.btnSaveReceiptExpense)

        expenseClassifier = ExpenseClassifier(this)

        spinnerCategory.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            categories
        )

        findViewById<Button>(R.id.btnChooseReceipt).setOnClickListener {
            imagePicker.launch("image/*")
        }

        findViewById<Button>(R.id.btnTakePhoto).setOnClickListener {
            takeReceiptPhoto()
        }

        btnSave.setOnClickListener {
            saveExpense()
        }

        btnSave.isEnabled = false
    }

    private fun takeReceiptPhoto() {
        try {
            val receiptDirectory = File(cacheDir, "receipts")

            if (!receiptDirectory.exists()) {
                receiptDirectory.mkdirs()
            }

            val photoFile = File.createTempFile(
                "receipt_",
                ".jpg",
                receiptDirectory
            )

            val photoUri = FileProvider.getUriForFile(
                this,
                "${packageName}.fileprovider",
                photoFile
            )

            cameraImageUri = photoUri

            cameraLauncher.launch(photoUri)

        } catch (exception: Exception) {
            Toast.makeText(
                this,
                "Could not open camera: ${exception.localizedMessage}",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun processReceipt(uri: Uri) {
        tvStatus.text = "Reading receipt..."
        tvScanResult.text = ""
        receiptScanned = false
        btnSave.isEnabled = false

        try {
            val image = InputImage.fromFilePath(this, uri)

            recognizer.process(image)
                .addOnSuccessListener { visionText ->

                    if (visionText.text.isBlank()) {
                        tvStatus.text = "No text detected. Try another image."
                        return@addOnSuccessListener
                    }

                    val receipt = ReceiptParser.parse(visionText.text)

                    etMerchant.setText(receipt.merchant)
                    etAmount.setText(receipt.total?.toString() ?: "")

                    val prediction = expenseClassifier.classify(
                        "${receipt.merchant} ${receipt.rawText}"
                    )

                    val categoryIndex = categories.indexOf(prediction.category)

                    if (categoryIndex >= 0) {
                        spinnerCategory.setSelection(categoryIndex)
                    }

                    tvAIConfidence.text =
                        "AI prediction: ${prediction.category} " +
                                "(${String.format(Locale.US, "%.1f", prediction.confidence * 100)}% confidence)"

                    selectedDate = parseReceiptDate(receipt.date)
                        ?: System.currentTimeMillis()

                    val itemsDisplay = buildString {
                        appendLine("EXTRACTED ITEMS")
                        appendLine("------------------------------")

                        if (receipt.items.isEmpty()) {
                            appendLine("No individual items detected.")
                        } else {
                            receipt.items.forEach { item ->
                                appendLine(
                                    "${item.name} - €${String.format(Locale.US, "%.2f", item.amount)}"
                                )
                            }

                            appendLine()
                            append("${receipt.items.size} items detected")
                        }

                        appendLine()
                        appendLine()
                        appendLine("ORIGINAL OCR TEXT")
                        appendLine("------------------------------")
                        append(receipt.rawText)
                    }

                    tvScanResult.text = itemsDisplay

                    tvStatus.text =
                        "Receipt scanned. Review the details before saving."

                    receiptScanned = true
                    btnSave.isEnabled = true
                }
                .addOnFailureListener { exception ->
                    tvStatus.text = "Scanning failed."

                    Toast.makeText(
                        this,
                        exception.localizedMessage ?: "OCR error",
                        Toast.LENGTH_LONG
                    ).show()
                }

        } catch (exception: Exception) {
            tvStatus.text = "Could not open image."

            Toast.makeText(
                this,
                exception.localizedMessage ?: "Could not open image",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun parseReceiptDate(dateText: String?): Long? {
        if (dateText == null) return null

        val formats = listOf(
            "dd/MM/yyyy",
            "dd.MM.yyyy",
            "dd-MM-yyyy",
            "yyyy-MM-dd"
        )

        for (format in formats) {
            try {
                val date = SimpleDateFormat(format, Locale.US).apply {
                    isLenient = false
                }.parse(dateText)

                if (date != null) return date.time

            } catch (_: Exception) {
                // Try the next format.
            }
        }

        return null
    }

    private fun saveExpense() {
        val merchant = etMerchant.text.toString().trim()

        val amount = etAmount.text.toString()
            .trim()
            .replace(',', '.')
            .toDoubleOrNull()

        if (merchant.isBlank()) {
            etMerchant.error = "Enter a merchant or expense name"
            return
        }

        if (amount == null || !amount.isFinite() || amount <= 0) {
            etAmount.error = "Enter a valid amount"
            return
        }

        if (!receiptScanned) {
            Toast.makeText(
                this,
                "Scan a receipt first.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val expense = Expense(
            title = merchant,
            amount = amount,
            category = spinnerCategory.selectedItem.toString(),
            date = selectedDate,
            paymentMethod = "Card"
        )

        btnSave.isEnabled = false

        lifecycleScope.launch {
            try {
                ExpenseDatabase.getDatabase(this@ReceiptScannerActivity)
                    .expenseDao()
                    .insertExpense(expense)

                val request =
                    OneTimeWorkRequestBuilder<BudgetAlertWorker>().build()

                WorkManager.getInstance(this@ReceiptScannerActivity)
                    .enqueue(request)

                Toast.makeText(
                    this@ReceiptScannerActivity,
                    "Expense saved successfully!",
                    Toast.LENGTH_SHORT
                ).show()

                finish()

            } catch (exception: Exception) {
                btnSave.isEnabled = true

                Toast.makeText(
                    this@ReceiptScannerActivity,
                    "Could not save expense: ${exception.localizedMessage}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        recognizer.close()
    }
}
