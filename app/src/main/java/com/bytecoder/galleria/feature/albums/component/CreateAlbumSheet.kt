package com.bytecoder.galleria.feature.albums.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.bytecoder.galleria.core.di.AppContainer
import com.bytecoder.galleria.feature.albums.CreateAlbumViewModel
import com.bytecoder.galleria.feature.albums.CreateAlbumViewModelFactory

@Composable
fun CreateAlbumSheetContent(appContainer: AppContainer, onCreated: (String) -> Unit) {
    val viewModel: CreateAlbumViewModel = viewModel(factory = CreateAlbumViewModelFactory(appContainer.createAlbumUseCase))
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var name by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(state.createdName) {
        state.createdName?.let(onCreated)
    }
    Column(Modifier.padding(bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Give your collection a name")
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Album name") }, singleLine = true)
        state.errorMessage?.let { Text(it, color = androidx.compose.material3.MaterialTheme.colorScheme.error) }
        Button(onClick = { viewModel.create(name) }, enabled = name.isNotBlank() && !state.isSaving) {
            Text(if (state.isSaving) "Creating…" else "Create album")
        }
    }
}
