package com.example.data.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "roles")
data class Role(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String, // admin, staff, sales_rep
    val permissions: String = "{}"
)

@Entity(tableName = "users")
data class User(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    @ColumnInfo(name = "role_id") val roleId: Int,
    val username: String,
    val email: String,
    @ColumnInfo(name = "password_hash") val passwordHash: String,
    @ColumnInfo(name = "full_name") val fullName: String?,
    val phone: String?,
    @ColumnInfo(name = "is_active") val isActive: Boolean = true,
    @ColumnInfo(name = "last_login") val lastLogin: Long? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "categories")
data class Category(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val description: String?,
    @ColumnInfo(name = "parent_id") val parentId: Int? = null,
    @ColumnInfo(name = "sort_order") val sortOrder: Int = 0,
    @ColumnInfo(name = "is_active") val isActive: Boolean = true,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "products")
data class Product(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    @ColumnInfo(name = "category_id") val categoryId: Int?,
    val name: String,
    val brand: String?,
    val description: String?,
    val ingredients: String?,
    @ColumnInfo(name = "usage_instructions") val usageInstructions: String?,
    @ColumnInfo(name = "country_of_origin") val countryOfOrigin: String = "Sri Lanka",
    val status: String = "active", // active, inactive, archived
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "product_images")
data class ProductImage(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    @ColumnInfo(name = "product_id") val productId: Int,
    @ColumnInfo(name = "image_url") val imageUrl: String,
    @ColumnInfo(name = "thumbnail_url") val thumbnailUrl: String?,
    @ColumnInfo(name = "sort_order") val sortOrder: Int = 0, // 0 to 2
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "variants")
data class Variant(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    @ColumnInfo(name = "product_id") val productId: Int,
    @ColumnInfo(name = "variant_size_id") val variantSizeId: Int, // 1 to 6
    @ColumnInfo(name = "size_label") val sizeLabel: String, // 25g, 50g, 100g, 250g, 500g, 1Kg
    @ColumnInfo(name = "weight_grams") val weightGrams: Int, // 25, 50, 100, 250, 500, 1000
    @ColumnInfo(name = "variant_description") val variantDescription: String?,
    @ColumnInfo(name = "retail_price") val retailPrice: Double,
    @ColumnInfo(name = "wholesale_price") val wholesalePrice: Double,
    val sku: String,
    val barcode: String?,
    @ColumnInfo(name = "min_stock_level") val minStockLevel: Int = 10,
    @ColumnInfo(name = "max_stock_level") val maxStockLevel: Int = 1000,
    val status: String = "active",
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "batches")
data class Batch(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    @ColumnInfo(name = "variant_id") val variantId: Int,
    @ColumnInfo(name = "batch_number") val batchNumber: String,
    @ColumnInfo(name = "manufacturing_date") val manufacturingDate: String, // YYYY-MM-DD
    @ColumnInfo(name = "expiry_date") val expiryDate: String, // YYYY-MM-DD
    @ColumnInfo(name = "quantity_received") val quantityReceived: Int = 0,
    @ColumnInfo(name = "quantity_remaining") val quantityRemaining: Int = 0,
    @ColumnInfo(name = "unit_cost") val unitCost: Double?,
    val status: String = "active", // active, expired, depleted
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "inventory_transactions")
data class InventoryTransaction(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    @ColumnInfo(name = "variant_id") val variantId: Int,
    @ColumnInfo(name = "batch_id") val batchId: Int?,
    @ColumnInfo(name = "transaction_type") val transactionType: String, // stock_in, stock_out, adjustment, sale_return
    val quantity: Int, // positive in, negative out
    val reason: String?,
    @ColumnInfo(name = "reference_id") val referenceId: Int?,
    @ColumnInfo(name = "reference_type") val referenceType: String?, // invoice, manual_adjustment
    @ColumnInfo(name = "created_by") val createdBy: Int?,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "customers")
