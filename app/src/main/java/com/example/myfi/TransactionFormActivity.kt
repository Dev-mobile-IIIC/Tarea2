package com.example.myfi

import android.app.DatePickerDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.InputType
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import android.widget.AdapterView
import com.example.myfi.databinding.ActivityTransactionFormBinding
import com.example.myfi.domain.model.Category
import com.example.myfi.domain.model.CategoryType
import com.example.myfi.domain.model.Transaction
import com.example.myfi.viewmodel.CategoryViewModel
import com.example.myfi.viewmodel.RepositoryViewModelFactory
import com.example.myfi.viewmodel.TransactionViewModel
import java.text.NumberFormat
import java.time.LocalDate
import java.time.ZoneId
import java.util.Date
import kotlinx.coroutines.launch

class TransactionFormActivity : AppCompatActivity() {
    companion object { const val EXTRA_TRANSACTION_ID = "transaction_id" }

    private lateinit var binding: ActivityTransactionFormBinding
    private val repository by lazy { (application as MyFiApplication).repository }
    private val factory by lazy { RepositoryViewModelFactory(repository) }
    private val categoryViewModel by lazy { ViewModelProvider(this, factory)[CategoryViewModel::class.java] }
    private val transactionViewModel by lazy { ViewModelProvider(this, factory)[TransactionViewModel::class.java] }
    private var transactionId: String? = null
    private var type = CategoryType.EXPENSE
    private var selectedCategoryId: String? = null
    private var selectedDate = LocalDate.now()
    private var receiptUri: String? = null
    private var latitude: Double? = null
    private var longitude: Double? = null
    private var locationName: String? = null
    private var locationAddress: String? = null
    private var formInitialized = false
    private var saving = false

