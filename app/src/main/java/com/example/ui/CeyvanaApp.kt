package com.example.ui

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.data.model.*
import com.example.ui.theme.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CeyvanaApp(
    viewModel: CeyvanaViewModel = viewModel()
) {
    val currentTab by viewModel.currentTab.collectAsState()
    val companySettings by viewModel.companySettings.collectAsState()

    var showSplash by remember { mutableStateOf(true) }

    if (showSplash) {
        CeyvanaSplashScreen(onNavigateToLogin = { showSplash = false })
    } else {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ceyvana_logo),
                                contentDescription = "Ceyvana Logo",
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.White)
                                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                                    .padding(2.dp)
                            )
                            Column {
                                Text(
                                    text = companySettings.companyName,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = companySettings.legalName,
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    actions = {
                        Box(
                            modifier = Modifier
                                .padding(end = 12.dp)
                                .background(
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = "Active User",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Admin (Staff ID #1)",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                )
            },
            bottomBar = {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 8.dp,
                    modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                ) {
                    val tabs = listOf(
                        Triple("dashboard", "Dashboard", Icons.Default.Dashboard),
                        Triple("products", "Inventory", Icons.Default.Inventory2),
                        Triple("invoices", "Sales Orders", Icons.Default.ReceiptLong),
                        Triple("customers", "Customers", Icons.Default.People),
                        Triple("accounting", "Ledger", Icons.Default.AccountBalance),
                        Triple("portfolios", "Portfolios", Icons.Default.AutoStories),
                        Triple("settings", "Settings", Icons.Default.Settings)
                    )

                    tabs.forEach { (route, label, icon) ->
                        NavigationBarItem(
                            selected = currentTab == route,
                            onClick = { viewModel.currentTab.value = route },
                            icon = { Icon(imageVector = icon, contentDescription = label) },
                            label = { Text(text = label, fontSize = 10.sp) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primary,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                unselectedTextColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            ),
                            modifier = Modifier.testTag("tab_$route")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (currentTab) {
                    "dashboard" -> DashboardScreen(viewModel)
                    "products" -> ProductsScreen(viewModel)
                    "invoices" -> InvoicesScreen(viewModel)
                    "customers" -> CustomersScreen(viewModel)
                    "accounting" -> AccountingScreen(viewModel)
                    "portfolios" -> PortfoliosScreen(viewModel)
                    "settings" -> SettingsScreen(viewModel)
                }
            }
        }
    }
}

// ==========================================
// 1. DASHBOARD SCREEN
// ==========================================
@Composable
fun DashboardScreen(viewModel: CeyvanaViewModel) {
    val invoices by viewModel.invoices.collectAsState()
    val customers by viewModel.customers.collectAsState()
    val variants by viewModel.variants.collectAsState()
    val batches by viewModel.batches.collectAsState()

    // Derived dashboard calculations
    val deliveredInvoices = invoices.filter { it.status == "delivered" }
    val totalRevenue = deliveredInvoices.sumOf { it.totalAmount }
    val totalOutstanding = customers.sumOf { it.outstandingBalance }

    // Map variant ID to available stock sum
    val variantStockMap = remember(batches) {
        batches.groupBy { it.variantId }.mapValues { (_, bList) -> bList.sumOf { it.quantityRemaining } }
    }

    val lowStockVariants = variants.filter { variant ->
        val stock = variantStockMap[variant.id] ?: 0
        stock <= variant.minStockLevel
    }

    val activeBatchesCount = batches.filter { it.quantityRemaining > 0 }.size

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            // Authentic Ceyvana Brand Header
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ceyvana_logo),
                        contentDescription = "Ceyvana Brand Logo",
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "CEYVANA",
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = MaterialTheme.colorScheme.primary,
                            letterSpacing = 1.2.sp
                        )
                        Text(
                            text = "Pure Origin. Timeless Flavor.",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Ceylon Premium Spices ERP & Export Lookbook Engine",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                }
            }
        }

        item {
            // Premium Spices Hero Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(RoundedCornerShape(16.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.spices_hero),
                    contentDescription = "Ceylon Spices Banner",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp)
                ) {
                    Text(
                        text = "CEYVANA Spices ERP",
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Real-time Ceylon Spice stock tracking, automated ledger booking & export lookbook generation.",
                        color = Color.White.copy(alpha = 0.8f),
                        fontSize = 11.sp
                    )
                }
            }
        }

        // Key Metric Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Key Business Metrics",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetricCard(
                        title = "Invoiced Revenue",
                        value = "$${String.format("%.2f", totalRevenue)}",
                        subtitle = "From delivered sales",
                        icon = Icons.Default.TrendingUp,
                        tint = SuccessGreen,
                        modifier = Modifier.weight(1f)
                    )
                    MetricCard(
                        title = "Outstanding Balances",
                        value = "$${String.format("%.2f", totalOutstanding)}",
                        subtitle = "Wholesale credit tracking",
                        icon = Icons.Default.AccountBalanceWallet,
                        tint = PendingOrange,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetricCard(
                        title = "Low Stock Items",
                        value = "${lowStockVariants.size} sizes",
                        subtitle = "Stock <= Min Level",
                        icon = Icons.Default.Warning,
                        tint = if (lowStockVariants.isNotEmpty()) ErrorRed else SuccessGreen,
                        modifier = Modifier.weight(1f)
                    )
                    MetricCard(
                        title = "Active Batches",
                        value = "$activeBatchesCount",
                        subtitle = "Under physical custody",
                        icon = Icons.Default.Analytics,
                        tint = ShippedBlue,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Low Stock Alert Warnings
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.NotificationImportant,
                            contentDescription = "Alerts",
                            tint = if (lowStockVariants.isNotEmpty()) ErrorRed else SuccessGreen
                        )
                        Text(
                            text = if (lowStockVariants.isNotEmpty()) "Critical Stock Alerts" else "Inventory Healthy",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))

                    if (lowStockVariants.isEmpty()) {
                        Text(
                            text = "All spices pack sizes have healthy inventory levels across current batches.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            lowStockVariants.take(4).forEach { variant ->
                                val currentStock = variantStockMap[variant.id] ?: 0
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = variant.sku,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.sp
                                        )
                                        Text(
                                            text = "Muted Description: ${variant.variantDescription ?: ""}",
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .background(
                                                color = ErrorRed.copy(alpha = 0.15f),
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "$currentStock remaining",
                                            color = ErrorRed,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MetricCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    fontWeight = FontWeight.Medium
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                fontSize = 9.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
            )
        }
    }
}

