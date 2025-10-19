package com.gunbuster.bank

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.time.Clock


@Configuration
class BankAppConfig {

    @Bean
    fun clock(): Clock {
        return Clock.systemUTC()
    }
}