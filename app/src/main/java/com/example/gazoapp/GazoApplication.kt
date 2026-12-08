
package com.example.gazoapp

import android.app.Application
import com.example.gazoapp.data.RepositorioGazo
import com.example.gazoapp.data.RepositorioGazoEnMemoria

class GazoApplication : Application() {

    lateinit var repositorio: RepositorioGazo
        private set

    override fun onCreate() {
        super.onCreate()

        repositorio = RepositorioGazoEnMemoria()
    }
}
