package org.lenny.project.auth.data.remote

object Routes {
    const val CATEGORY_SUGGESTIONS = "api/v1/customers/me/category-suggestions/local"
    const val NOTIFICATIONS = "api/v1/me/notifications"
    const val PUSH_DEVICE = "api/v1/me/push/device"
    const val LOGOUT = "api/v1/auth/logout"
    const val CONVERSATIONS = "api/v1/me/conversations"
    const val CHAT_STREAM = "api/v1/me/chat-stream"
    const val BLOCKS = "api/v1/me/blocks"
    const val PROFILE_PREFERENCES = "api/v1/me/preferences"
    const val CUSTOMER_VERIFICATION = "api/v1/customers/me/verification"
    const val PROVIDER_VERIFICATION = "api/v1/providers/me/verification"
    const val GOOGLE_AUTH = "api/v1/auth/google"
    const val PROVIDER_PROFILE = "api/v1/providers/me/profile"
    const val PROVIDER_PREVIOUS_WORK = "api/v1/providers/me/previous-work"
    const val PROVIDER_CATEGORIES = "api/v1/providers/me/categories"
    const val PROVIDER_AVAILABILITY = "api/v1/providers/me/availability"
    const val PROVIDER_VERIFICATION_SUBMISSIONS = "api/v1/providers/me/verification/submissions"
    const val PROVIDER_VERIFICATION_DOCUMENTS = "api/v1/providers/me/verification/documents"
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

    const val AUTH_PHONE_OTP = "api/v1/auth/phone/otp"
    const val AUTH_PHONE_OTP_VERIFY = "api/v1/auth/phone/otp/verify"
    const val AUTH_EMAIL_VERIFY = "api/v1/auth/email/verify"
    const val AUTH_EMAIL_RESEND = "api/v1/auth/email/verification/resend"
    const val PASSWORD_FORGOT = "api/v1/auth/password/forgot"
    const val PASSWORD_RESET = "api/v1/auth/password/reset"
    const val LOGIN_PHONE = "api/v1/auth/login/phone"
    const val REGISTER_PHONE_CUSTOMER = "api/v1/auth/register/phone/customers"
    const val REGISTER_PHONE_PROVIDER = "api/v1/auth/register/phone/service-providers"

    const val ONBOARDING =
        "api/v1/customers/me/onboarding"

    const val CUSTOMER_PROFILE =
        "api/v1/customers/me/profile"

    const val ME = "api/v1/me"
    const val ME_PROFILE_PHOTO = "api/v1/me/profile-photo"
    const val ME_MARKETPLACE_MODE = "api/v1/me/marketplace-mode"

    const val REFRESH = "api/v1/auth/refresh"
    const val PROVIDER_ONBOARDING =
        "api/v1/providers/me/onboarding"

    const val CUSTOMER_REQUESTS = "api/v1/customers/me/requests"
    const val PROVIDERS = "api/v1/providers"
    const val PROVIDER_INVITATIONS = "api/v1/providers/me/invitations"
    const val SUPPORT_CASES = "api/v1/me/support-cases"
}
