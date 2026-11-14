package org.lenny.project.auth.data.remote

object Routes {

    const val REGISTER_CUSTOMER =
        "api/v1/auth/register/customers"

    const val REGISTER_SERVICE_PROVIDER =
        "api/v1/auth/register/service-providers"

    const val LOGIN =
        "api/v1/auth/login"

    const val ONBOARDING =
        "api/v1/customers/me/onboarding"

    const val CUSTOMER_PROFILE =
        "api/v1/customers/me/profile"

    const val ME = "api/v1/me"

    const val REFRESH = "api/v1/auth/refresh"
    const val PROVIDER_ONBOARDING =
        "api/v1/providers/me/onboarding"
}
