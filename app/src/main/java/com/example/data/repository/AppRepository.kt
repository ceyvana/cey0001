package com.example.data.repository

import com.example.data.dao.AppDao
import com.example.data.model.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import java.text.SimpleDateFormat
import java.util.*

class AppRepository(private val appDao: AppDao) {

    // --- Flow Streams ---
    val categories: Flow<List<Category>> = appDao.getAllCategories()
    val products: Flow<List<Product>> = appDao.getAllProducts()
    val variants: Flow<List<Variant>> = appDao.getAllVariants()
    val batches: Flow<List<Batch>> = appDao.getAllBatches()
    val transactions: Flow<List<InventoryTransaction>> = appDao.getAllTransactions()
    val customers: Flow<List<Customer>> = appDao.getAllCustomers()
    val invoices: Flow<List<Invoice>> = appDao.getAllInvoices()
    val accountingEntries: Flow<List<AccountingEntry>> = appDao.getAllAccountingEntries()
    val portfolios: Flow<List<Portfolio>> = appDao.getAllPortfolios()
    val companySettings: Flow<CompanySettings?> = appDao.getCompanySettingsFlow()
    val users: Flow<List<User>> = appDao.getAllUsers()

    // --- Category Actions ---
    suspend fun insertCategory(category: Category) = appDao.insertCategory(category)
    suspend fun deleteCategory(category: Category) = appDao.deleteCategory(category)

    // --- Product Actions ---
    suspend fun insertProduct(product: Product): Long = appDao.insertProduct(product)
    suspend fun getProductById(id: Int): Product? = appDao.getProductById(id)
    suspend fun deleteProduct(product: Product) = appDao.deleteProduct(product)

    // --- Product Image Actions ---
    fun getImagesForProduct(productId: Int): Flow<List<ProductImage>> = appDao.getImagesForProduct(productId)
    suspend fun insertProductImage(productImage: ProductImage) = appDao.insertProductImage(productImage)

    // --- Variant Actions ---
    fun getVariantsForProduct(productId: Int): Flow<List<Variant>> = appDao.getVariantsForProduct(productId)
    suspend fun getVariantById(id: Int): Variant? = appDao.getVariantById(id)
    suspend fun insertVariant(variant: Variant) = appDao.insertVariant(variant)
    suspend fun deleteVariant(variant: Variant) = appDao.deleteVariant(variant)

    // --- Batch Actions ---
    fun getBatchesForVariant(variantId: Int): Flow<List<Batch>> = appDao.getBatchesForVariant(variantId)
    suspend fun getBatchById(id: Int): Batch? = appDao.getBatchById(id)
    suspend fun insertBatch(batch: Batch): Long {
        val id = appDao.insertBatch(batch)
        // Log transaction for new batch stock-in
        appDao.insertTransaction(
            InventoryTransaction(
                variantId = batch.variantId,
                batchId = id.toInt(),
                transactionType = "stock_in",
                quantity = batch.quantityReceived,
                reason = "Initial batch allocation: ${batch.batchNumber}",
                referenceId = id.toInt(),
                referenceType = "manual_adjustment",
                createdBy = 1
            )
        )
        return id
    }

    suspend fun updateBatch(batch: Batch) = appDao.updateBatch(batch)

    // --- Inventory Transaction Actions ---
    suspend fun adjustInventory(variantId: Int, batchId: Int, quantity: Int, reason: String) {
        val batch = appDao.getBatchById(batchId) ?: return
        val newQuantity = batch.quantityRemaining + quantity
        if (newQuantity < 0) throw Exception("Insufficient inventory in batch")
        
        appDao.updateBatch(batch.copy(quantityRemaining = newQuantity))
        appDao.insertTransaction(
            InventoryTransaction(
                variantId = variantId,
                batchId = batchId,
                transactionType = if (quantity >= 0) "stock_in" else "stock_out",
                quantity = quantity,
                reason = reason,
                referenceId = batchId,
                referenceType = "manual_adjustment",
                createdBy = 1
            )
        )
    }

