package com.gunbuster.bank

import com.gunbuster.bank.model.Currency
import com.gunbuster.bank.model.MonetaryAmount
import com.gunbuster.bank.services.*
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal

@SpringBootTest
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class BankFeatureTests {

    @Autowired
    lateinit var accountService: AccountService

    @Autowired
    lateinit var transferService: TransferService

    @Test
    fun `test that opening a new account succeeds`() {
        val startingFunds = BigDecimal.valueOf(500)
        val accountIdentifier = accountService.createAccount(
            initialFunds = MonetaryAmount(
                amount = startingFunds,
                currency = Currency.USD
            )
        )
        val result = accountService.getBalance(accountIdentifier)

        assertThat(result)
            .isInstanceOfSatisfying(GetBalanceResult.Ok::class.java) { okResult ->
                assertThat(okResult.balance.amount).isEqualByComparingTo(startingFunds)
            }
    }

    @Test
    fun `test that transferring from one account to another succeeds`() {
        val startingFunds = BigDecimal.valueOf(500)
        val accountIdentifierForPayer = accountService.createAccount(
            initialFunds = MonetaryAmount(
                amount = startingFunds,
                currency = Currency.USD
            )
        )

        val accountIdentifierForPayee = accountService.createAccount(
            initialFunds = MonetaryAmount(
                amount = startingFunds,
                currency = Currency.USD
            )
        )

        val result = transferService.transfer(
            fromAccountId = accountIdentifierForPayer,
            toAccountId = accountIdentifierForPayee,
            transferAmount = MonetaryAmount(amount = startingFunds, Currency.USD)
        )

        val balanceForPayerResult = accountService.getBalance(accountIdentifierForPayer)
        val balanceForPayeeResult = accountService.getBalance(accountIdentifierForPayee)

        assertThat(result).isInstanceOf(TransferResult.Ok::class.java)
        assertThat(balanceForPayerResult.getBalanceAmount().amount).isEqualByComparingTo(BigDecimal.ZERO)
        assertThat(balanceForPayeeResult.getBalanceAmount().amount).isEqualByComparingTo(BigDecimal.valueOf(1000))
    }

    @Test
    fun `test that overdraft is not allowed when transferring funds`() {
        val startingFunds = BigDecimal.valueOf(500)
        val accountIdentifierForPayer = accountService.createAccount(
            initialFunds = MonetaryAmount(
                amount = startingFunds,
                currency = Currency.USD
            )
        )

        val accountIdentifierForPayee = accountService.createAccount(
            initialFunds = MonetaryAmount(
                amount = startingFunds,
                currency = Currency.USD
            )
        )

        val result = transferService.transfer(
            fromAccountId = accountIdentifierForPayer,
            toAccountId = accountIdentifierForPayee,
            transferAmount = MonetaryAmount(amount = BigDecimal.valueOf(1000), Currency.USD)
        )

        assertThat(result).isInstanceOfSatisfying(TransferResult.Failure::class.java) { failedResult ->
            assertThat(failedResult.reason).isEqualTo(TransferFailureReason.OVERDRAFT)
        }
    }

    @Test
    fun `test that withdraw works correctly`() {
        val startingFunds = BigDecimal.valueOf(500)
        val accountIdentifier = accountService.createAccount(
            initialFunds = MonetaryAmount(
                amount = startingFunds,
                currency = Currency.USD
            )
        )

        val withdrawResult = transferService.withdraw(
            fromAccountId = accountIdentifier,
            withdrawAmount = MonetaryAmount(amount = BigDecimal.valueOf(250), currency = Currency.USD)
        )
        val updatedBalance = accountService.getBalance(accountIdentifier)

        assertThat(withdrawResult).isInstanceOf(WithdrawalResult.Ok::class.java)
        assertThat(updatedBalance.getBalanceAmount().amount).isEqualByComparingTo(BigDecimal.valueOf(250))
    }

    @Test
    fun `test that deposit works correctly`() {
        val startingFunds = BigDecimal.valueOf(500)
        val accountIdentifier = accountService.createAccount(
            initialFunds = MonetaryAmount(
                amount = startingFunds,
                currency = Currency.USD
            )
        )

        val withdrawResult = transferService.deposit(
            toAccountId = accountIdentifier,
            depositAmount = MonetaryAmount(amount = BigDecimal.valueOf(250), currency = Currency.USD)
        )
        val updatedBalance = accountService.getBalance(accountIdentifier)

        assertThat(withdrawResult).isInstanceOf(DepositResult.Ok::class.java)
        assertThat(updatedBalance.getBalanceAmount().amount).isEqualByComparingTo(BigDecimal.valueOf(750))
    }

    private fun GetBalanceResult.getBalanceAmount(): MonetaryAmount {
        return (this as GetBalanceResult.Ok).balance
    }

}
