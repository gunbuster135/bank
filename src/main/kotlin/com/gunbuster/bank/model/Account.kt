package com.gunbuster.bank.model

import java.math.BigDecimal
import java.util.*

data class Account(
    val accountId: AccountIdentifier,
    val type: AccountType,
    private val balances: Map<Currency, MonetaryAmount>,
) {
    fun getBalance(currency: Currency): MonetaryAmount {
        return balances[currency] ?: MonetaryAmount(
            amount = BigDecimal.ZERO,
            currency = currency
        )
    }
}

@JvmInline
value class AccountIdentifier(val value: UUID)


enum class AccountType {
    CUSTOMER, // Regular customer account
    INTERNAL  // Ledger-type for internal usage such as withdraw/deposit
}