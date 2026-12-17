package com.repforge.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import com.repforge.core.designsystem.catalog.DesignSystemCatalog
import com.repforge.core.designsystem.theme.RepForgeTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            RepForgeTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { padding ->
                    DesignSystemCatalog(contentPadding = padding)
                }
            }
        }
    }
}
