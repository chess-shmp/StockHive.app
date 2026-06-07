package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.OnPrimaryNavy
import com.example.ui.theme.StockGreen
import kotlinx.coroutines.launch
import kotlin.random.Random

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    symbol: String,
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val analysisState by viewModel.analysisState.collectAsStateWithLifecycle()
    
    // Reset analysis when symbol changes
    LaunchedEffect(symbol) {
        viewModel.resetAnalysis()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(symbol, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            
            // Header
            Column {
                Text("Current Price", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("$${String.format("%.2f", 120.50 + Random(symbol.hashCode()).nextDouble() * 50)}", fontSize = 36.sp, fontWeight = FontWeight.ExtraBold)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("+2.45%", color = StockGreen, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 6.dp))
                }
            }

            // TradingView Chart
            TradingViewChartBox(symbol = symbol)

            // AI Features Area
            Card(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = "AI", tint = PrimaryBlue)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Gemini Analysis", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = MaterialTheme.colorScheme.onSurface)
                    }

                    when (analysisState) {
                        is AnalysisState.Idle -> {
                            Text("Get instant AI-driven fundamental and technical analysis for $symbol.", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                            Button(
                                onClick = { viewModel.analyzeStock(symbol) },
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue, contentColor = OnPrimaryNavy),
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Analyze with Gemini", fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 8.dp))
                            }
                        }
                        is AnalysisState.Loading -> {
                            CircularProgressIndicator(color = PrimaryBlue, modifier = Modifier.align(Alignment.CenterHorizontally))
                            Text("Gemini is analyzing the stock...", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f), modifier = Modifier.align(Alignment.CenterHorizontally))
                        }
                        is AnalysisState.Success -> {
                            Text((analysisState as AnalysisState.Success).analysis, color = MaterialTheme.colorScheme.onSurface, lineHeight = 24.sp)
                        }
                        is AnalysisState.Error -> {
                            Text("Error: ${(analysisState as AnalysisState.Error).message}", color = MaterialTheme.colorScheme.error)
                            Button(
                                onClick = { viewModel.analyzeStock(symbol) },
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue, contentColor = OnPrimaryNavy)
                            ) {
                                Text("Retry")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TradingViewChartBox(symbol: String) {
    val formattedSymbol = if (symbol.startsWith("IDX:")) symbol else "IDX:$symbol"
    val htmlContent = """
        <!DOCTYPE html>
        <html>
        <head>
        <meta name="viewport" content="width=device-width, initial-scale=1.0">
        <style>
            body { margin: 0; padding: 0; background-color: #121316; }
            .tradingview-widget-container { height: 100vh; width: 100vw; }
        </style>
        </head>
        <body>
        <div class="tradingview-widget-container">
            <div id="tradingview_chart" style="height: 100%; width: 100%;"></div>
            <script type="text/javascript" src="https://s3.tradingview.com/tv.js"></script>
            <script type="text/javascript">
            new TradingView.widget({
              "autosize": true,
              "symbol": "$formattedSymbol",
              "interval": "D",
              "timezone": "Asia/Jakarta",
              "theme": "dark",
              "style": "2",
              "locale": "id",
              "enable_publishing": false,
              "backgroundColor": "#1F1F23",
              "gridColor": "#44474E",
              "hide_top_toolbar": true,
              "hide_legend": false,
              "save_image": false,
              "container_id": "tradingview_chart"
            });
            </script>
        </div>
        </body>
        </html>
    """.trimIndent()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(350.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF1F1F23))
            .padding(4.dp)
    ) {
        androidx.compose.ui.viewinterop.AndroidView(
            factory = { context ->
                android.webkit.WebView(context).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    layoutParams = android.view.ViewGroup.LayoutParams(
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    loadDataWithBaseURL("https://www.tradingview.com", htmlContent, "text/html", "UTF-8", null)
                }
            },
            update = { webView ->
                webView.loadDataWithBaseURL("https://www.tradingview.com", htmlContent, "text/html", "UTF-8", null)
            },
            modifier = Modifier.fillMaxSize()
        )
    }
}
