package com.tallypot.app.ui.ingredients

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tallypot.app.data.local.entity.IngredientEntity
import com.tallypot.app.data.repository.DeleteResult
import com.tallypot.app.data.repository.IngredientRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class IngredientsViewModel @Inject constructor(
    private val repository: IngredientRepository,
) : ViewModel() {

    val ingredients: StateFlow<List<IngredientEntity>?> = repository.ingredients
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    fun save(ingredient: IngredientEntity) {
        viewModelScope.launch { repository.save(ingredient) }
    }

    fun delete(ingredient: IngredientEntity) {
        viewModelScope.launch {
            when (val result = repository.delete(ingredient)) {
                DeleteResult.Deleted -> _messages.send("Se eliminó ${ingredient.name}")
                is DeleteResult.InUse -> _messages.send(
                    "No se puede eliminar: ${ingredient.name} se usa en ${result.productCount} producto(s)",
                )
            }
        }
    }
}
