package com.gunbuster.bank.services.internal

import com.gunbuster.bank.model.AccountIdentifier
import com.gunbuster.bank.model.MonetaryAmount
import com.gunbuster.bank.services.internal.store.PostingEntity
import com.gunbuster.bank.services.internal.store.PostingRepository
import com.gunbuster.bank.services.internal.store.PostingType
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.util.*


@Service
class PostingService(
    private val repository: PostingRepository,
    private val clock: Clock = Clock.systemUTC()
) {

    @Transactional(propagation = Propagation.MANDATORY)
    fun createPostingForTransfer(
        fromAccount: AccountIdentifier,
        toAccount: AccountIdentifier,
        transferAmount: MonetaryAmount
    ) {
        val createdAt = clock.instant()

        val debitPosting = PostingEntity(
            postingId = UUID.randomUUID(),
            accountId = fromAccount.value,
            type = PostingType.DEBIT,
            amount = transferAmount.amount,
            currency = transferAmount.currency.name,
            createdAt = createdAt
        )

        val creditPosting = PostingEntity(
            postingId = UUID.randomUUID(),
            accountId = toAccount.value,
            type = PostingType.CREDIT,
            amount = transferAmount.amount,
            currency = transferAmount.currency.name,
            createdAt = createdAt
        )

        repository.saveAll(
            listOf(creditPosting, debitPosting)
        )
    }
}