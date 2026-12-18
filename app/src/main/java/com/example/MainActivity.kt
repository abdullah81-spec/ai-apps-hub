package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cad.data.CadDatabase
import com.example.cad.data.CadRepository
import com.example.cad.ui.CadViewModel
import com.example.cad.ui.CadViewModelFactory
import com.example.cad.ui.SolidCadApp
import com.example.ui.theme.SolidCadTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        val database = CadDatabase.getInstance(applicationContext)
        val repository = CadRepository(database.cadPartDao())
        val factory = CadViewModelFactory(repository)

        setContent {
            SolidCadTheme {
                val cadViewModel: CadViewModel = viewModel(factory = factory)
                SolidCadApp(viewModel = cadViewModel)
            }
        }
    }
}
