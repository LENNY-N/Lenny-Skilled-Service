package org.lenny.project.auth.domain.model

data class User(
    val id: String,
    val email: String,
    val status: AccountStatus,
    val roles: Set<AccountRole>
)

enum class AccountStatus {
    ACTIVE,
    SUSPENDED,
    DEACTIVATED
}

enum class AccountRole {
    CUSTOMER,
    SERVICE_PROVIDER,
    ADMIN
}
