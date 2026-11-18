package org.lenny.project.auth.data.remote

object Routes {
    const val PROFILE_PREFERENCES = "api/v1/me/preferences"
    const val CUSTOMER_VERIFICATION = "api/v1/customers/me/verification"
    const val PROVIDER_VERIFICATION = "api/v1/providers/me/verification"
    const val GOOGLE_AUTH = "api/v1/auth/google"
    const val PROVIDER_PROFILE = "api/v1/providers/me/profile"
    const val PROVIDER_CATEGORIES = "api/v1/providers/me/categories"
    const val PROVIDER_AVAILABILITY = "api/v1/providers/me/availability"
    const val PROVIDER_VERIFICATION_SUBMISSIONS = "api/v1/providers/me/verification/submissions"
    const val CATEGORIES = "api/v1/categories"
    const val DISTRICTS = "api/v1/districts"
    const val CUSTOMER_VERIFICATION_SUBMISSIONS =
        "api/v1/customers/me/verification/submissions"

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