    // --- Customer Actions ---
    suspend fun getCustomerById(id: Int): Customer? = appDao.getCustomerById(id)
    suspend fun insertCustomer(customer: Customer) = appDao.insertCustomer(customer)
    suspend fun updateCustomer(customer: Customer) = appDao.updateCustomer(customer)

    // --- Invoice Actions ---
    suspend fun getInvoiceById(id: Int): Invoice? = appDao.getInvoiceById(id)
    suspend fun getItemsForInvoice(invoiceId: Int): List<InvoiceItem> = appDao.getItemsForInvoice(invoiceId)
    fun getItemsForInvoiceFlow(invoiceId: Int): Flow<List<InvoiceItem>> = appDao.getItemsForInvoiceFlow(invoiceId)

    // Core Business Logic: Creating a new invoice and applying inventory deduction trigger
    suspend fun createInvoice(invoice: Invoice, items: List<InvoiceItem>): Long {
        val invoiceId = appDao.insertInvoice(invoice).toInt()
        val formattedInvoiceId = invoiceId

        for (item in items) {
            val invoiceItem = item.copy(invoiceId = formattedInvoiceId)
            appDao.insertInvoiceItem(invoiceItem)

            // Trigger emulation: deduct inventory from batch
            if (invoiceItem.batchId != null) {
                val batch = appDao.getBatchById(invoiceItem.batchId)
                if (batch != null) {
                    val updatedBatch = batch.copy(
                        quantityRemaining = batch.quantityRemaining - invoiceItem.quantity
                    )
                    appDao.updateBatch(updatedBatch)

                    // Log inventory transaction (stock out)
                    appDao.insertTransaction(
                        InventoryTransaction(
                            variantId = invoiceItem.variantId,
                            batchId = invoiceItem.batchId,
                            transactionType = "stock_out",
                            quantity = -invoiceItem.quantity,
                            reason = "Invoice Item Deduction",
                            referenceId = formattedInvoiceId,
                            referenceType = "invoice",
                            createdBy = 1
                        )
                    )
                }
            }
        }

        // Check if invoice is delivered immediately
        if (invoice.status == "delivered") {
            applyDeliveredInvoiceAccounting(formattedInvoiceId)
        }

        return formattedInvoiceId.toLong()
    }

    // Soft delete invoice
    suspend fun softDeleteInvoice(invoiceId: Int) {
        val invoice = appDao.getInvoiceById(invoiceId) ?: return
        val updatedInvoice = invoice.copy(
            deletedAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        appDao.updateInvoice(updatedInvoice)

        // Reverse stock deductions if unpaid/not delivered, or just note soft-deleted
        // For simplicity, we just mark deleted.
    }

    // Core Business Logic: Emulating SQL Delivered Accounting triggers
    suspend fun updateInvoiceStatus(invoiceId: Int, newStatus: String) {
        val invoice = appDao.getInvoiceById(invoiceId) ?: return
        val oldStatus = invoice.status
        
        val updatedInvoice = invoice.copy(
            status = newStatus,
            updatedAt = System.currentTimeMillis()
        )
        appDao.updateInvoice(updatedInvoice)

        // Trigger action: transitioned to 'delivered'
        if (newStatus == "delivered" && oldStatus != "delivered") {
            applyDeliveredInvoiceAccounting(invoiceId)
        }
    }

    private suspend fun applyDeliveredInvoiceAccounting(invoiceId: Int) {
        val invoice = appDao.getInvoiceById(invoiceId) ?: return
        val dateString = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(invoice.issuedAt))

        // 1. Revenue Entry
        appDao.insertAccountingEntry(
            AccountingEntry(
                invoiceId = invoiceId,
                entryType = "revenue",
                accountCategory = "sales_revenue",
                amount = invoice.totalAmount,
                description = "Revenue from Invoice ${invoice.invoiceNumber}",
                transactionDate = dateString
            )
        )

        // 2. Tax Entry (if applicable)
        if (invoice.taxAmount > 0) {
            appDao.insertAccountingEntry(
                AccountingEntry(
                    invoiceId = invoiceId,
                    entryType = "tax",
                    accountCategory = "sales_tax",
                    amount = invoice.taxAmount,
                    description = "Tax from Invoice ${invoice.invoiceNumber}",
                    transactionDate = dateString
                )
            )
        }

        // 3. Discount Entry (if applicable, as a cost/reduction)
        if (invoice.discountAmount > 0) {
            appDao.insertAccountingEntry(
                AccountingEntry(
                    invoiceId = invoiceId,
                    entryType = "discount",
                    accountCategory = "discount",
                    amount = invoice.discountAmount,
                    description = "Discount from Invoice ${invoice.invoiceNumber}",
                    transactionDate = dateString
                )
            )
        }

        // 4. Update customer outstanding balance if not paid immediately
        if (invoice.paymentStatus != "paid") {
            val customer = appDao.getCustomerById(invoice.customerId)
            if (customer != null) {
                val updatedCustomer = customer.copy(
                    outstandingBalance = customer.outstandingBalance + invoice.totalAmount,
                    updatedAt = System.currentTimeMillis()
                )
                appDao.updateCustomer(updatedCustomer)
            }
        }
    }