// ==========================================
// 2. PRODUCTS SCREEN (INVENTORY)
// ==========================================
@Composable
fun ProductsScreen(viewModel: CeyvanaViewModel) {
    val categories by viewModel.categories.collectAsState()
    val variants by viewModel.variants.collectAsState()
    val batches by viewModel.batches.collectAsState()
    val filteredProducts by viewModel.filteredProducts.collectAsState()
    val selectedCatFilter by viewModel.selectedCategoryFilter.collectAsState()
    var showAddProductDialog by remember { mutableStateOf(false) }
    var selectedProductForDetail by remember { mutableStateOf<Product?>(null) }

    val variantStockMap = remember(batches) {
        batches.groupBy { it.variantId }.mapValues { (_, bList) -> bList.sumOf { it.quantityRemaining } }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            // Category Quick Filter Bar
            Text(
                text = "Spices Categories",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedCatFilter == null,
                    onClick = { viewModel.selectedCategoryFilter.value = null },
                    label = { Text("All Products") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    )
                )
                categories.forEach { cat ->
                    FilterChip(
                        selected = selectedCatFilter?.id == cat.id,
                        onClick = { viewModel.selectedCategoryFilter.value = cat },
                        label = { Text(cat.name) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }
            }

            // Products list
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Export Catalog Inventory",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "${filteredProducts.size} Items Found",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))

            if (filteredProducts.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "Empty",
                            modifier = Modifier.size(48.dp),
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "No products found in this category.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredProducts) { product ->
                        val productVariants = variants.filter { it.productId == product.id }
                        val totalStock = productVariants.sumOf { variantStockMap[it.id] ?: 0 }

                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedProductForDetail = product }
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = product.name,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Brand: ${product.brand ?: "Ceyvana"}",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .background(
                                                color = if (totalStock > 0) SuccessGreen.copy(alpha = 0.15f) else ErrorRed.copy(alpha = 0.15f),
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "$totalStock units in stock",
                                            color = if (totalStock > 0) SuccessGreen else ErrorRed,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = product.description ?: "",
                                    maxLines = 2,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), RoundedCornerShape(4.dp))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(text = "Origin: ${product.countryOfOrigin}", fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.1f), RoundedCornerShape(4.dp))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(text = "6 Standard Sizes (25g - 1Kg)", fontSize = 9.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Add Product Floating Action Button
        FloatingActionButton(
            onClick = { showAddProductDialog = true },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(24.dp)
                .testTag("add_product_fab")
        ) {
            Icon(imageVector = Icons.Default.Add, contentDescription = "Add Product")
        }
    }

    // dialogs
    if (showAddProductDialog) {
        AddProductDialog(viewModel = viewModel, onDismiss = { showAddProductDialog = false })
    }

    if (selectedProductForDetail != null) {
        ProductDetailsDialog(
            product = selectedProductForDetail!!,
            viewModel = viewModel,
            variantStockMap = variantStockMap,
            onDismiss = { selectedProductForDetail = null }
        )
    }
}

