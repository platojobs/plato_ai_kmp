package com.platojobs.life.feature.address

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.platojobs.life.core.data.AddressRepository
import com.platojobs.life.core.model.Address
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AddressViewModel(
    private val addressRepository: AddressRepository
) : ViewModel() {

    val addresses: StateFlow<List<Address>> = addressRepository.observeAddresses()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun save(address: Address) {
        viewModelScope.launch { addressRepository.save(address) }
    }

    fun delete(id: Long) {
        viewModelScope.launch { addressRepository.delete(id) }
    }
}
