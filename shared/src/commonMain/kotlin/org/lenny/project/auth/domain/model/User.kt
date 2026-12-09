package org.lenny.project.auth.domain.model

data class User(
    val id: String,
    val email: String?,
    val status: AccountStatus,
    val roles: Set<AccountRole>,
    val phone: String? = null,
    val fullName: String? = null,
    val profilePhotoUrl: String? = null,
    val profilePhotoBytes: ByteArray? = null,
    val contactVerification: ContactVerification =
        ContactVerification(),
    val marketplaceMode: AccountRole? = null,
    val canSwitchMarketplaceMode: Boolean? = null
) {
    val canSwitchModes: Boolean
        get() = canSwitchMarketplaceMode ?: (AccountRole.SERVICE_PROVIDER in roles)

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || this::class != other::class) return false
        other as User
        if (id != other.id) return false
        if (email != other.email) return false
        if (status != other.status) return false
        if (roles != other.roles) return false
        if (phone != other.phone) return false
        if (fullName != other.fullName) return false
        if (profilePhotoUrl != other.profilePhotoUrl) return false
        if (profilePhotoBytes != null) {
            if (other.profilePhotoBytes == null) return false
            if (!profilePhotoBytes.contentEquals(other.profilePhotoBytes)) return false
        } else if (other.profilePhotoBytes != null) return false
        if (contactVerification != other.contactVerification) return false
        if (marketplaceMode != other.marketplaceMode) return false
        if (canSwitchMarketplaceMode != other.canSwitchMarketplaceMode) return false
        return true
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + (email?.hashCode() ?: 0)
        result = 31 * result + status.hashCode()
        result = 31 * result + roles.hashCode()
        result = 31 * result + (phone?.hashCode() ?: 0)
        result = 31 * result + (fullName?.hashCode() ?: 0)
        result = 31 * result + (profilePhotoUrl?.hashCode() ?: 0)
        result = 31 * result + (profilePhotoBytes?.contentHashCode() ?: 0)
        result = 31 * result + contactVerification.hashCode()
        result = 31 * result + (marketplaceMode?.hashCode() ?: 0)
        result = 31 * result + (canSwitchMarketplaceMode?.hashCode() ?: 0)
        return result
    }
}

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
