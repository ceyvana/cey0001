package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.AppDatabase
import com.example.data.model.*
import com.example.data.repository.AppRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class CeyvanaViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val repository = AppRepository(db.appDao())

    // --- State Streams ---
    val categories: StateFlow<List<Category>> = repository.categories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val products: StateFlow<List<Product>> = repository.products
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val variants: StateFlow<List<Variant>> = repository.variants
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val batches: StateFlow<List<Batch>> = repository.batches
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val transactions: StateFlow<List<InventoryTransaction>> = repository.transactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customers: StateFlow<List<Customer>> = repository.customers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val invoices: StateFlow<List<Invoice>> = repository.invoices
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val accountingEntries: StateFlow<List<AccountingEntry>> = repository.accountingEntries
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val portfolios: StateFlow<List<Portfolio>> = repository.portfolios
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val companySettings: StateFlow<CompanySettings> = repository.companySettings
        .map { it ?: CompanySettings() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CompanySettings())

    val users: StateFlow<List<User>> = repository.users
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Active UI Screens/Navigation ---
    var currentTab = MutableStateFlow("dashboard") // dashboard, products, invoices, customers, accounting, portfolios, settings

    // --- Dynamic Filters ---
    val productSearchQuery = MutableStateFlow("")
    val selectedCategoryFilter = MutableStateFlow<Category?>(null)
    
    val filteredProducts = combine(products, productSearchQuery, selectedCategoryFilter) { prods, query, cat ->
        prods.filter {
            (query.isEmpty() || it.name.contains(query, ignoreCase = true) || (it.brand?.contains(query, ignoreCase = true) == true)) &&
            (cat == null || it.categoryId == cat.id)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Invoice Creation Draft State ---
    val selectedCustomerForInvoice = MutableStateFlow<Customer?>(null)
    val draftInvoiceItems = MutableStateFlow<List<InvoiceItem>>(emptyList())
    val invoiceDiscount = MutableStateFlow(0.0)
    val invoiceTaxPercent = MutableStateFlow(8.0) // Standard VAT/NBT representation

    // Derived Invoice Totals
    val invoiceTotals = combine(draftInvoiceItems, invoiceDiscount, invoiceTaxPercent) { items, discount, taxPercent ->
        val subtotal = items.sumOf { it.lineTotal }
        val taxAmount = (subtotal - discount) * (taxPercent / 100.0)
        val totalAmount = subtotal - discount + taxAmount
        Triple(subtotal, taxAmount, totalAmount)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Triple(0.0, 0.0, 0.0))

    // --- Portfolio Creation Draft State ---
    val draftPortfolioName = MutableStateFlow("")
    val draftPortfolioDescription = MutableStateFlow("")
    val draftPortfolioProducts = MutableStateFlow<List<Product>>(emptyList())

    init {
        viewModelScope.launch {
            // Seed database if empty
            repository.seedDatabaseIfEmpty()
        }
    }

    // --- BUSINESS LOGIC FUNCTIONS ---

    // 1. Create Category
    fun addCategory(name: String, description: String?, sortOrder: Int) {
        viewModelScope.launch {
            repository.insertCategory(Category(name = name, description = description, sortOrder = sortOrder))
        }
    }

    // 2. Add Product with 6 default variants
    fun addProduct(
        name: String,
        brand: String,
        description: String,
        ingredients: String,
        usage: String,
        categoryId: Int,
        baseWholesalePrice: Double
    ) {
        viewModelScope.launch {
            val pId = repository.insertProduct(
                Product(
                    categoryId = categoryId,
                    name = name,
                    brand = brand,
                    description = description,
                    ingredients = ingredients,
                    usageInstructions = usage
                )
            )

            // Auto-create 6 default variants (25g, 50g, 100g, 250g, 500g, 1Kg)
            val sizes = listOf(
                Triple("25g", 25, 0.1),
                Triple("50g", 50, 0.18),
                Triple("100g", 100, 0.33),
                Triple("250g", 250, 0.70),
                Triple("500g", 500, 1.25),
                Triple("1Kg", 1000, 2.30)
            )

            for ((sizeLabel, weight, multiplier) in sizes) {
                val wholesale = baseWholesalePrice * multiplier
                val retail = wholesale * 1.25 // 25% margin
                repository.insertVariant(
                    Variant(
                        productId = pId.toInt(),
                        variantSizeId = sizes.indexOfFirst { it.first == sizeLabel } + 1,
                        sizeLabel = sizeLabel,
                        weightGrams = weight,
                        variantDescription = "Standard $sizeLabel packaging of $name",
                        retailPrice = Math.round(retail * 100.0) / 100.0,
                        wholesalePrice = Math.round(wholesale * 100.0) / 100.0,
                        sku = "${brand.take(3).uppercase()}-${name.take(3).uppercase()}-${sizeLabel.uppercase()}-${(100..999).random()}",
                        barcode = "762512" + (1000000..9999999).random().toString()
                    )
                )
            }
        }
    }

    // 3. Delete Product
    fun deleteProduct(product: Product) {
        viewModelScope.launch {
            repository.deleteProduct(product)
        }
    }

    // 4. Add Batch (increases stock)
    fun addBatch(variantId: Int, batchNumber: String, mfgDate: String, expDate: String, qty: Int, unitCost: Double) {
        viewModelScope.launch {
            repository.insertBatch(
                Batch(
                    variantId = variantId,
                    batchNumber = batchNumber,
                    manufacturingDate = mfgDate,
                    expiryDate = expDate,
                    quantityReceived = qty,
                    quantityRemaining = qty,
                    unitCost = unitCost,
                    status = "active"
                )
            )
        }
    }

    // 5. Adjust Inventory manually
    fun adjustStock(variantId: Int, batchId: Int, qty: Int, reason: String) {
        viewModelScope.launch {
            try {
                repository.adjustInventory(variantId, batchId, qty, reason)
            } catch (e: Exception) {
                // handle error
            }
        }
    }

    // 6. Add Customer
    fun addCustomer(name: String, company: String?, address: String?, phone: String?, email: String?, type: String) {
        viewModelScope.launch {
            repository.insertCustomer(
                Customer(
                    name = name,
                    company = company,
                    address = address,
                    phone = phone,
                    email = email,
                    customerType = type
                )
            )
        }
    }

    // 7. Add Draft Invoice Item
    fun addDraftInvoiceItem(variant: Variant, batch: Batch?, quantity: Int, discountPercent: Double) {
        val customer = selectedCustomerForInvoice.value ?: return
        val price = if (customer.customerType == "wholesale") variant.wholesalePrice else variant.retailPrice
        val lineTotalBeforeDiscount = price * quantity
        val lineTotal = lineTotalBeforeDiscount * (1.0 - (discountPercent / 100.0))

        val item = InvoiceItem(
            invoiceId = 0, // Assigned later
            variantId = variant.id,
            batchId = batch?.id,
            quantity = quantity,
            unitPrice = price,
            discountPercent = discountPercent,
            lineTotal = Math.round(lineTotal * 100.0) / 100.0
        )
        draftInvoiceItems.value = draftInvoiceItems.value + item
    }

    fun removeDraftInvoiceItem(index: Int) {
        val list = draftInvoiceItems.value.toMutableList()
        if (index in list.indices) {
            list.removeAt(index)
            draftInvoiceItems.value = list
        }
    }

    // 8. Submit Final Invoice
    fun submitInvoice(notes: String?, dueDate: String, onComplete: () -> Unit) {
        val customer = selectedCustomerForInvoice.value ?: return
        val items = draftInvoiceItems.value
        if (items.isEmpty()) return

        val (subtotal, taxAmount, totalAmount) = invoiceTotals.value
        val discount = invoiceDiscount.value

        viewModelScope.launch {
            val invoiceNumber = "INV-${Calendar.getInstance().get(Calendar.YEAR)}-${(1000..9999).random()}"
            val newInvoice = Invoice(
                invoiceNumber = invoiceNumber,
                customerId = customer.id,
                customerTypeAtInvoice = customer.customerType,
                subtotal = subtotal,
                discountAmount = discount,
                taxAmount = taxAmount,
                totalAmount = totalAmount,
                paymentStatus = "pending",
                status = "confirmed",
                notes = notes,
                issuedAt = System.currentTimeMillis(),
                dueDate = dueDate,
                createdBy = 1
            )

            repository.createInvoice(newInvoice, items)
            
            // Reset states
            selectedCustomerForInvoice.value = null
            draftInvoiceItems.value = emptyList()
            invoiceDiscount.value = 0.0
            
            onComplete()
        }
    }

    // 9. Update Invoice Status (delivered state triggers automatic ledger & balance adjustments)
    fun updateInvoiceStatus(invoiceId: Int, status: String) {
        viewModelScope.launch {
            repository.updateInvoiceStatus(invoiceId, status)
        }
    }

    // 10. Soft-delete invoice
    fun deleteInvoice(invoiceId: Int) {
        viewModelScope.launch {
            repository.softDeleteInvoice(invoiceId)
        }
    }

    // 11. Create Portfolio Lookbook
    fun submitPortfolio(name: String, description: String, selectedProducts: List<Product>, customNotes: Map<Int, String>, onComplete: () -> Unit) {
        viewModelScope.launch {
            val pId = repository.createPortfolio(
                Portfolio(
                    name = name,
                    description = description,
                    status = "generated",
                    createdBy = 1,
                    pdfUrl = "https://ceyvanaspices.com/portfolios/PF-${(10000..99999).random()}.pdf",
                    imageUrl = "spices_hero" // Use standard hero or general logo as catalog cover
                ),
                emptyList()
            )

            // Save items
            val items = selectedProducts.mapIndexed { idx, prod ->
                PortfolioItem(
                    portfolioId = pId.toInt(),
                    productId = prod.id,
                    variantId = null, // General highlight
                    sortOrder = idx,
                    customNote = customNotes[prod.id] ?: "Premium Ceylon Spices export batch. Sourced directly."
                )
            }
            
            // Insert each
            for (item in items) {
                db.appDao().insertPortfolioItem(item)
            }

            onComplete()
        }
    }

    suspend fun getItemsForInvoice(invoiceId: Int): List<InvoiceItem> {
        return repository.getItemsForInvoice(invoiceId)
    }

    fun getItemsForPortfolio(portfolioId: Int): Flow<List<PortfolioItem>> {
        return repository.getItemsForPortfolio(portfolioId)
    }

    // 12. Save Company Settings
    fun saveSettings(companyName: String, legalName: String, address: String, phone: String, phoneSecondary: String, email: String) {
        viewModelScope.launch {
            val current = companySettings.value
            repository.saveCompanySettings(
                current.copy(
                    companyName = companyName,
                    legalName = legalName,
                    address = address,
                    phone = phone,
                    phoneSecondary = phoneSecondary,
                    email = email,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }
}
