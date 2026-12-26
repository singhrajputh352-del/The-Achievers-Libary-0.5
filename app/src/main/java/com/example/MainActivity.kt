package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.ArchiversDatabase
import com.example.data.repository.LibraryRepository
import com.example.ui.navigation.ArchiversAppRoot
import com.example.ui.theme.ArchiversLibraryTheme
import com.example.ui.viewmodel.LibraryViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )

        val database = ArchiversDatabase.getInstance(applicationContext)
        val repository = LibraryRepository(database.libraryDao())

        setContent {
            ArchiversLibraryTheme {
                val vm: LibraryViewModel = viewModel(
                    factory = LibraryViewModel.Factory(repository)
                )
                ArchiversAppRoot(
                    viewModel = vm,
                    modifier = Modifier.statusBarsPadding()
                )
            }
        }
    }
}
