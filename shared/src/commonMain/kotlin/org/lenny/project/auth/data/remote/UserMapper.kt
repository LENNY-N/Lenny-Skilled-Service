package org.lenny.project.auth.data.remote

import org.lenny.project.auth.data.dto.UserDto
import org.lenny.project.auth.domain.model.AccountRole
import org.lenny.project.auth.domain.model.AccountStatus
import org.lenny.project.auth.domain.model.ContactVerification
import org.lenny.project.auth.domain.model.User

internal fun UserDto.toDomain(): User =
    User(
        id = id,
        email = email,
        status = AccountStatus.valueOf(status),
        roles = roles.map(AccountRole::valueOf).toSet(),
        marketplaceMode = marketplaceMode?.let { mode -> AccountRole.entries.firstOrNull { it.name == mode } },
        canSwitchMarketplaceMode = canSwitchMarketplaceMode,
        phone = phone,
        fullName = fullName,
        profilePhotoUrl = resolvePhotoUrl(),
        profilePhotoBytes = resolvePhotoBytes(),
        contactVerification = ContactVerification(
            emailVerified =
                contactVerification?.emailVerified ?: false,
            phoneVerified =
                contactVerification?.phoneVerified ?: false
        )
    )
