
package com.example.gazoapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.gazoapp.data.location.ProveedorUbicacion
import com.example.gazoapp.ui.GazoSmartApp
import com.example.gazoapp.ui.GazoViewModel
import com.example.gazoapp.ui.theme.GazoappTheme

class MainActivity : ComponentActivity() {

    private lateinit var viewModel: GazoViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        val aplicacion = application as GazoApplication

        val factory = object : ViewModelProvider.Factory {

            override fun <T : ViewModel> create(
                modelClass: Class<T>
            ): T {

                if (modelClass.isAssignableFrom(GazoViewModel::class.java)) {
                    @Suppress("UNCHECKED_CAST")
                    return GazoViewModel(aplicacion.repositorio, ProveedorUbicacion(aplicacion)) as T
                }

                throw IllegalArgumentException(
                    "ViewModel desconocido"
                )
            }
        }

        viewModel = ViewModelProvider(
            this,
            factory
        )[GazoViewModel::class.java]

        setContent {
            GazoappTheme {
                GazoSmartApp(viewModel)
            }
        }
    }
}
