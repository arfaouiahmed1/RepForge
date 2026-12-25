package com.repforge.feature.food

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.repforge.core.data.FoodDiaryRepository
import com.repforge.core.data.Repositories
import com.repforge.core.food.BarcodeResult
import com.repforge.core.food.ProductLookup
import com.repforge.core.model.Food
import com.repforge.core.model.Meal
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface ScanUiState {
    data object Looking : ScanUiState

    data class Checking(val barcode: String) : ScanUiState

    data class Found(val barcode: String, val food: Food) : ScanUiState

    data class NotFound(val barcode: String) : ScanUiState

    /** No connection, or asked too often. */
    data class Unavailable(val barcode: String) : ScanUiState
}

class ScanViewModel(
    private val diary: FoodDiaryRepository,
    private val products: ProductLookup,
    private val date: LocalDate,
    val meal: Meal,
) : ViewModel() {
    private val mutableState = MutableStateFlow<ScanUiState>(ScanUiState.Looking)
    val state: StateFlow<ScanUiState> = mutableState.asStateFlow()

    /** Ignored unless looking, because the camera keeps reading the same code. Safe from any thread. */
    fun onBarcode(barcode: String) {
        if (mutableState.compareAndSet(ScanUiState.Looking, ScanUiState.Checking(barcode))) check(barcode)
    }

    fun tryAgain(barcode: String) {
        mutableState.value = ScanUiState.Checking(barcode)
        check(barcode)
    }

    fun lookAgain() {
        mutableState.value = ScanUiState.Looking
    }

    /** Own foods keep the barcode as their id, so a corrected product wins from the next scan on. */
    fun saveOwnFood(food: Food) {
        viewModelScope.launch {
            diary.saveOwnFood(food)
            mutableState.value = ScanUiState.Found(food.id, food)
        }
    }

    fun log(food: Food, grams: Int, onLogged: () -> Unit) {
        viewModelScope.launch {
            diary.log(date, meal, food, grams)
            onLogged()
        }
    }

    private fun check(barcode: String) {
        viewModelScope.launch {
            val own = diary.ownFoods.first().find { it.id == barcode }
            val result = if (own != null) {
                ScanUiState.Found(barcode, own)
            } else {
                when (val answer = products.byBarcode(barcode)) {
                    is BarcodeResult.Found -> ScanUiState.Found(barcode, answer.food)
                    BarcodeResult.NotFound -> ScanUiState.NotFound(barcode)
                    BarcodeResult.Unavailable -> ScanUiState.Unavailable(barcode)
                }
            }
            // A new look may have started while this answer was on its way.
            mutableState.update { if (it == ScanUiState.Checking(barcode)) result else it }
        }
    }

    companion object {
        fun factory(repositories: Repositories, products: ProductLookup, date: LocalDate, meal: Meal) =
            viewModelFactory { initializer { ScanViewModel(repositories.foodDiary, products, date, meal) } }
    }
}
