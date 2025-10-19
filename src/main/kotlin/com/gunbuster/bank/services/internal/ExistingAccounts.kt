package com.gunbuster.bank.services.internal

import com.gunbuster.bank.model.AccountIdentifier
import java.util.*

/**
 * Identifier for internal existing accounts that represent external money transfers e.g. deposits/withdrawals
 */
class ExistingAccounts {
    companion object {
        val INTERNAL_DEPOSIT_ACCOUNT_ID = AccountIdentifier(UUID.randomUUID())
    }
}