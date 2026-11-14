package org.lenny.project.auth.domain.model
data class User(
    val id: String,
    val email: String?,
    val status: AccountStatus,
    val roles: Set<AccountRole>,
    val phone: String? = null,
    val fullName: String? = null,
    val profilePhotoUrl: String? = null,
    val contactVerification: ContactVerification =
        ContactVerification()
)

data class ContactVerification(
    val emailVerified: Boolean = false,
    val phoneVerified: Boolean = false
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