    private val imagePicker = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let(::setReceipt)
    }
    private val cameraCapture = registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success) pendingCameraUri?.let(::setReceipt)
    }
    private var pendingCameraUri: Uri? = null
    private val locationPicker = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) {
            val data = result.data ?: return@registerForActivityResult
            latitude = data.getDoubleExtra(LocationPickerActivity.RESULT_LATITUDE, 0.0)
            longitude = data.getDoubleExtra(LocationPickerActivity.RESULT_LONGITUDE, 0.0)
            locationName = data.getStringExtra(LocationPickerActivity.RESULT_NAME)
            locationAddress = data.getStringExtra(LocationPickerActivity.RESULT_ADDRESS)
            binding.tvLocationSummary.text = locationName ?: locationAddress ?: getString(R.string.location_selected)
            binding.btnRemoveLocation.visibility = android.view.View.VISIBLE
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityTransactionFormBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val safeArea = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            view.updatePadding(safeArea.left, safeArea.top, safeArea.right, safeArea.bottom)
            insets
        }

        transactionId = savedInstanceState?.getString(EXTRA_TRANSACTION_ID)
            ?: intent.getStringExtra(EXTRA_TRANSACTION_ID)
        bindActions()
        binding.btnSaveTransaction.isEnabled = false
        binding.btnSearchTransaction.isVisible = transactionId == null
        binding.btnDeleteTransaction.isVisible = transactionId != null

        lifecycleScope.launch {
            try {
                val categories = categoryViewModel.getCategories()
                val id = transactionId
                if (id != null) {
                    val transaction = transactionViewModel.getTransactionById(id)
                    if (transaction == null) {
                        Toast.makeText(this@TransactionFormActivity, R.string.transaction_not_found, Toast.LENGTH_SHORT).show()
                        finish()
                        return@launch
                    }
                    load(transaction, categories)
                } else {
                    updateDate()
                    updateReceipt()
                    updateCategories(categories)
                }
                formInitialized = true
                binding.btnSaveTransaction.isEnabled = true
            } catch (_: Exception) {
                showStorageError()
                finish()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (::binding.isInitialized && formInitialized) {
            lifecycleScope.launch {
                try {
                    updateCategories()
                } catch (_: Exception) {
                    showStorageError()
                }
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(EXTRA_TRANSACTION_ID, transactionId)
    }

    private fun bindActions() {
        binding.btnSearchTransaction.setOnClickListener { showSearch() }
        binding.btnDeleteTransaction.setOnClickListener { confirmDelete() }
        binding.btnExpenseType.setOnClickListener {
            type = CategoryType.EXPENSE
            selectedCategoryId = null
            refreshCategories()
        }
        binding.btnIncomeType.setOnClickListener {
            type = CategoryType.INCOME
            selectedCategoryId = null
            refreshCategories()
        }
        binding.btnSelectDate.setOnClickListener { showDatePicker() }
        binding.btnAddCategory.setOnClickListener { startActivity(Intent(this, CategoriesActivity::class.java)) }
        binding.btnAddReceipt.setOnClickListener { showReceiptChoices() }
        binding.btnRemoveReceipt.setOnClickListener { receiptUri = null; updateReceipt() }
        binding.btnAddLocation.setOnClickListener { locationPicker.launch(Intent(this, LocationPickerActivity::class.java)) }
        binding.btnRemoveLocation.setOnClickListener { clearLocation() }
        binding.btnSaveTransaction.setOnClickListener { save() }
        binding.btnCancelTransaction.setOnClickListener { finish() }
    }

    private fun refreshCategories() {
        lifecycleScope.launch {
            try {
                updateCategories()
            } catch (_: Exception) {
                showStorageError()
            }
        }
    }

    private fun showSearch() {
        val input = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_TEXT
            setSingleLine(true)
            hint = getString(R.string.transaction_search_hint)
        }
        AlertDialog.Builder(this)
            .setTitle(R.string.search_transactions)
            .setView(input)
            .setPositiveButton(R.string.search) { _, _ ->
                lifecycleScope.launch {
                    try {
                        showSearchResults(input.text.toString().trim())
                    } catch (_: Exception) {
                        showStorageError()
                    }
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private suspend fun showSearchResults(query: String) {
        val matches = transactionViewModel.getTransactions().filter {
            it.note.orEmpty().contains(query, ignoreCase = true)
        }
        if (matches.isEmpty()) {
            Toast.makeText(this, R.string.transaction_not_found, Toast.LENGTH_SHORT).show()
            return
        }
        val currency = NumberFormat.getCurrencyInstance()
        val labels = matches.map {
            getString(
                R.string.transaction_search_result,
                it.date.toString(),
                currency.format(it.amount),
                it.note?.takeIf(String::isNotBlank) ?: getString(R.string.transaction_no_note)
            )
        }
        AlertDialog.Builder(this)
            .setTitle(R.string.search_transactions)
            .setItems(labels.toTypedArray()) { _, position ->
                lifecycleScope.launch {
                    try {
                        load(matches[position], categoryViewModel.getCategories())
                    } catch (_: Exception) {
                        showStorageError()
                    }
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private suspend fun load(transaction: Transaction, categories: List<Category>) {
        transactionId = transaction.id
        type = categories.firstOrNull { it.id == transaction.categoryId }?.type ?: CategoryType.EXPENSE
        selectedCategoryId = transaction.categoryId
        binding.etAmount.setText(transaction.amount.toString())
        binding.etNote.setText(transaction.note.orEmpty())
        selectedDate = transaction.date
        receiptUri = transaction.receiptUri
        latitude = transaction.latitude
        longitude = transaction.longitude
        locationName = transaction.locationName
        locationAddress = transaction.locationAddress
        binding.tilAmount.error = null
        binding.btnSearchTransaction.isVisible = false
        binding.btnDeleteTransaction.isVisible = true
        updateDate()
        updateCategories(categories)
        updateReceipt()
        binding.tvLocationSummary.text = locationName ?: locationAddress ?: getString(R.string.no_location)
        binding.btnRemoveLocation.isVisible = latitude != null && longitude != null
    }

    private suspend fun updateCategories() = updateCategories(categoryViewModel.getCategories())

    private fun updateCategories(allCategories: List<Category>) {
        val categories = allCategories.filter { it.type == type }
        binding.actvCategory.setAdapter(
            ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, categories.map { it.name })
        )
        val selected = categories.firstOrNull { it.id == selectedCategoryId } ?: categories.firstOrNull()
        selectedCategoryId = selected?.id
        binding.actvCategory.setText(selected?.name.orEmpty(), false)
        binding.actvCategory.onItemClickListener = AdapterView.OnItemClickListener { _, _, position, _ ->
            selectedCategoryId = categories.getOrNull(position)?.id
        }
        binding.transactionTypeGroup.check(
            if (type == CategoryType.EXPENSE) R.id.btnExpenseType else R.id.btnIncomeType
        )
    }

    private fun showDatePicker() {
        val calendar = java.util.Calendar.getInstance().apply {
            time = Date.from(selectedDate.atStartOfDay(ZoneId.systemDefault()).toInstant())
        }
        DatePickerDialog(this, { _, year, month, day ->
            selectedDate = LocalDate.of(year, month + 1, day)
            updateDate()
        }, calendar.get(java.util.Calendar.YEAR), calendar.get(java.util.Calendar.MONTH), calendar.get(java.util.Calendar.DAY_OF_MONTH)).show()
    }

    private fun updateDate() {
        binding.tvSelectedDate.text = selectedDate.toString()
    }

    private fun showReceiptChoices() {
        AlertDialog.Builder(this)
            .setTitle(R.string.choose_image_source)
            .setItems(arrayOf(getString(R.string.take_photo), getString(R.string.choose_image))) { _, which ->
                if (which == 0) takePhoto()
                else imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }.show()
    }

    private fun takePhoto() {
        val file = java.io.File(cacheDir, "receipt_${System.currentTimeMillis()}.jpg")
        val uri = androidx.core.content.FileProvider.getUriForFile(this, "${packageName}.fileprovider", file)
        pendingCameraUri = uri
        cameraCapture.launch(uri)
    }

    private fun setReceipt(uri: Uri) {
        receiptUri = uri.toString()
        updateReceipt()
    }

    private fun updateReceipt() {
        binding.tvReceiptStatus.setText(if (receiptUri == null) R.string.no_receipt else R.string.receipt_added)
        binding.btnRemoveReceipt.visibility = if (receiptUri == null) android.view.View.GONE else android.view.View.VISIBLE
    }

    private fun clearLocation() {
        latitude = null
        longitude = null
        locationName = null
        locationAddress = null
        binding.tvLocationSummary.setText(R.string.no_location)
        binding.btnRemoveLocation.visibility = android.view.View.GONE
    }

    private fun save() {
        if (saving) return
        val amount = binding.etAmount.text?.toString()?.trim()?.replace(',', '.')?.toDoubleOrNull()
        if (amount == null || amount <= 0.0) {
            binding.tilAmount.error = getString(R.string.invalid_amount)
            return
        }
        binding.tilAmount.error = null
        val category = categoryViewModel.categories.value
            .firstOrNull { it.id == selectedCategoryId && it.type == type }
        if (category == null) {
            lifecycleScope.launch {
                try {
                    val selected = categoryViewModel.getCategories(type).firstOrNull { it.id == selectedCategoryId }
                    if (selected == null) {
                        Toast.makeText(this@TransactionFormActivity, R.string.no_category_for_type, Toast.LENGTH_SHORT).show()
                    } else {
                        saveWithCategory(amount, selected)
                    }
                } catch (_: Exception) {
                    showStorageError()
                }
            }
            return
        }
        saveWithCategory(amount, category)
    }

    private fun saveWithCategory(amount: Double, category: Category) {
        val transaction = Transaction(
            id = transactionId ?: com.example.myfi.util.IdGenerator.newId(),
            amount = amount,
            categoryId = category.id,
            date = selectedDate,
            note = binding.etNote.text?.toString(),
            receiptUri = receiptUri,
            latitude = latitude,
            longitude = longitude,
            locationName = locationName,
            locationAddress = locationAddress
        )
        if (transactionId == null) {
            persist(transaction, create = true)
        } else {
            AlertDialog.Builder(this)
                .setMessage(R.string.update_transaction_confirmation)
                .setPositiveButton(R.string.save) { _, _ -> persist(transaction, create = false) }
                .setNegativeButton(R.string.cancel, null)
                .show()
        }
    }

    private fun persist(transaction: Transaction, create: Boolean) {
        if (saving) return
        saving = true
        binding.btnSaveTransaction.isEnabled = false
        lifecycleScope.launch {
            try {
                if (create) transactionViewModel.addTransaction(transaction)
                else transactionViewModel.updateTransaction(transaction)
                finish()
            } catch (_: Exception) {
                saving = false
                binding.btnSaveTransaction.isEnabled = true
                showStorageError()
            }
        }
    }

    private fun confirmDelete() {
        val id = transactionId ?: return
        AlertDialog.Builder(this)
            .setMessage(R.string.delete_confirmation)
            .setPositiveButton(R.string.delete) { _, _ ->
                lifecycleScope.launch {
                    try {
                        transactionViewModel.deleteTransaction(id)
                        finish()
                    } catch (_: Exception) {
                        showStorageError()
                    }
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun showStorageError() {
        Toast.makeText(this, R.string.storage_operation_failed, Toast.LENGTH_LONG).show()
    }
}