    // --- Portfolio Actions ---
    suspend fun createPortfolio(portfolio: Portfolio, items: List<PortfolioItem>): Long {
        val portfolioId = appDao.insertPortfolio(portfolio).toInt()
        appDao.deleteItemsForPortfolio(portfolioId)
        for (item in items) {
            appDao.insertPortfolioItem(item.copy(portfolioId = portfolioId))
        }
        return portfolioId.toLong()
    }

    fun getItemsForPortfolio(portfolioId: Int): Flow<List<PortfolioItem>> = appDao.getItemsForPortfolio(portfolioId)
    suspend fun deletePortfolio(portfolio: Portfolio) = appDao.deletePortfolio(portfolio)

    // --- Company Settings Actions ---
    suspend fun saveCompanySettings(settings: CompanySettings) = appDao.insertCompanySettings(settings)

    // --- Database Seeding ---
    suspend fun seedDatabaseIfEmpty() {
        val existingCats = appDao.getAllCategories().firstOrNull() ?: emptyList()
        if (existingCats.isNotEmpty()) {
            return // Database already seeded
        }

        // 1. Seed Roles and User
        appDao.insertUser(
            User(
                id = 1,
                roleId = 1,
                username = "admin",
                email = "epicsmmcinfo@gmail.com",
                passwordHash = "argon2_or_similar",
                fullName = "Admin Manager",
                phone = "+94 71 222 0905",
                isActive = true
            )
        )

        // 2. Seed Settings
        appDao.insertCompanySettings(CompanySettings())

        // 3. Seed Categories
        val c1 = appDao.insertCategory(Category(name = "Whole Spices", description = "Premium handpicked whole Ceylon spices", sortOrder = 1))
        val c2 = appDao.insertCategory(Category(name = "Ground Powders", description = "Finely ground organic spices", sortOrder = 2))
        val c3 = appDao.insertCategory(Category(name = "Gourmet Blends", description = "Traditional and modern export spice recipes", sortOrder = 3))

        // 4. Seed Products
        val p1Id = appDao.insertProduct(
            Product(
                categoryId = c1.toInt(),
                name = "Ceylon Cinnamon Quills (Alba)",
                brand = "CEYVANA PREMIUM",
                description = "Prized thin golden pipes of true cinnamon (Cinnamomum verum) from southern Sri Lanka. Alba is the highest possible grade with exquisite aroma and sweetness.",
                ingredients = "100% True Ceylon Cinnamon (Alba Grade)",
                usageInstructions = "Infuse in hot drinks, desserts, premium curries, or chew directly as a dietary supplement.",
                countryOfOrigin = "Sri Lanka",
                status = "active"
            )
        )

        val p2Id = appDao.insertProduct(
            Product(
                categoryId = c1.toInt(),
                name = "Organic Black Pepper Corns",
                brand = "CEYVANA ORGANIC",
                description = "High piperine black pepper berries sun-dried on organic estates in Matale. Offers a sharp, pungent kick and deep woody aroma.",
                ingredients = "100% Organic Ceylon Black Pepper Corns",
                usageInstructions = "Grind fresh onto savory entrees, salad dressings, or slow-cook whole in rich stews.",
                countryOfOrigin = "Sri Lanka",
                status = "active"
            )
        )

        val p3Id = appDao.insertProduct(
            Product(
                categoryId = c1.toInt(),
                name = "Premium Green Cardamom (LHG)",
                brand = "CEYVANA PREMIUM",
                description = "Bold, hand-sorted Light Green Cardamom pods from our high-elevation central plantations. Immensely aromatic with refreshing sweet eucalyptus notes.",
                ingredients = "100% Premium Ceylon Cardamom Pods",
                usageInstructions = "Slightly crush pods and add to biryani, desserts, herbal tea, or export coffees.",
                countryOfOrigin = "Sri Lanka",
                status = "active"
            )
        )

        // 5. Seed 6 Variants per product
        val sizes = listOf(
            Pair("25g", 25),
            Pair("50g", 50),
            Pair("100g", 100),
            Pair("250g", 250),
            Pair("500g", 500),
            Pair("1Kg", 1000)
        )

        // Base prices multiplier: Cinnamon (Alba) is very premium, pepper is standard, cardamom is high
        val vList = mutableListOf<Variant>()
        for ((idx, size) in sizes.withIndex()) {
            val weight = size.second
            val sizeLabel = size.first
            val variantSizeId = idx + 1

            // Cinnamon Alba Variants
            val cinWholesale = when (sizeLabel) {
                "25g" -> 4.50; "50g" -> 8.00; "100g" -> 15.00; "250g" -> 35.00; "500g" -> 65.00; else -> 120.00
            }
            vList.add(
                Variant(
                    productId = p1Id.toInt(),
                    variantSizeId = variantSizeId,
                    sizeLabel = sizeLabel,
                    weightGrams = weight,
                    variantDescription = "Premium Alba Cinnamon in $sizeLabel export-grade packaging",
                    retailPrice = cinWholesale * 1.25,
                    wholesalePrice = cinWholesale,
                    sku = "CEY-CIN-ALB-${sizeLabel.uppercase()}",
                    barcode = "7625128001${idx}",
                    minStockLevel = 10,
                    maxStockLevel = 1000
                )
            )

            // Black Pepper Variants
            val pepWholesale = when (sizeLabel) {
                "25g" -> 2.50; "50g" -> 4.20; "100g" -> 7.50; "250g" -> 16.00; "500g" -> 28.00; else -> 52.00
            }
            vList.add(
                Variant(
                    productId = p2Id.toInt(),
                    variantSizeId = variantSizeId,
                    sizeLabel = sizeLabel,
                    weightGrams = weight,
                    variantDescription = "Organic Black Pepper corns in $sizeLabel moisture-lock pack",
                    retailPrice = pepWholesale * 1.2,
                    wholesalePrice = pepWholesale,
                    sku = "CEY-PEP-ORG-${sizeLabel.uppercase()}",
                    barcode = "7625128002${idx}",
                    minStockLevel = 15,
                    maxStockLevel = 1500
                )
            )

            // Cardamom LHG Variants
            val carWholesale = when (sizeLabel) {
                "25g" -> 5.50; "50g" -> 10.00; "100g" -> 18.00; "250g" -> 42.00; "500g" -> 78.00; else -> 145.00
            }
            vList.add(
                Variant(
                    productId = p3Id.toInt(),
                    variantSizeId = variantSizeId,
                    sizeLabel = sizeLabel,
                    weightGrams = weight,
                    variantDescription = "Ceylon Green Cardamom LHG in $sizeLabel gold-embossed bag",
                    retailPrice = carWholesale * 1.3,
                    wholesalePrice = carWholesale,
                    sku = "CEY-CAR-LHG-${sizeLabel.uppercase()}",
                    barcode = "7625128003${idx}",
                    minStockLevel = 8,
                    maxStockLevel = 800
                )
            )
        }

        // Insert variants and retrieve database IDs
        val variantDbIds = mutableListOf<Long>()
        for (v in vList) {
            val vId = appDao.insertVariant(v)
            variantDbIds.add(vId)
        }

        // 6. Seed Batches (For a couple of variants so there's active stock)
        // Cinnamon 1Kg (variantId at index 5 in product 1 - let's find the ID we inserted)
        val cin1KgId = variantDbIds[5].toInt()
        val cin100gId = variantDbIds[2].toInt()
        val pep500gId = variantDbIds[10].toInt()
        val car250gId = variantDbIds[15].toInt()

        appDao.insertBatch(
            Batch(
                variantId = cin1KgId,
                batchNumber = "B-CINALB-2026-01",
                manufacturingDate = "2026-05-10",
                expiryDate = "2028-05-10",
                quantityReceived = 200,
                quantityRemaining = 185,
                unitCost = 75.0,
                status = "active"
            )
        )
        appDao.insertBatch(
            Batch(
                variantId = cin100gId,
                batchNumber = "B-CINALB-2026-02",
                manufacturingDate = "2026-06-01",
                expiryDate = "2028-06-01",
                quantityReceived = 1000,
                quantityRemaining = 880,
                unitCost = 9.5,
                status = "active"
            )
        )
        appDao.insertBatch(
            Batch(
                variantId = pep500gId,
                batchNumber = "B-PEPORG-2026-01",
                manufacturingDate = "2026-04-15",
                expiryDate = "2028-04-15",
                quantityReceived = 500,
                quantityRemaining = 460,
                unitCost = 18.0,
                status = "active"
            )
        )
        appDao.insertBatch(
            Batch(
                variantId = car250gId,
                batchNumber = "B-CARLHG-2026-01",
                manufacturingDate = "2026-05-20",
                expiryDate = "2028-05-20",
                quantityReceived = 300,
                quantityRemaining = 290,
                unitCost = 28.0,
                status = "active"
            )
        )

        // Add corresponding manual transactions
        appDao.insertTransaction(InventoryTransaction(variantId = cin1KgId, batchId = 1, transactionType = "stock_in", quantity = 200, reason = "Imported from Matara factory", referenceId = 1, referenceType = "manual_adjustment", createdBy = 1))
        appDao.insertTransaction(InventoryTransaction(variantId = cin100gId, batchId = 2, transactionType = "stock_in", quantity = 1000, reason = "Imported from Matara factory", referenceId = 2, referenceType = "manual_adjustment", createdBy = 1))
        appDao.insertTransaction(InventoryTransaction(variantId = pep500gId, batchId = 3, transactionType = "stock_in", quantity = 500, reason = "Matale organic crop batch", referenceId = 3, referenceType = "manual_adjustment", createdBy = 1))
        appDao.insertTransaction(InventoryTransaction(variantId = car250gId, batchId = 4, transactionType = "stock_in", quantity = 300, reason = "Kandy highlands harvest", referenceId = 4, referenceType = "manual_adjustment", createdBy = 1))

        // 7. Seed Customers
        val cust1 = appDao.insertCustomer(
            Customer(
                name = "Elite Spices London",
                company = "Elite Spices UK Ltd",
                address = "45 High Street, London, EC1A 1BB, United Kingdom",
                phone = "+44 20 7946 0958",
                email = "procurement@elitespices.co.uk",
                customerType = "wholesale",
                loyaltyStatus = "gold",
                outstandingBalance = 1800.0,
                isActive = true
            )
        )
        val cust2 = appDao.insertCustomer(
            Customer(
                name = "Ceylon Mira Distributors",
                company = "CeylonMira Colombo",
                address = "12 Galle Road, Colombo 03, Sri Lanka",
                phone = "+94 11 234 5678",
                email = "sales@ceylonmira.lk",
                customerType = "wholesale",
                loyaltyStatus = "platinum",
                outstandingBalance = 0.0,
                isActive = true
            )
        )
        val cust3 = appDao.insertCustomer(
            Customer(
                name = "Samantha Perera",
                company = null,
                address = "88 Flower Road, Colombo 07, Sri Lanka",
                phone = "+94 77 123 4567",
                email = "samantha.p@gmail.com",
                customerType = "retail",
                loyaltyStatus = "standard",
                outstandingBalance = 0.0,
                isActive = true
            )
        )

        // 8. Seed some initial sales/invoices and their ledger entries
        // DELIVERED INVOICE (will auto-log revenue and tax)
        val inv1Date = System.currentTimeMillis() - 7 * 24 * 60 * 60 * 1000L // 7 days ago
        val inv1 = Invoice(
            id = 1,
            invoiceNumber = "INV-2026-0001",
            customerId = cust1.toInt(),
            customerTypeAtInvoice = "wholesale",
            subtotal = 1800.0,
            discountAmount = 0.0,
            taxAmount = 144.0,
            totalAmount = 1944.0,
            paymentStatus = "partial",
            status = "delivered",
            notes = "Export shipment via Colombo Port. 15 packs of Cinnamon 1Kg.",
            issuedAt = inv1Date,
            dueDate = "2026-07-30",
            createdBy = 1
        )
        appDao.insertInvoice(inv1)
        
        // Save invoice items
        appDao.insertInvoiceItem(
            InvoiceItem(
                invoiceId = 1,
                variantId = cin1KgId,
                batchId = 1,
                quantity = 15,
                unitPrice = 120.0,
                discountPercent = 0.0,
                lineTotal = 1800.0
            )
        )
        // Adjust batch quantity remaining manually since we're seeding
        val b1 = appDao.getBatchById(1)
        if (b1 != null) {
            appDao.updateBatch(b1.copy(quantityRemaining = 185))
        }

        // Add ledger entries for inv1 manually as seeds
        val inv1DateStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(inv1Date))
        appDao.insertAccountingEntry(AccountingEntry(invoiceId = 1, entryType = "revenue", accountCategory = "sales_revenue", amount = 1944.0, description = "Revenue from Invoice INV-2026-0001", transactionDate = inv1DateStr))
        appDao.insertAccountingEntry(AccountingEntry(invoiceId = 1, entryType = "tax", accountCategory = "sales_tax", amount = 144.0, description = "Tax from Invoice INV-2026-0001", transactionDate = inv1DateStr))
        
        // PENDING INVOICE
        val inv2 = Invoice(
            id = 2,
            invoiceNumber = "INV-2026-0002",
            customerId = cust3.toInt(),
            customerTypeAtInvoice = "retail",
            subtotal = 114.0,
            discountAmount = 10.0,
            taxAmount = 0.0,
            totalAmount = 104.0,
            paymentStatus = "pending",
            status = "confirmed",
            notes = "In-store pickup. Black pepper & Cardamom.",
            issuedAt = System.currentTimeMillis() - 2 * 24 * 60 * 60 * 1000L,
            dueDate = "2026-07-10",
            createdBy = 1
        )
        appDao.insertInvoice(inv2)
        appDao.insertInvoiceItem(InvoiceItem(invoiceId = 2, variantId = pep500gId, batchId = 3, quantity = 2, unitPrice = 33.60, lineTotal = 67.20))
        appDao.insertInvoiceItem(InvoiceItem(invoiceId = 2, variantId = car250gId, batchId = 4, quantity = 1, unitPrice = 46.80, lineTotal = 46.80))
    }
}
