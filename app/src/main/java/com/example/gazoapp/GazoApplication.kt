
package com.example.gazoapp

import android.app.Application
import com.example.gazoapp.data.RepositorioGazo
import com.example.gazoapp.data.RepositorioGazoRoom
import com.example.gazoapp.data.local.GazoDatabase

class GazoApplication : Application() {

    lateinit var repositorio: RepositorioGazo
        private set

    override fun onCreate() {
        super.onCreate()

        val baseDeDatos = GazoDatabase.crear(this)
        repositorio = RepositorioGazoRoom(baseDeDatos)
    }
}