// Add Product Dialog Form
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddProductDialog(viewModel: CeyvanaViewModel, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var brand by remember { mutableStateOf("CEYVANA PREMIUM") }
    var description by remember { mutableStateOf("") }
    var ingredients by remember { mutableStateOf("") }
    var usage by remember { mutableStateOf("") }
    var selectedCatId by remember { mutableStateOf(0) }
    var baseWholesalePrice by remember { mutableStateOf("") }

    val categories by viewModel.categories.collectAsState()

    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
        ) {
            LazyColumn(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Text(
                        text = "Register New Spice Product",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Adding a product automatically creates 6 fixed trade sizes (25g, 50g, 100g, 250g, 500g, 1Kg) with relative weights & retail prices.",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }

                item {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Product Name (e.g. Ceylon Mace)") },
                        modifier = Modifier.fillMaxWidth().testTag("product_name_input")
                    )
                }

                item {
                    OutlinedTextField(
                        value = brand,
                        onValueChange = { brand = it },
                        label = { Text("Brand Name") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    // Category selector drop down representation
                    Text("Select Category", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        categories.forEach { cat ->
                            FilterChip(
                                selected = selectedCatId == cat.id,
                                onClick = { selectedCatId = cat.id },
                                label = { Text(cat.name) }
                            )
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = baseWholesalePrice,
                        onValueChange = { baseWholesalePrice = it },
                        label = { Text("Base Wholesale Price (for 500g, e.g. 15.00)") },
                        modifier = Modifier.fillMaxWidth().testTag("product_base_price_input")
                    )
                }

                item {
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Product Description") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    OutlinedTextField(
                        value = ingredients,
                        onValueChange = { ingredients = it },
                        label = { Text("Ingredients") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    OutlinedTextField(
                        value = usage,
                        onValueChange = { usage = it },
                        label = { Text("Usage Instructions") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TextButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                            Text("Cancel")
                        }
                        Button(
                            onClick = {
                                val price = baseWholesalePrice.toDoubleOrNull() ?: 10.0
                                viewModel.addProduct(
                                    name = name,
                                    brand = brand,
                                    description = description,
                                    ingredients = ingredients,
                                    usage = usage,
                                    categoryId = selectedCatId,
                                    baseWholesalePrice = price
                                )
                                onDismiss()
                            },
                            enabled = name.isNotBlank() && selectedCatId != 0,
                            modifier = Modifier.weight(1f).testTag("save_product_button")
                        ) {
                            Text("Save Spices")
                        }
                    }
                }
            }
        }
    }
}

// Product Details & Batches view
@Composable
fun ProductDetailsDialog(
    product: Product,
    viewModel: CeyvanaViewModel,
    variantStockMap: Map<Int, Int>,
    onDismiss: () -> Unit
) {
    val variants by viewModel.variants.collectAsState()
    val productVariants = variants.filter { it.productId == product.id }
    val batches by viewModel.batches.collectAsState()

    var showAddBatchForVariant by remember { mutableStateOf<Variant?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.85f)
                .padding(8.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = product.name,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Brand: ${product.brand ?: "Ceyvana"}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        Text(
                            text = "Product Specifications",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Description: ${product.description ?: "None"}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                        Text(
                            text = "Ingredients: ${product.ingredients ?: "100% Pure"}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                        Text(
                            text = "Usage: ${product.usageInstructions ?: "Various"}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                        Divider(modifier = Modifier.padding(vertical = 10.dp))
                    }

                    item {
                        Text(
                            text = "Commercial Pack Sizes & Batches",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }

                    items(productVariants) { variant ->
                        val stock = variantStockMap[variant.id] ?: 0
                        val variantBatches = batches.filter { it.variantId == variant.id && it.quantityRemaining > 0 }

                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "Size: ${variant.sizeLabel} (Weight: ${variant.weightGrams}g)",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                        Text(
                                            text = "SKU: ${variant.sku}",
                                            fontSize = 9.sp,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                        )
                                        Text(
                                            text = "Wholesale: $${String.format("%.2f", variant.wholesalePrice)}  |  Retail: $${String.format("%.2f", variant.retailPrice)}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Box(
                                            modifier = Modifier
                                                .background(
                                                    color = if (stock > variant.minStockLevel) SuccessGreen.copy(alpha = 0.15f) else ErrorRed.copy(alpha = 0.15f),
                                                    shape = RoundedCornerShape(8.dp)
                                                )
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = "$stock in stock",
                                                color = if (stock > variant.minStockLevel) SuccessGreen else ErrorRed,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Button(
                                            onClick = { showAddBatchForVariant = variant },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                            modifier = Modifier.height(28.dp)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(10.dp))
                                                Text("Add Batch", fontSize = 9.sp)
                                            }
                                        }
                                    }
                                }

                                // Batches breakdown
                                if (variantBatches.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(text = "Active Batches:", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    variantBatches.forEach { batch ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(start = 4.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "- Batch #${batch.batchNumber} (Exp: ${batch.expiryDate})",
                                                fontSize = 9.sp,
                                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                                            )
                                            Text(
                                                text = "${batch.quantityRemaining}/${batch.quantityReceived} remaining",
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddBatchForVariant != null) {
        AddBatchDialog(
            variant = showAddBatchForVariant!!,
            viewModel = viewModel,
            onDismiss = { showAddBatchForVariant = null }
        )
    }
}

// Add Batch Dialog
@Composable
fun AddBatchDialog(variant: Variant, viewModel: CeyvanaViewModel, onDismiss: () -> Unit) {
    var batchNo by remember { mutableStateOf("B-${variant.sku.take(6)}-${(100..999).random()}") }
    var qtyReceived by remember { mutableStateOf("100") }
    var unitCost by remember { mutableStateOf("5.50") }
    var mfgDate by remember { mutableStateOf("2026-07-01") }
    var expDate by remember { mutableStateOf("2028-07-01") }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Deposit Inventory Batch",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Variant size SKU: ${variant.sku}",
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                )

                OutlinedTextField(
                    value = batchNo,
                    onValueChange = { batchNo = it },
                    label = { Text("Batch Number") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = qtyReceived,
                    onValueChange = { qtyReceived = it },
                    label = { Text("Quantity Deposited (Units)") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = unitCost,
                    onValueChange = { unitCost = it },
                    label = { Text("Acquisition Unit Cost ($)") },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = mfgDate,
                        onValueChange = { mfgDate = it },
                        label = { Text("Mfg Date (YYYY-MM-DD)") },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = expDate,
                        onValueChange = { expDate = it },
                        label = { Text("Expiry Date (YYYY-MM-DD)") },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TextButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            val qty = qtyReceived.toIntOrNull() ?: 100
                            val cost = unitCost.toDoubleOrNull() ?: 5.0
                            viewModel.addBatch(
                                variantId = variant.id,
                                batchNumber = batchNo,
                                mfgDate = mfgDate,
                                expDate = expDate,
                                qty = qty,
                                unitCost = cost
                            )
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Deposit")
                    }
                }
            }
        }
    }
}

// ==========================================
// 3. INVOICES SCREEN (SALES & DISPATCH)
// ==========================================
@Composable
fun InvoicesScreen(viewModel: CeyvanaViewModel) {
    val invoices by viewModel.invoices.collectAsState()
    val customers by viewModel.customers.collectAsState()
    var showDraftCreator by remember { mutableStateOf(false) }
    var selectedInvoiceForDetail by remember { mutableStateOf<Invoice?>(null) }

    val customerMap = remember(customers) { customers.associateBy { it.id } }

    Box(modifier = Modifier.fillMaxSize()) {
        if (showDraftCreator) {
            DraftInvoiceCreator(viewModel = viewModel, onDismiss = { showDraftCreator = false })
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Sales Invoices Directory",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Button(
                        onClick = { showDraftCreator = true },
                        modifier = Modifier.testTag("create_invoice_toggle")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("New Invoice", fontSize = 11.sp)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))

                if (invoices.isEmpty()) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(imageVector = Icons.Default.Receipt, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("No Invoices logged yet. Register a draft order.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(invoices) { invoice ->
                            val customer = customerMap[invoice.customerId]
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedInvoiceForDetail = invoice }
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = "Invoice #${invoice.invoiceNumber}",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp
                                            )
                                            Text(
                                                text = "To: ${customer?.name ?: "Unknown Customer"} (${invoice.customerTypeAtInvoice.uppercase()})",
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .background(
                                                    color = when (invoice.status) {
                                                        "delivered" -> SuccessGreen.copy(alpha = 0.15f)
                                                        "confirmed" -> ShippedBlue.copy(alpha = 0.15f)
                                                        else -> PendingOrange.copy(alpha = 0.15f)
                                                    },
                                                    shape = RoundedCornerShape(12.dp)
                                                )
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = invoice.status.uppercase(),
                                                color = when (invoice.status) {
                                                    "delivered" -> SuccessGreen
                                                    "confirmed" -> ShippedBlue
                                                    else -> PendingOrange
                                                },
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Issued: " + SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(invoice.issuedAt)),
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                        )
                                        Text(
                                            text = "Total: $${String.format("%.2f", invoice.totalAmount)}",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (selectedInvoiceForDetail != null) {
        InvoiceDetailsDialog(
            invoice = selectedInvoiceForDetail!!,
            viewModel = viewModel,
            customerMap = customerMap,
            onDismiss = { selectedInvoiceForDetail = null }
        )
    }
}

// Full Draft Invoice Creator View
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DraftInvoiceCreator(viewModel: CeyvanaViewModel, onDismiss: () -> Unit) {
    val customers by viewModel.customers.collectAsState()
    val products by viewModel.products.collectAsState()
    val variants by viewModel.variants.collectAsState()
    val batches by viewModel.batches.collectAsState()

    val selectedCust by viewModel.selectedCustomerForInvoice.collectAsState()
    val draftItems by viewModel.draftInvoiceItems.collectAsState()
    val subtotalTaxTotal by viewModel.invoiceTotals.collectAsState()
    var discountStr by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var dueDate by remember { mutableStateOf("2026-08-01") }

    // Item adding sub-state
    var selectedProductToAdd by remember { mutableStateOf<Product?>(null) }
    var selectedVariantToAdd by remember { mutableStateOf<Variant?>(null) }
    var selectedBatchToAdd by remember { mutableStateOf<Batch?>(null) }
    var quantityToAdd by remember { mutableStateOf("10") }
    var itemDiscountPercent by remember { mutableStateOf("0") }

    val activeBatchesForVariant = remember(selectedVariantToAdd, batches) {
        if (selectedVariantToAdd == null) emptyList()
        else batches.filter { it.variantId == selectedVariantToAdd!!.id && it.quantityRemaining > 0 }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Compose New Sales Order",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                IconButton(onClick = onDismiss) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
                }
            }
        }

        // 1. Select Customer
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(text = "Step 1: Bill-To Customer Selection", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(6.dp))

                    if (selectedCust == null) {
                        Text("Select customer from active client files:", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            customers.forEach { customer ->
                                Box(
                                    modifier = Modifier
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f), RoundedCornerShape(8.dp))
                                        .border(0.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(8.dp))
                                        .clickable { viewModel.selectedCustomerForInvoice.value = customer }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(text = customer.name, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(text = "Client: ${selectedCust!!.name}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text(
                                    text = "Wholesale Credit Access: ${selectedCust!!.customerType.uppercase()} (Outstanding: $${selectedCust!!.outstandingBalance})",
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                )
                            }
                            TextButton(onClick = { viewModel.selectedCustomerForInvoice.value = null }) {
                                Text("Change Client", fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }

        // 2. Add Line Items (Enable only if customer chosen)
        if (selectedCust != null) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(text = "Step 2: Deposit Order Line Items", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)

                        // Select Product
                        Text("Product:", fontSize = 10.sp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            products.forEach { p ->
                                FilterChip(
                                    selected = selectedProductToAdd?.id == p.id,
                                    onClick = {
                                        selectedProductToAdd = p
                                        selectedVariantToAdd = null
                                        selectedBatchToAdd = null
                                    },
                                    label = { Text(p.name, fontSize = 10.sp) }
                                )
                            }
                        }

                        // Select Variant of Product
                        if (selectedProductToAdd != null) {
                            val availVariants = variants.filter { it.productId == selectedProductToAdd!!.id }
                            Text("Pack Size Variant:", fontSize = 10.sp)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                availVariants.forEach { v ->
                                    FilterChip(
                                        selected = selectedVariantToAdd?.id == v.id,
                                        onClick = {
                                            selectedVariantToAdd = v
                                            selectedBatchToAdd = null
                                        },
                                        label = { Text(v.sizeLabel, fontSize = 10.sp) }
                                    )
                                }
                            }
                        }

                        // Select Batch of Variant
                        if (selectedVariantToAdd != null) {
                            Text("Physical Stock Batch:", fontSize = 10.sp)
                            if (activeBatchesForVariant.isEmpty()) {
                                Text("⚠️ NO STOCK IN CURRENT BATCHES!", color = ErrorRed, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            } else {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    activeBatchesForVariant.forEach { b ->
                                        FilterChip(
                                            selected = selectedBatchToAdd?.id == b.id,
                                            onClick = { selectedBatchToAdd = b },
                                            label = { Text("Batch: ${b.batchNumber} (${b.quantityRemaining} left)", fontSize = 10.sp) }
                                        )
                                    }
                                }
                            }
                        }

                        // Select Quantity & Discount
                        if (selectedVariantToAdd != null && selectedBatchToAdd != null) {
                            val price = if (selectedCust!!.customerType == "wholesale") selectedVariantToAdd!!.wholesalePrice else selectedVariantToAdd!!.retailPrice
                            Text(
                                text = "Pricing Snapshot: $${String.format("%.2f", price)} per unit (${selectedCust!!.customerType} contract tier)",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = quantityToAdd,
                                    onValueChange = { quantityToAdd = it },
                                    label = { Text("Quantity") },
                                    modifier = Modifier.weight(1f).testTag("line_item_qty_input")
                                )
                                OutlinedTextField(
                                    value = itemDiscountPercent,
                                    onValueChange = { itemDiscountPercent = it },
                                    label = { Text("Item Discount (%)") },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Button(
                                onClick = {
                                    val qty = quantityToAdd.toIntOrNull() ?: 1
                                    val disc = itemDiscountPercent.toDoubleOrNull() ?: 0.0
                                    viewModel.addDraftInvoiceItem(selectedVariantToAdd!!, selectedBatchToAdd, qty, disc)

                                    // Reset adding selections
                                    selectedProductToAdd = null
                                    selectedVariantToAdd = null
                                    selectedBatchToAdd = null
                                    quantityToAdd = "10"
                                    itemDiscountPercent = "0"
                                },
                                modifier = Modifier.fillMaxWidth().testTag("add_line_item_button")
                            ) {
                                Text("Add Line Item to Invoice", fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }

        // 3. Current Invoice Items List
        if (draftItems.isNotEmpty()) {
            item {
                Text(text = "Sales Invoice Items Draft", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    draftItems.forEachIndexed { index, item ->
                        val v = variants.find { it.id == item.variantId }
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(text = v?.sku ?: "SKU", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    Text(text = "Qty: ${item.quantity} x $${String.format("%.2f", item.unitPrice)} (Less ${item.discountPercent}%)", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(text = "$${String.format("%.2f", item.lineTotal)}", fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(end = 8.dp))
                                    IconButton(
                                        onClick = { viewModel.removeDraftInvoiceItem(index) },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(imageVector = Icons.Default.Delete, contentDescription = "Remove", tint = ErrorRed, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Summary totals
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(text = "Step 3: Financial Calculations & Dispatch Notes", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)

                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = { Text("Logistics/Shipping Notes") },
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = dueDate,
                            onValueChange = { dueDate = it },
                            label = { Text("Invoice Credit Due Date (YYYY-MM-DD)") },
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(text = "Subtotal (USD):", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            Text(text = "$${String.format("%.2f", subtotalTaxTotal.first)}", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(text = "VAT/NBT Tax (8.0%):", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            Text(text = "$${String.format("%.2f", subtotalTaxTotal.second)}", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }

                        Divider()

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(text = "Invoice Grand Total:", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Text(text = "$${String.format("%.2f", subtotalTaxTotal.third)}", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                        }

                        Button(
                            onClick = {
                                viewModel.submitInvoice(notes, dueDate) {
                                    onDismiss()
                                }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("submit_invoice_button")
                        ) {
                            Text("Commit Order and Log Inventory Deduction", fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

// Invoice Detail and Trigger Transition dialog
@Composable
fun InvoiceDetailsDialog(
    invoice: Invoice,
    viewModel: CeyvanaViewModel,
    customerMap: Map<Int, Customer>,
    onDismiss: () -> Unit
) {
    val variants by viewModel.variants.collectAsState()
    val variantMap = remember(variants) { variants.associateBy { it.id } }

    var invoiceItems by remember { mutableStateOf<List<InvoiceItem>>(emptyList()) }
    var showSharingDialog by remember { mutableStateOf(false) }

    val customer = remember(invoice.customerId, customerMap) { customerMap[invoice.customerId] }

    if (showSharingDialog) {
        SharingPipelineDialog(
            title = "Invoice #${invoice.invoiceNumber}",
            type = "Invoice",
            customerName = customer?.name ?: "Unknown Customer",
            initialPhone = customer?.phone ?: "+94 71 222 0905",
            initialEmail = customer?.email ?: "importer@ceyvanaspices.com",
            onDismiss = { showSharingDialog = false }
        )
    }

    LaunchedEffect(invoice.id) {
        invoiceItems = viewModel.getItemsForInvoice(invoice.id)
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.8f)
                .padding(8.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Invoice Details",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "No: ${invoice.invoiceNumber}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        val customer = customerMap[invoice.customerId]
                        Text(text = "Customer Account File", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Text(text = "Client: ${customer?.name ?: "Unknown"}", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text(text = "Company: ${customer?.company ?: "None"}", fontSize = 11.sp)
                        Text(text = "Billing: ${customer?.address ?: "No Address"}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                        Divider(modifier = Modifier.padding(vertical = 8.dp))
                    }

                    item {
                        Text(text = "Sales Invoice Items Ledger", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }

                    items(invoiceItems) { item ->
                        val v = variantMap[item.variantId]
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(text = v?.sku ?: "Variant SKU", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text(text = "Qty: ${item.quantity}  x  $${String.format("%.2f", item.unitPrice)} (Less ${item.discountPercent}%)", fontSize = 10.sp)
                            }
                            Text(text = "$${String.format("%.2f", item.lineTotal)}", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    item {
                        Divider(modifier = Modifier.padding(vertical = 8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(text = "Subtotal:", fontSize = 11.sp)
                                Text(text = "$${String.format("%.2f", invoice.subtotal)}", fontSize = 11.sp)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(text = "VAT/NBT Tax:", fontSize = 11.sp)
                                Text(text = "$${String.format("%.2f", invoice.taxAmount)}", fontSize = 11.sp)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(text = "Grand Total:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                Text(text = "$${String.format("%.2f", invoice.totalAmount)}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }

                    item {
                        Divider(modifier = Modifier.padding(vertical = 10.dp))
                        Text(
                            text = "Triggers & Actions Control",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )

                        if (invoice.status != "delivered") {
                            Text(
                                text = "Transitioning order status to DELIVERED executes automatic bookkeeping journal entries and calculates outstanding account receivables.",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Button(
                                onClick = {
                                    viewModel.updateInvoiceStatus(invoice.id, "delivered")
                                    onDismiss()
                                },
                                modifier = Modifier.fillMaxWidth().testTag("mark_delivered_button")
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Simulate Dispatch Deliver (Trigger accounting)", fontSize = 11.sp)
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(SuccessGreen.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(imageVector = Icons.Default.VerifiedUser, contentDescription = null, tint = SuccessGreen)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Automated Accounting entries committed. Customer outstanding accounts updated.",
                                    fontSize = 10.sp,
                                    color = SuccessGreen,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = { showSharingDialog = true },
                            modifier = Modifier.fillMaxWidth().testTag("share_invoice_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Icon(imageVector = Icons.Default.Share, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Transmit & Share via Cloud Pipeline", fontSize = 11.sp)
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = {
                                viewModel.deleteInvoice(invoice.id)
                                onDismiss()
                            },
                            border = BorderStroke(1.dp, ErrorRed),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed),
                            modifier = Modifier.fillMaxWidth().testTag("delete_invoice_button")
                        ) {
                            Icon(imageVector = Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Soft-Delete Sales Invoice Record", fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// 4. CUSTOMERS SCREEN (ACCOUNTS DIRECTORY)
// ==========================================
@Composable
fun CustomersScreen(viewModel: CeyvanaViewModel) {
    val customers by viewModel.customers.collectAsState()
    var showAddCustomer by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Wholesale & Retail Clients",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                Button(
                    onClick = { showAddCustomer = true },
                    modifier = Modifier.testTag("add_customer_toggle")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Client", fontSize = 11.sp)
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))

            if (customers.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("No clients found.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(customers) { customer ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = customer.name,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                        Text(
                                            text = "Company: ${customer.company ?: "Private Individual"}",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .background(
                                                color = if (customer.customerType == "wholesale") SpiceGold.copy(alpha = 0.15f) else MaterialTheme.colorScheme.secondary.copy(alpha = 0.15f),
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = customer.customerType.uppercase(),
                                            color = if (customer.customerType == "wholesale") SpiceGold else MaterialTheme.colorScheme.secondary,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(text = "Phone: ${customer.phone ?: "None"}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                                        Text(text = "Email: ${customer.email ?: "None"}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(text = "Outstanding Debt", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                                        Text(
                                            text = "$${String.format("%.2f", customer.outstandingBalance)}",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = if (customer.outstandingBalance > 0) ErrorRed else SuccessGreen
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddCustomer) {
        AddCustomerDialog(viewModel = viewModel, onDismiss = { showAddCustomer = false })
    }
}

// Add Customer Dialog
@Composable
fun AddCustomerDialog(viewModel: CeyvanaViewModel, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var company by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("wholesale") } // wholesale or retail

    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Add Client Account",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.primary
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Contact Full Name") },
                    modifier = Modifier.fillMaxWidth().testTag("customer_name_input")
                )

                OutlinedTextField(
                    value = company,
                    onValueChange = { company = it },
                    label = { Text("Corporate/Company Name (Optional)") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Shipping/Billing Address") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone Number") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email Address") },
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Contract Class Type:", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilterChip(
                        selected = type == "wholesale",
                        onClick = { type = "wholesale" },
                        label = { Text("Wholesale Partner") }
                    )
                    FilterChip(
                        selected = type == "retail",
                        onClick = { type = "retail" },
                        label = { Text("Direct Retail Client") }
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TextButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            viewModel.addCustomer(name, company.takeIf { it.isNotBlank() }, address.takeIf { it.isNotBlank() }, phone.takeIf { it.isNotBlank() }, email.takeIf { it.isNotBlank() }, type)
                            onDismiss()
                        },
                        enabled = name.isNotBlank(),
                        modifier = Modifier.weight(1f).testTag("save_customer_button")
                    ) {
                        Text("Save Client")
                    }
                }
            }
        }
    }
}

// ==========================================
// 5. ACCOUNTING SCREEN (AUTOMATED BOOKKEEPING LEDGER)
// ==========================================
@Composable
fun AccountingScreen(viewModel: CeyvanaViewModel) {
    val entries by viewModel.accountingEntries.collectAsState()

    val totalRevenue = entries.filter { it.entryType == "revenue" }.sumOf { it.amount }
    val totalTax = entries.filter { it.entryType == "tax" }.sumOf { it.amount }
    val totalDiscount = entries.filter { it.entryType == "discount" }.sumOf { it.amount }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "Automated ERP Bookkeeping",
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "Entries are auto-logged in a double-entry representation when invoices transition to 'delivered'.",
            fontSize = 10.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
        )
        Spacer(modifier = Modifier.height(12.dp))

        // Small aggregate card
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.05f)),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Total Revenue", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text("$${String.format("%.2f", totalRevenue)}", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = SuccessGreen)
                }
                Column {
                    Text("Taxes (VAT/NBT)", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text("$${String.format("%.2f", totalTax)}", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = ShippedBlue)
                }
                Column {
                    Text("Total Discounts", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text("$${String.format("%.2f", totalDiscount)}", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = ErrorRed)
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = "Chronological General Ledger", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            Text(text = "${entries.size} entries", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
        }
        Spacer(modifier = Modifier.height(8.dp))

        if (entries.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("No ledger records. Ship/Deliver an invoice order first.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(entries) { entry ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .background(
                                                color = when (entry.entryType) {
                                                    "revenue" -> SuccessGreen.copy(alpha = 0.15f)
                                                    "tax" -> ShippedBlue.copy(alpha = 0.15f)
                                                    else -> ErrorRed.copy(alpha = 0.15f)
                                                },
                                                shape = RoundedCornerShape(4.dp)
                                            )
                                            .padding(horizontal = 4.dp, vertical = 2.dp)
                                    ) {
                                        Text(text = entry.accountCategory.uppercase(), fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Text(text = entry.transactionDate, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(text = entry.description ?: "", fontSize = 11.sp, fontWeight = FontWeight.Medium)
                            }
                            Text(
                                text = (if (entry.entryType == "revenue") "+" else "-") + "$${String.format("%.2f", entry.amount)}",
                                color = if (entry.entryType == "revenue") SuccessGreen else ErrorRed,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// 6. PORTFOLIOS SCREEN (EXPORT DESIGN LOOKBOOKS)
// ==========================================
@Composable
fun PortfoliosScreen(viewModel: CeyvanaViewModel) {
    val portfolios by viewModel.portfolios.collectAsState()
    val products by viewModel.products.collectAsState()
    var showCreatePortfolio by remember { mutableStateOf(false) }
    var selectedPortfolioForPreview by remember { mutableStateOf<Portfolio?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        if (showCreatePortfolio) {
            CreatePortfolioWizard(viewModel = viewModel, products = products, onDismiss = { showCreatePortfolio = false })
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Export Catalog Lookbooks",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Button(
                        onClick = { showCreatePortfolio = true },
                        modifier = Modifier.testTag("create_portfolio_toggle")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.LibraryBooks, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Generate Lookbook", fontSize = 11.sp)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))

                if (portfolios.isEmpty()) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("No Lookbooks created. Design one for global export sales pitches.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(portfolios) { pf ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedPortfolioForPreview = pf }
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(text = pf.name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        Box(
                                            modifier = Modifier
                                                .background(SpiceGold.copy(alpha = 0.15f), RoundedCornerShape(12.dp))
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Text(text = pf.status.uppercase(), color = SpiceGold, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(text = pf.description ?: "", fontSize = 11.sp, maxLines = 2, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                        Text(text = "PDF simulation generated", fontSize = 9.sp, color = SuccessGreen, fontWeight = FontWeight.Bold)
                                        Text(text = "Shared via export catalog", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (selectedPortfolioForPreview != null) {
        PortfolioPreviewDialog(
            portfolio = selectedPortfolioForPreview!!,
            viewModel = viewModel,
            onDismiss = { selectedPortfolioForPreview = null }
        )
    }
}

// Portfolio/Lookbook generator Wizard
@Composable
fun CreatePortfolioWizard(
    viewModel: CeyvanaViewModel,
    products: List<Product>,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("Premium Ceylon Export Selection " + SimpleDateFormat("MMM yyyy", Locale.getDefault()).format(Date())) }
    var description by remember { mutableStateOf("Bespoke luxury trade lookbook highlighting Alba Cinnamon, high-piperine organic black pepper & LHG Cardamom.") }
    val selectedProducts = remember { mutableStateListOf<Product>() }
    val customNotes = remember { mutableStateMapOf<Int, String>() }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Design Bespoke Lookbook",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                IconButton(onClick = onDismiss) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
                }
            }
        }

        item {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Lookbook Title") },
                modifier = Modifier.fillMaxWidth().testTag("portfolio_title_input")
            )
        }

        item {
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Lookbook Purpose / Introduction Description") },
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            Text(text = "Select Products to Feature:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        }

        items(products) { prod ->
            val isChecked = selectedProducts.contains(prod)
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, if (isChecked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        if (isChecked) selectedProducts.remove(prod) else selectedProducts.add(prod)
                    }
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = prod.name, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Checkbox(
                            checked = isChecked,
                            onCheckedChange = {
                                if (isChecked) selectedProducts.remove(prod) else selectedProducts.add(prod)
                            }
                        )
                    }

                    if (isChecked) {
                        Spacer(modifier = Modifier.height(4.dp))
                        var noteText by remember { mutableStateOf(customNotes[prod.id] ?: "") }
                        OutlinedTextField(
                            value = noteText,
                            onValueChange = {
                                noteText = it
                                customNotes[prod.id] = it
                            },
                            label = { Text("Custom lookbook quote or specification note for this product:") },
                            modifier = Modifier.fillMaxWidth(),
                            textStyle = LocalTextStyle.current.copy(fontSize = 11.sp)
                        )
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = {
                    viewModel.submitPortfolio(name, description, selectedProducts.toList(), customNotes.toMap()) {
                        onDismiss()
                    }
                },
                enabled = name.isNotBlank() && selectedProducts.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().testTag("submit_portfolio_button")
            ) {
                Text("Generate Digital Catalog Lookbook")
            }
        }
    }
}

// Beautiful Catalog Lookbook previewer
@Composable
fun PortfolioPreviewDialog(
    portfolio: Portfolio,
    viewModel: CeyvanaViewModel,
    onDismiss: () -> Unit
) {
    val itemsFlow = remember(portfolio.id) { viewModel.getItemsForPortfolio(portfolio.id) }
    val items by itemsFlow.collectAsState(emptyList())
    val products by viewModel.products.collectAsState()
    val companySettings by viewModel.companySettings.collectAsState()

    val productMap = remember(products) { products.associateBy { it.id } }
    var showSharingDialog by remember { mutableStateOf(false) }

    if (showSharingDialog) {
        SharingPipelineDialog(
            title = portfolio.name,
            type = "Portfolio",
            customerName = "Global Importer Partner",
            initialPhone = "+94 71 222 0905",
            initialEmail = "importer@ceyvanaspices.com",
            onDismiss = { showSharingDialog = false }
        )
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.85f)
                .padding(8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
            ) {
                // Header Image block
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.spices_hero),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.8f))
                                )
                            )
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .background(Color.Black.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                    ) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                    }

                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ceyvana_logo),
                            contentDescription = "Ceyvana Logo",
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.White)
                                .border(1.dp, SpiceGold.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                        )
                    }

                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(14.dp)
                    ) {
                        Text(text = companySettings.companyName, color = SpiceGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text(text = portfolio.name, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Introduction",
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = portfolio.description ?: "",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                    )
                    Divider()

                    Text(
                        text = "Featured Ceylon Spice Exotics",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.primary
                    )

                    items.forEachIndexed { index, pItem ->
                        val product = productMap[pItem.productId]
                        if (product != null) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, SpiceGold.copy(alpha = 0.25f)),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(text = "${index + 1}. ${product.name}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        Box(
                                            modifier = Modifier
                                                .background(SpiceGold.copy(alpha = 0.1f), RoundedCornerShape(4.dp))
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(text = product.brand ?: "Gourmet", color = SpiceGold, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(text = product.description ?: "", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Exporter Showcase Note:",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SpiceGold
                                    )
                                    Text(
                                        text = pItem.customNote ?: "Specially certified batch of true spices.",
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.05f), RoundedCornerShape(4.dp))
                                            .padding(6.dp)
                                    )
                                }
                            }
                        }
                    }

                    Divider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = "Simulated Catalog URL:", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                            Text(text = portfolio.pdfUrl ?: "", fontSize = 9.sp, color = ShippedBlue, fontWeight = FontWeight.Bold, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { showSharingDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(imageVector = Icons.Default.Share, contentDescription = null, modifier = Modifier.size(12.dp), tint = Color.White)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Transmit", fontSize = 10.sp, color = Color.White)
                                }
                            }
                            Button(onClick = onDismiss, colors = ButtonDefaults.buttonColors(containerColor = SpiceGold)) {
                                Text("Looks Great!", fontSize = 10.sp, color = Color.Black)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// 7. SETTINGS SCREEN (COMPANY METADATA)
// ==========================================
@Composable
fun SettingsScreen(viewModel: CeyvanaViewModel) {
    val settings by viewModel.companySettings.collectAsState()

    var name by remember(settings) { mutableStateOf(settings.companyName) }
    var legal by remember(settings) { mutableStateOf(settings.legalName) }
    var addr by remember(settings) { mutableStateOf(settings.address) }
    var ph by remember(settings) { mutableStateOf(settings.phone) }
    var ph2 by remember(settings) { mutableStateOf(settings.phoneSecondary) }
    var email by remember(settings) { mutableStateOf(settings.email) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Enterprise Header Configuration",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Set brand credentials used globally for trade invoices, automated ledger reports, and digital lookbooks.",
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
            Spacer(modifier = Modifier.height(6.dp))
        }

        item {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Display Trade Name") },
                modifier = Modifier.fillMaxWidth().testTag("settings_trade_name_input")
            )
        }

        item {
            OutlinedTextField(
                value = legal,
                onValueChange = { legal = it },
                label = { Text("Legal Exporter Corporate Entity") },
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            OutlinedTextField(
                value = addr,
                onValueChange = { addr = it },
                label = { Text("Registered Business / Estate Address") },
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = ph,
                    onValueChange = { ph = it },
                    label = { Text("Primary Hotline") },
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = ph2,
                    onValueChange = { ph2 = it },
                    label = { Text("Secondary Hotline") },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Global Inquiries Email") },
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = {
                    viewModel.saveSettings(name, legal, addr, ph, ph2, email)
                },
                enabled = name.isNotBlank() && legal.isNotBlank(),
                modifier = Modifier.fillMaxWidth().testTag("save_settings_button")
            ) {
                Text("Save Enterprise Configuration")
            }
        }
    }
}

@Composable
fun SharingPipelineDialog(
    title: String,
    type: String, // "Invoice" or "Portfolio"
    customerName: String,
    initialPhone: String,
    initialEmail: String,
    onDismiss: () -> Unit
) {
    var shareMethod by remember { mutableStateOf("WhatsApp") } // "WhatsApp" or "Email"
    var destination by remember { mutableStateOf(if (shareMethod == "WhatsApp") initialPhone else initialEmail) }

    // Track destination input when shareMethod changes
    LaunchedEffect(shareMethod) {
        destination = if (shareMethod == "WhatsApp") initialPhone else initialEmail
    }

    var pipelineState by remember { mutableStateOf("Idle") } // "Idle", "Running", "Success", "Failed"
    var currentStep by remember { mutableStateOf(-1) } // -1 (Idle), 0, 1, 2, 3 (Success)

    val consoleLogs = remember { mutableStateListOf<String>() }
    var pdfDownloadUrl by remember { mutableStateOf("") }

    val coroutineScope = rememberCoroutineScope()
    val clipboardManager = androidx.compose.ui.platform.LocalClipboardManager.current

    Dialog(onDismissRequest = { if (pipelineState != "Running") onDismiss() }) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ceyvana_logo),
                            contentDescription = "Ceyvana Logo",
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.White)
                                .border(1.dp, SpiceGold.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                        )
                        Column {
                            Text(
                                text = "Sharing Gateway",
                                fontFamily = androidx.compose.ui.text.font.FontFamily.SansSerif,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Ceyvana Transmit Pipeline",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                            )
                        }
                    }
                    if (pipelineState != "Running") {
                        IconButton(onClick = onDismiss) {
                            Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
                        }
                    }
                }

                Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                // Detail card
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = if (type == "Invoice") "TRANSMITTING INVOICE" else "TRANSMITTING LOOKBOOK CATALOG",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(text = "Recipient client: $customerName", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                    }
                }

                if (pipelineState == "Idle") {
                    // Method selection & input
                    Text(text = "1. Select Transmission Channel", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedCard(
                            onClick = { shareMethod = "WhatsApp" },
                            colors = CardDefaults.outlinedCardColors(
                                containerColor = if (shareMethod == "WhatsApp") MaterialTheme.colorScheme.primary.copy(alpha = 0.1f) else Color.Transparent
                            ),
                            border = BorderStroke(
                                width = if (shareMethod == "WhatsApp") 2.dp else 1.dp,
                                color = if (shareMethod == "WhatsApp") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp).fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Call,
                                    contentDescription = null,
                                    tint = if (shareMethod == "WhatsApp") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                )
                                Text(
                                    text = "WhatsApp Business",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (shareMethod == "WhatsApp") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        OutlinedCard(
                            onClick = { shareMethod = "Email" },
                            colors = CardDefaults.outlinedCardColors(
                                containerColor = if (shareMethod == "Email") MaterialTheme.colorScheme.primary.copy(alpha = 0.1f) else Color.Transparent
                            ),
                            border = BorderStroke(
                                width = if (shareMethod == "Email") 2.dp else 1.dp,
                                color = if (shareMethod == "Email") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp).fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Email,
                                    contentDescription = null,
                                    tint = if (shareMethod == "Email") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                )
                                Text(
                                    text = "Secure SMTP Email",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (shareMethod == "Email") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = destination,
                        onValueChange = { destination = it },
                        label = { Text(if (shareMethod == "WhatsApp") "WhatsApp Phone Number (with country code)" else "SMTP Target Email Address") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        leadingIcon = {
                            Icon(
                                imageVector = if (shareMethod == "WhatsApp") Icons.Default.Call else Icons.Default.Email,
                                contentDescription = null
                            )
                        }
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Button(
                        onClick = {
                            pipelineState = "Running"
                            currentStep = 0
                            consoleLogs.clear()
                            coroutineScope.launch {
                                val routeType = if (type == "Invoice") "invoices" else "portfolios"
                                val methodPath = shareMethod.lowercase()
                                consoleLogs.add("[CLIENT] POST /api/$routeType/{id}/share/$methodPath initiated...")
                                kotlinx.coroutines.delay(400)
                                consoleLogs.add("[SYSTEM] Initializing Ceyvana PDF Generation Engine (Puppeteer/Apache PDFBox)...")
                                kotlinx.coroutines.delay(600)
                                consoleLogs.add("[SYSTEM] Mapping brand identity schemas, legal metadata and star anise watermark...")
                                kotlinx.coroutines.delay(600)
                                consoleLogs.add("[SYSTEM] Success: Compiled high-fidelity 300DPI vector PDF document.")
                                currentStep = 1

                                // Step 2: Upload to Object Storage
                                kotlinx.coroutines.delay(800)
                                consoleLogs.add("[STORAGE] Connecting to Cloudflare R2 secure object storage vault...")
                                kotlinx.coroutines.delay(700)
                                consoleLogs.add("[STORAGE] Multi-part stream upload initiated to bucket 'ceyvana-vault-production'...")
                                kotlinx.coroutines.delay(800)
                                consoleLogs.add("[STORAGE] Chunk transmission verified. File hashed & committed successfully.")
                                currentStep = 2

                                // Step 3: Returns a pre-signed URL
                                kotlinx.coroutines.delay(800)
                                consoleLogs.add("[SECURITY] Generating pre-signed secure access credential (expires in 7 days)...")
                                kotlinx.coroutines.delay(600)
                                val rand = (100000..999999).random()
                                val docPrefix = if (type == "Invoice") "invoice_INV-$rand" else "lookbook_LB-$rand"
                                pdfDownloadUrl = "https://s3.cloudflare.com/ceyvana-vault-production/exports/${docPrefix}_signed.pdf?token=auth_${(1000..9999).random()}_expired"
                                consoleLogs.add("[SECURITY] Public pre-signed link issued: $pdfDownloadUrl")
                                currentStep = 3

                                // Step 4: Backend calls WhatsApp API or SMTP/Email API
                                kotlinx.coroutines.delay(800)
                                if (shareMethod == "WhatsApp") {
                                    consoleLogs.add("[GATEWAY] Handshaking with Meta WhatsApp Business Cloud API Gateway...")
                                    kotlinx.coroutines.delay(600)
                                    consoleLogs.add("[GATEWAY] POST https://graph.facebook.com/v18.0/{phone-number-id}/messages")
                                    consoleLogs.add("[GATEWAY] Verified target cellular channel: $destination")
                                    kotlinx.coroutines.delay(600)
                                    consoleLogs.add("[GATEWAY] Dispatched custom template 'ceyvana_document_notification' with R2 media reference link.")
                                    consoleLogs.add("[GATEWAY] API Status: 200 OK (Dispatched successfully. Message ID: wa_${(1000000..9999999).random()})")
                                } else {
                                    consoleLogs.add("[GATEWAY] Resolving MX records for: $destination")
                                    kotlinx.coroutines.delay(600)
                                    consoleLogs.add("[GATEWAY] Establishing encrypted TLS tunnel via SMTP port 587 (Ceyvana Relay)...")
                                    kotlinx.coroutines.delay(700)
                                    consoleLogs.add("[GATEWAY] Sending HTML email with 'Download Portfolio' button...")
                                    consoleLogs.add("[GATEWAY] Dispatched HTML5 high-contrast invoice newsletter payload...")
                                    consoleLogs.add("[GATEWAY] API Status: 250 Queue Accepted (SMTP ID: smtp_msg_${(100000..999999).random()})")
                                }
                                currentStep = 4
                                pipelineState = "Success"
                                consoleLogs.add("[SUCCESS] High-Level Generate → Store → Transmit sharing pipeline finished cleanly!")
                            }
                        },
                        enabled = destination.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(imageVector = Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Trigger Generate & Share Pipeline", fontSize = 12.sp)
                    }
                } else {
                    // Pipeline Running or Success
                    Text(text = "2. Pipeline Live Status", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        PipelineStepIndicator(
                            stepName = "Generate Branded PDF",
                            stepDesc = "Compiles high-quality Material 3 document structure",
                            status = when {
                                currentStep > 0 -> "Success"
                                currentStep == 0 -> "Running"
                                else -> "Idle"
                            }
                        )

                        PipelineStepIndicator(
                            stepName = "Store in Object Storage",
                            stepDesc = "Uploads generated PDF to Cloudflare R2 / S3 vault",
                            status = when {
                                currentStep > 1 -> "Success"
                                currentStep == 1 -> "Running"
                                else -> "Idle"
                            }
                        )

                        PipelineStepIndicator(
                            stepName = "Acquire Pre-Signed Access URL",
                            stepDesc = "Fetches secure time-bound public retrieval link",
                            status = when {
                                currentStep > 2 -> "Success"
                                currentStep == 2 -> "Running"
                                else -> "Idle"
                            }
                        )

                        PipelineStepIndicator(
                            stepName = if (shareMethod == "WhatsApp") "Call WhatsApp Cloud API" else "SMTP Email Server Relay",
                            stepDesc = "Dispatches secure message payload directly to client",
                            status = when {
                                currentStep > 3 -> "Success"
                                currentStep == 3 -> "Running"
                                else -> "Idle"
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = "3. Real-Time Cloud Engine Console Logs", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)

                    // Console output
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp)
                            .background(Color(0xFF151515), RoundedCornerShape(8.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                            .padding(10.dp)
                    ) {
                        val lazyListState = androidx.compose.foundation.lazy.rememberLazyListState()
                        LaunchedEffect(consoleLogs.size) {
                            if (consoleLogs.isNotEmpty()) {
                                lazyListState.animateScrollToItem(consoleLogs.size - 1)
                            }
                        }
                        androidx.compose.foundation.lazy.LazyColumn(
                            state = lazyListState,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(consoleLogs) { log ->
                                Text(
                                    text = log,
                                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                    fontSize = 8.sp,
                                    color = when {
                                        log.contains("[SUCCESS]") || log.contains("200 OK") || log.contains("250 Queue") || log.contains("Success:") -> SuccessGreen
                                        log.contains("[SECURITY]") -> ShippedBlue
                                        log.contains("[STORAGE]") -> SpiceGold
                                        log.contains("[GATEWAY]") -> MaterialTheme.colorScheme.primary
                                        else -> Color(0xFFDCDCDC)
                                    },
                                    modifier = Modifier.padding(bottom = 2.dp)
                                )
                            }
                        }
                    }

                    if (pipelineState == "Success") {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = SuccessGreen.copy(alpha = 0.12f)),
                            border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.3f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(18.dp))
                                    Text(text = "Transmission Confirmed", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = SuccessGreen)
                                }
                                Text(
                                    text = "Client has been notified! The pre-signed URL has been generated and dispatched via ${if (shareMethod == "WhatsApp") "WhatsApp" else "Email"}.",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color.Black.copy(alpha = 0.05f), RoundedCornerShape(6.dp))
                                        .padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(text = "Generated R2 / S3 Storage URL:", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                                        Text(
                                            text = pdfDownloadUrl,
                                            fontSize = 9.sp,
                                            color = ShippedBlue,
                                            maxLines = 1,
                                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(pdfDownloadUrl))
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(imageVector = Icons.Default.ContentCopy, contentDescription = "Copy link", modifier = Modifier.size(14.dp), tint = ShippedBlue)
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = onDismiss,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Text("Done", fontSize = 12.sp)
                        }
                    } else if (pipelineState == "Running") {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(text = "Processing Ceyvana Pipeline...", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PipelineStepIndicator(stepName: String, stepDesc: String, status: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        when (status) {
            "Success" -> {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Success",
                    tint = SuccessGreen,
                    modifier = Modifier.size(20.dp)
                )
            }
            "Running" -> {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            else -> {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                )
            }
        }
        Column {
            Text(
                text = stepName,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                color = if (status == "Idle") MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f) else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stepDesc,
                fontSize = 9.sp,
                color = if (status == "Idle") MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
        }
    }
}
