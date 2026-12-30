package com.ohansoftwares.ohanmath

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.ohansoftwares.ohanmath.ui.CalcScreen

class MainActivity : ComponentActivity() {
    private lateinit var model: Model

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(SystemBarStyle.dark(0), SystemBarStyle.dark(0))
        model = Model(applicationContext)
        val units = Converter(applicationContext)
        setContent { CalcScreen(model, units) }
    }

    override fun onPause() {
        super.onPause()
        model.save()
    }
}
