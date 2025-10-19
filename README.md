# Bank

A _Spring Boot_ kotlin module that implements some features of a bank account in a simple way.

For usage & interface, see `AccountService` & `TransferService`.

## Example

### Opening a bank account

```
    @Autowired
    lateinit var accountService: AccountService
    
    ...// opening a bank account with a initial deposit of $500.00 USD
    val startingFunds = BigDecimal.valueOf(500)
    val accountIdentifier = accountService.createAccount(
        initialFunds = MonetaryAmount(
            amount = startingFunds,
            currency = Currency.USD
        )
    )
    
```

### Retrieve the balance of a  bank account

```
    @Autowired
    lateinit var accountService: AccountService
    
    val accountIdentifier = accountService.createAccount(...)
    val result = accountService.getBalance(accountIdentifier)
    
    // pattern match on the result
    when(result) {
        is GetBalanceResult.Failure -> /* ... */
        is GetBalanceResult.Ok -> result.balance.amount
    }
```

### Transfer from account A to account B  bank account

```
    @Autowired
    lateinit var accountService: AccountService
    
    val partyA = accountService.createAccount(...)
    val partyB = accountService.createAccount(...)
    
    // Transfer 1000 USD from Party A to Party B
    val result = transferService.transfer(
        fromAccountId = partyA,
        toAccountId = partyB,
        transferAmount = MonetaryAmount(amount = BigDecimal.valueOf(1000), Currency.USD)
    )
    val result = accountService.getBalance(accountIdentifier)
    
    // always check the result!
    when(result) {
      is TransferResult.Ok -> ...// success!
      is TransferResult.Failure -> ...// 
    }
```
