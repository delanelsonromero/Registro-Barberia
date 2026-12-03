package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.example.data.local.BarberiaDatabase
import com.example.data.repository.BarberiaRepository
import com.example.ui.BarberiaApp
import com.example.ui.theme.BarberiaTheme
import com.example.ui.viewmodel.BarberiaViewModel

class MainActivity : ComponentActivity() {

    private lateinit var viewModel: BarberiaViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        val db = BarberiaDatabase.getInstance(applicationContext)
        val repository = BarberiaRepository(db.barberiaDao(), applicationContext)
        viewModel = ViewModelProvider(
            this,
            BarberiaViewModel.Factory(repository)
        )[BarberiaViewModel::class.java]

        handleRatingIntent(intent)

        setContent {
            BarberiaTheme {
                BarberiaApp(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleRatingIntent(intent)
    }

    private fun handleRatingIntent(intent: Intent?) {
        val data = intent?.data ?: return
        if (data.scheme == "barberia" && data.host == "calificar") {
            val token = data.lastPathSegment ?: return
            viewModel.openRatingDeepLink(token)
        }
    }
}
