package com.gunbuster.bank.services

import com.gunbuster.bank.model.AccountIdentifier
import com.gunbuster.bank.model.AccountType
import com.gunbuster.bank.model.Currency
import com.gunbuster.bank.model.MonetaryAmount
import com.gunbuster.bank.services.internal.ExistingAccounts
import com.gunbuster.bank.services.internal.PostingService
import com.gunbuster.bank.services.internal.store.AccountEntity
import com.gunbuster.bank.services.internal.store.AccountRepository
import jakarta.annotation.PostConstruct
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Clock
import java.util.*
import kotlin.jvm.optionals.getOrNull

@Service
class AccountService(
    private val accountRepository: AccountRepository,
    private val postingService: PostingService,
    private val clock: Clock
) {

    @PostConstruct
    fun seedExternalAccounts() {
        // existing account for storing book-entry when funds are withdrawn/deposited externally
        accountRepository.save(
            AccountEntity(
                accountId = ExistingAccounts.INTERNAL_DEPOSIT_ACCOUNT_ID.value,
                type = AccountType.INTERNAL,
                createdAt = clock.instant()
            )
        )
    }

    /**
     * Create a new account, with a provided amount of initial funds (defaults to zero)
     */
    @Transactional
    fun createAccount(
        initialFunds: MonetaryAmount = MonetaryAmount(amount = BigDecimal.ZERO, Currency.USD)
    ): AccountIdentifier {
        val account = accountRepository.save(
            AccountEntity(
                accountId = UUID.randomUUID(),
                type = AccountType.CUSTOMER,
                createdAt = clock.instant()
            )
        )

        if (initialFunds.amount > BigDecimal.ZERO) {
            postingService.createPostingForTransfer(
                fromAccount = ExistingAccounts.INTERNAL_DEPOSIT_ACCOUNT_ID,
                toAccount = AccountIdentifier(account.accountId),
                transferAmount = initialFunds
            )
        }

        return AccountIdentifier(account.accountId)
    }

    /**
     * Retrieves the balance of a existing account for a specific currency
     */
    @Transactional
    fun getBalance(
        accountIdentifier: AccountIdentifier,
        currency: Currency = Currency.USD
    ): GetBalanceResult {
        val account = accountRepository.findById(accountIdentifier.value).getOrNull()
            ?: return GetBalanceResult.Failure(
                GetBalanceFailureReason.NO_ACCOUNT_FOUND
            )

        return GetBalanceResult.Ok(
            account.getBalance(currency)
        )
    }
}

sealed class GetBalanceResult {
    data class Ok(val balance: MonetaryAmount) : GetBalanceResult()
    data class Failure(val reason: GetBalanceFailureReason) : GetBalanceResult()
}

enum class GetBalanceFailureReason {
    NO_ACCOUNT_FOUND
}