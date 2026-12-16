
package com.example.gazoapp

import android.app.Application
import com.example.gazoapp.data.RepositorioGazo
import com.example.gazoapp.data.RepositorioGazoRoom
import com.example.gazoapp.data.local.GazoDatabase
import org.osmdroid.config.Configuration

class GazoApplication : Application() {

    lateinit var repositorio: RepositorioGazo
        private set

    override fun onCreate() {
        super.onCreate()

        Configuration.getInstance().userAgentValue =
            "GazoappBD/1.0 (Android; ${packageName})"

        val baseDeDatos = GazoDatabase.crear(this)
        repositorio = RepositorioGazoRoom(baseDeDatos)
    }
}
