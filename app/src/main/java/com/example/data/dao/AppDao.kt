package com.example.data.dao

import androidx.room.*
import com.example.data.model.*
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {

    // --- CATEGORIES ---
    @Query("SELECT * FROM categories ORDER BY sort_order ASC, name ASC")
    fun getAllCategories(): Flow<List<Category>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(category: Category): Long

    @Delete
    suspend fun deleteCategory(category: Category)

    // --- PRODUCTS ---
    @Query("SELECT * FROM products WHERE status != 'archived' ORDER BY name ASC")
    fun getAllProducts(): Flow<List<Product>>

    @Query("SELECT * FROM products WHERE id = :id")
    suspend fun getProductById(id: Int): Product?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: Product): Long

    @Delete
    suspend fun deleteProduct(product: Product)

    // --- PRODUCT IMAGES ---
    @Query("SELECT * FROM product_images WHERE product_id = :productId ORDER BY sort_order ASC")
    fun getImagesForProduct(productId: Int): Flow<List<ProductImage>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProductImage(productImage: ProductImage): Long

    @Query("DELETE FROM product_images WHERE product_id = :productId")
    suspend fun deleteImagesForProduct(productId: Int)

    // --- VARIANTS ---
    @Query("SELECT * FROM variants ORDER BY product_id ASC, weight_grams ASC")
    fun getAllVariants(): Flow<List<Variant>>

    @Query("SELECT * FROM variants WHERE product_id = :productId ORDER BY weight_grams ASC")
    fun getVariantsForProduct(productId: Int): Flow<List<Variant>>

    @Query("SELECT * FROM variants WHERE id = :id")
    suspend fun getVariantById(id: Int): Variant?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVariant(variant: Variant): Long

    @Delete
    suspend fun deleteVariant(variant: Variant)

    // --- BATCHES ---
    @Query("SELECT * FROM batches ORDER BY expiry_date ASC")
    fun getAllBatches(): Flow<List<Batch>>

    @Query("SELECT * FROM batches WHERE variant_id = :variantId ORDER BY expiry_date ASC")
    fun getBatchesForVariant(variantId: Int): Flow<List<Batch>>

    @Query("SELECT * FROM batches WHERE id = :id")
    suspend fun getBatchById(id: Int): Batch?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBatch(batch: Batch): Long

    @Update
    suspend fun updateBatch(batch: Batch)

    // --- INVENTORY TRANSACTIONS ---
    @Query("SELECT * FROM inventory_transactions ORDER BY created_at DESC")
    fun getAllTransactions(): Flow<List<InventoryTransaction>>

    @Query("SELECT * FROM inventory_transactions WHERE variant_id = :variantId ORDER BY created_at DESC")
    fun getTransactionsForVariant(variantId: Int): Flow<List<InventoryTransaction>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: InventoryTransaction): Long

    // --- CUSTOMERS ---
    @Query("SELECT * FROM customers WHERE is_active = 1 ORDER BY name ASC")
    fun getAllCustomers(): Flow<List<Customer>>

    @Query("SELECT * FROM customers WHERE id = :id")
    suspend fun getCustomerById(id: Int): Customer?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomer(customer: Customer): Long

    @Update
    suspend fun updateCustomer(customer: Customer)

    // --- INVOICES ---
    @Query("SELECT * FROM invoices WHERE deleted_at IS NULL ORDER BY issued_at DESC")
    fun getAllInvoices(): Flow<List<Invoice>>

    @Query("SELECT * FROM invoices WHERE id = :id AND deleted_at IS NULL")
    suspend fun getInvoiceById(id: Int): Invoice?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInvoice(invoice: Invoice): Long

    @Update
    suspend fun updateInvoice(invoice: Invoice)

    // --- INVOICE ITEMS ---
    @Query("SELECT * FROM invoice_items WHERE invoice_id = :invoiceId")
    suspend fun getItemsForInvoice(invoiceId: Int): List<InvoiceItem>

    @Query("SELECT * FROM invoice_items WHERE invoice_id = :invoiceId")
    fun getItemsForInvoiceFlow(invoiceId: Int): Flow<List<InvoiceItem>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInvoiceItem(item: InvoiceItem): Long

    // --- ACCOUNTING ENTRIES ---
    @Query("SELECT * FROM accounting_entries ORDER BY transaction_date DESC, created_at DESC")
    fun getAllAccountingEntries(): Flow<List<AccountingEntry>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccountingEntry(entry: AccountingEntry): Long

    // --- PORTFOLIOS ---
    @Query("SELECT * FROM portfolios ORDER BY updated_at DESC")
    fun getAllPortfolios(): Flow<List<Portfolio>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPortfolio(portfolio: Portfolio): Long

    @Delete
    suspend fun deletePortfolio(portfolio: Portfolio)

    // --- PORTFOLIO ITEMS ---
    @Query("SELECT * FROM portfolio_items WHERE portfolio_id = :portfolioId ORDER BY sort_order ASC")
    fun getItemsForPortfolio(portfolioId: Int): Flow<List<PortfolioItem>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPortfolioItem(item: PortfolioItem): Long

    @Query("DELETE FROM portfolio_items WHERE portfolio_id = :portfolioId")
    suspend fun deleteItemsForPortfolio(portfolioId: Int)

    // --- COMPANY SETTINGS ---
    @Query("SELECT * FROM company_settings WHERE id = 1")
    fun getCompanySettingsFlow(): Flow<CompanySettings?>

    @Query("SELECT * FROM company_settings WHERE id = 1")
    suspend fun getCompanySettings(): CompanySettings?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCompanySettings(settings: CompanySettings): Long

    // --- USERS ---
    @Query("SELECT * FROM users ORDER BY username ASC")
    fun getAllUsers(): Flow<List<User>>

    @Query("SELECT * FROM users WHERE id = :id")
    suspend fun getUserById(id: Int): User?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: User): Long
}
