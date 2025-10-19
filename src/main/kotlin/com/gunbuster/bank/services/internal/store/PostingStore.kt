package com.gunbuster.bank.services.internal.store

import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository
import java.math.BigDecimal
import java.time.Instant
import java.util.*

@Repository
interface PostingRepository : JpaRepository<PostingEntity, UUID>


/**
 * Represents a transaction, performed in a double-entry fashion
 * where a transfer of funds from Party A -> Party B
 * would be two entries, one with type = CREDIT to Party B
 * and one with type = DEBIT to Party A
 */
@Entity
data class PostingEntity(

    @Id
    val postingId: UUID,

    val accountId: UUID,

    @Enumerated(value = EnumType.STRING)
    val type: PostingType,

    val amount: BigDecimal,

    val currency: String,

    val createdAt: Instant
)


enum class PostingType {
    CREDIT,
    DEBIT
}