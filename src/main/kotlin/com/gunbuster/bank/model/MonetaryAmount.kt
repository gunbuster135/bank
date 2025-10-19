package com.gunbuster.bank.model

import java.math.BigDecimal

data class MonetaryAmount(
    val amount: BigDecimal,
    val currency: Currency
)

enum class Currency {
    USD,
    HKD
}