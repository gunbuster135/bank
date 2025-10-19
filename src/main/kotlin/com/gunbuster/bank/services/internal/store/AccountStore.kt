package com.gunbuster.bank.services.internal.store

import com.gunbuster.bank.model.*
import com.gunbuster.bank.model.Currency
import jakarta.persistence.*
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository
import java.math.BigDecimal
import java.time.Instant
import java.util.*

@Entity
data class AccountEntity(
    @Id
    val accountId: UUID,

    @Enumerated(value = EnumType.STRING)
    val type: AccountType,

    @OneToMany(fetch = FetchType.EAGER)
    @JoinColumn(name = "accountId")
    val postings: List<PostingEntity> = emptyList(),

    val createdAt: Instant
) {

    // calculate balance from applying joined postings
    fun getBalances(): Map<Currency, MonetaryAmount> {
        return postings
            .groupBy { posting ->
                Currency.valueOf(posting.currency)
            }
            .mapValues { postingsByCurrency ->
                val balance = postingsByCurrency.value
                    .fold(BigDecimal.ZERO) { balance, posting ->
                        when (posting.type) {
                            PostingType.CREDIT -> balance.plus(posting.amount)
                            PostingType.DEBIT -> balance.plus(posting.amount.negate())
                        }
                    }
                MonetaryAmount(
                    amount = balance,
                    currency = postingsByCurrency.key
                )
            }
    }

    fun getBalance(currency: Currency): MonetaryAmount {
        return getBalances()[currency] ?: MonetaryAmount(
            amount = BigDecimal.ZERO,
            currency = currency
        )
    }

    fun toModel(): Account {
        return Account(
            accountId = AccountIdentifier(this.accountId),
            balances = getBalances(),
            type = type
        )

    }
}

@Repository
interface AccountRepository : JpaRepository<AccountEntity, UUID>
