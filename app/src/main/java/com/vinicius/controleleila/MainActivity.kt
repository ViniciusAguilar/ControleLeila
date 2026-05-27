package com.vinicius.controleleila

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.vinicius.controleleila.ui.theme.ControleLeilaTheme
import com.vinicius.controleleila.ui.screens.MainScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ControleLeilaTheme {
                MainScreen()
            }
        }
    }
}
