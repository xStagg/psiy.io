package com.thomas.cuisine

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.thomas.cuisine.ui.AppRoot
import com.thomas.cuisine.ui.CuisineTheme
import com.thomas.cuisine.work.Reminders

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Reminders.schedule(this)
        setContent { CuisineTheme { AppRoot() } }
    }
}
