package com.ohansoftwares.ohanmath

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.ohansoftwares.ohanmath.ui.CalcScreen
import com.ohansoftwares.ohanmath.ui.ToolState

class HomeActivity : ComponentActivity() {
    private lateinit var model: Model

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(SystemBarStyle.dark(0), SystemBarStyle.dark(0))
        model = Model(applicationContext)
        val units = Converter(applicationContext)
        val tools = ToolState(getSharedPreferences("tools", MODE_PRIVATE))
        setContent { CalcScreen(model, units, tools) }
    }

    override fun onPause() {
        super.onPause()
        model.save()
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) AppName.apply(this)
    }
}