data class Customer(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val company: String?,
    val address: String?,
    val phone: String?,
    val email: String?,
    @ColumnInfo(name = "customer_type") val customerType: String = "retail", // retail, wholesale
    @ColumnInfo(name = "loyalty_status") val loyaltyStatus: String = "standard",
    @ColumnInfo(name = "outstanding_balance") val outstandingBalance: Double = 0.0,
    @ColumnInfo(name = "is_active") val isActive: Boolean = true,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "invoices")
data class Invoice(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    @ColumnInfo(name = "invoice_number") val invoiceNumber: String,
    @ColumnInfo(name = "customer_id") val customerId: Int,
    @ColumnInfo(name = "customer_type_at_invoice") val customerTypeAtInvoice: String, // retail, wholesale
    val subtotal: Double = 0.0,
    @ColumnInfo(name = "discount_amount") val discountAmount: Double = 0.0,
    @ColumnInfo(name = "tax_amount") val taxAmount: Double = 0.0,
    @ColumnInfo(name = "total_amount") val totalAmount: Double = 0.0,
    @ColumnInfo(name = "payment_status") val paymentStatus: String = "pending", // pending, paid, partial, refunded
    val status: String = "pending", // pending, confirmed, packed, shipped, delivered, cancelled
    val notes: String?,
    @ColumnInfo(name = "issued_at") val issuedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "due_date") val dueDate: String?,
    @ColumnInfo(name = "created_by") val createdBy: Int?,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "deleted_at") val deletedAt: Long? = null // soft-delete
)

@Entity(tableName = "invoice_items")
data class InvoiceItem(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    @ColumnInfo(name = "invoice_id") val invoiceId: Int,
    @ColumnInfo(name = "variant_id") val variantId: Int,
    @ColumnInfo(name = "batch_id") val batchId: Int?,
    val quantity: Int,
    @ColumnInfo(name = "unit_price") val unitPrice: Double,
    @ColumnInfo(name = "discount_percent") val discountPercent: Double = 0.0,
    @ColumnInfo(name = "line_total") val lineTotal: Double
)

@Entity(tableName = "accounting_entries")
data class AccountingEntry(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    @ColumnInfo(name = "invoice_id") val invoiceId: Int?,
    @ColumnInfo(name = "entry_type") val entryType: String, // revenue, tax, cost_of_goods, discount
    @ColumnInfo(name = "account_category") val accountCategory: String, // sales_revenue, sales_tax, cogs
    val amount: Double,
    val description: String?,
    @ColumnInfo(name = "transaction_date") val transactionDate: String, // YYYY-MM-DD
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "portfolios")
data class Portfolio(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val description: String?,
    @ColumnInfo(name = "pdf_url") val pdfUrl: String?,
    @ColumnInfo(name = "image_url") val imageUrl: String?,
    val status: String = "draft", // draft, generated, shared
    @ColumnInfo(name = "created_by") val createdBy: Int?,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "portfolio_items")
data class PortfolioItem(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    @ColumnInfo(name = "portfolio_id") val portfolioId: Int,
    @ColumnInfo(name = "product_id") val productId: Int,
    @ColumnInfo(name = "variant_id") val variantId: Int?,
    @ColumnInfo(name = "sort_order") val sortOrder: Int = 0,
    @ColumnInfo(name = "custom_note") val customNote: String?
)

@Entity(tableName = "company_settings")
data class CompanySettings(
    @PrimaryKey val id: Int = 1,
    @ColumnInfo(name = "company_name") val companyName: String = "CEYVANA PREMIUM CEYLON SPICES",
    @ColumnInfo(name = "legal_name") val legalName: String = "Ceylomira Global Export (PVT) Ltd",
    val address: String = "66, Sikaradeniya, Marapana, Ratnapura, Sri Lanka",
    val phone: String = "+94 71 222 0905",
    @ColumnInfo(name = "phone_secondary") val phoneSecondary: String = "+94 74 325 5339",
    val email: String = "ceyvanainfo@gmail.com",
    @ColumnInfo(name = "logo_url") val logoUrl: String? = null,
    @ColumnInfo(name = "brand_primary_color") val brandPrimaryColor: String = "#D4AF37",
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)
