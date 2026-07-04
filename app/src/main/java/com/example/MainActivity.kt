package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppDatabase
import com.example.data.B2BRepository
import com.example.ui.B2BViewModel
import com.example.ui.B2BViewModelFactory
import com.example.ui.screens.*
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // 1. Initialize Room Database & Repository
        val database = AppDatabase.getDatabase(applicationContext)
        val repository = B2BRepository(database.b2bDao())

        // 2. Initialize ViewModel
        val viewModel = ViewModelProvider(
            this,
            B2BViewModelFactory(application, repository)
        )[B2BViewModel::class.java]

        setContent {
            MyApplicationTheme {
                val activeScreen by viewModel.activeScreen.collectAsStateWithLifecycle()
                val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()

                Box(modifier = Modifier.fillMaxSize()) {
                    // Screen Router
                    Crossfade(
                        targetState = activeScreen,
                        animationSpec = tween(350),
                        label = "screen_navigation"
                    ) { screen ->
                        when (screen) {
                            "login" -> LoginScreen(viewModel)
                            "dealer_dashboard", "cart", "order_history" -> DealerDashboard(viewModel)
                            "product_detail" -> ProductDetailScreen(viewModel)
                            "barcode_scanner" -> BarcodeScannerScreen(viewModel)
                            "admin_dashboard" -> AdminDashboard(viewModel)
                            else -> LoginScreen(viewModel)
                        }
                    }

                    // Elegant Toast Notification Popup
                    AnimatedVisibility(
                        visible = toastMessage != null,
                        enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
                        exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 48.dp, start = 16.dp, end = 16.dp)
                    ) {
                        toastMessage?.let { msg ->
                            LaunchedEffect(msg) {
                                delay(3000)
                                viewModel.clearToast()
                            }

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp)),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.inverseSurface
                                ),
                                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Info,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.inverseOnSurface
                                    )
                                    Text(
                                        text = msg,
                                        color = MaterialTheme.colorScheme.inverseOnSurface,
                                        fontSize = 14.sp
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
