package com.gunbuster.bank.services

import com.gunbuster.bank.model.AccountIdentifier
import com.gunbuster.bank.model.MonetaryAmount
import com.gunbuster.bank.services.internal.ExistingAccounts
import com.gunbuster.bank.services.internal.PostingService
import com.gunbuster.bank.services.internal.store.AccountRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import kotlin.jvm.optionals.getOrElse

@Service
class TransferService(
    private val accountRepository: AccountRepository,
    private val postingService: PostingService
) {

    /**
     * Transfer funds between two accounts
     */
    @Transactional
    fun transfer(
        fromAccountId: AccountIdentifier,
        toAccountId: AccountIdentifier,
        transferAmount: MonetaryAmount
    ): TransferResult {
        if (fromAccountId == toAccountId) {
            return TransferResult.Failure(
                TransferFailureReason.SELF_TRANSFER_NOT_ALLOWED,
                "fromAccount $fromAccountId & toAccount $toAccountId is the same"
            )
        }

        if (transferAmount.amount <= BigDecimal.ZERO) {
            return TransferResult.Failure(
                TransferFailureReason.NEGATIVE_OR_ZERO_AMOUNT_NOT_ALLOWED,
                "$transferAmount is below zero or zero"
            )
        }

        val fromAccount = accountRepository.findById(fromAccountId.value).getOrElse {
            return TransferResult.Failure(
                reason = TransferFailureReason.SOURCE_ACCOUNT_NOT_FOUND,
                message = "fromAccount not found with id $fromAccountId"
            )
        }

        accountRepository.findById(fromAccountId.value).getOrElse {
            return TransferResult.Failure(
                reason = TransferFailureReason.TARGET_ACCOUNT_NOT_FOUND,
                message = "toAccount not found with id $fromAccountId"
            )
        }

        // overdraft check, does the party being debited hold enough funds?
        val fromAccountBalance = fromAccount.getBalance(transferAmount.currency)
        if (fromAccountBalance.amount < transferAmount.amount) {
            return TransferResult.Failure(
                reason = TransferFailureReason.OVERDRAFT,
                message = "fromAccountBalance  $fromAccountBalance is too low for transferAmount $transferAmount"
            )
        }

        postingService.createPostingForTransfer(
            fromAccount = fromAccountId,
            toAccount = toAccountId,
            transferAmount = transferAmount
        )

        return TransferResult.Ok
    }

    @Transactional
    fun deposit(
        toAccountId: AccountIdentifier,
        depositAmount: MonetaryAmount
    ): DepositResult {
        if (depositAmount.amount <= BigDecimal.ZERO) {
            return DepositResult.Failure(
                TransferFailureReason.NEGATIVE_OR_ZERO_AMOUNT_NOT_ALLOWED,
            )
        }

        accountRepository.findById(toAccountId.value).getOrElse {
            return DepositResult.Failure(
                reason = TransferFailureReason.TARGET_ACCOUNT_NOT_FOUND,
            )
        }

        postingService.createPostingForTransfer(
            fromAccount = ExistingAccounts.INTERNAL_DEPOSIT_ACCOUNT_ID,
            toAccount = toAccountId,
            transferAmount = depositAmount
        )

        return DepositResult.Ok
    }

    @Transactional
    fun withdraw(
        fromAccountId: AccountIdentifier,
        withdrawAmount: MonetaryAmount
    ): WithdrawalResult {
        if (withdrawAmount.amount <= BigDecimal.ZERO) {
            return WithdrawalResult.Failure(
                TransferFailureReason.NEGATIVE_OR_ZERO_AMOUNT_NOT_ALLOWED,
            )
        }

        val fromAccount = accountRepository.findById(fromAccountId.value).getOrElse {
            return WithdrawalResult.Failure(
                reason = TransferFailureReason.SOURCE_ACCOUNT_NOT_FOUND,
            )
        }

        // overdraft check, does the account hold enough funds to support the withdrawal?
        val fromAccountBalance = fromAccount.getBalance(withdrawAmount.currency)
        if (fromAccountBalance.amount < withdrawAmount.amount) {
            return WithdrawalResult.Failure(
                reason = TransferFailureReason.OVERDRAFT,
            )
        }

        postingService.createPostingForTransfer(
            fromAccount = fromAccountId,
            toAccount = ExistingAccounts.INTERNAL_DEPOSIT_ACCOUNT_ID,
            transferAmount = withdrawAmount
        )

        return WithdrawalResult.Ok
    }
}


sealed class WithdrawalResult {
    data object Ok : WithdrawalResult()
    data class Failure(val reason: TransferFailureReason) : WithdrawalResult()
}

sealed class TransferResult {
    data object Ok : TransferResult()
    data class Failure(
        val reason: TransferFailureReason,
        val message: String
    ) : TransferResult()
}

enum class TransferFailureReason {
    OVERDRAFT,
    SELF_TRANSFER_NOT_ALLOWED,
    SOURCE_ACCOUNT_NOT_FOUND,
    TARGET_ACCOUNT_NOT_FOUND,
    NEGATIVE_OR_ZERO_AMOUNT_NOT_ALLOWED
}


sealed class DepositResult {
    data object Ok : DepositResult()
    data class Failure(val reason: TransferFailureReason) : DepositResult()
}
