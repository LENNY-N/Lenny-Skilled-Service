package org.lenny.project.profile.presentation



import org.lenny.project.setup.domain.model.ProviderProfessionalProfile

internal object ProviderProfileLogger {

    // Set to false for production builds.
    private const val ENABLED = true

    fun section(
        stage: String,
        source: String,
        destination: String,
        fields: Map<String, Any?>
    ) {
        if (!ENABLED) return

        val message = buildString {
            appendLine()
            appendLine("========== PROVIDER PROFILE ==========")
            appendLine("STAGE       : $stage")
            appendLine("SOURCE      : $source")
            appendLine("DESTINATION : $destination")
            appendLine("--------------------------------------")

            fields.forEach { (name, value) ->
                appendLine("  ${name.padEnd(22)} : ${format(value)}")
            }

            appendLine("======================================")
        }

        println(message)
    }

    fun profile(
        stage: String,
        source: String,
        destination: String,
        profile: ProviderProfessionalProfile
    ) {
        section(
            stage = stage,
            source = source,
            destination = destination,
            fields = mapOf(
                "fullName" to profile.fullName,
                "email" to "[REDACTED]",
                "phone" to "[REDACTED]",
                "serviceArea" to profile.serviceArea,
                "experienceYears" to profile.experienceYears,
                "skills" to profile.skills,
                "pricingSummary" to profile.pricingSummary,
                "descriptionLength" to profile.professionalDescription.length,
                "hasProfilePhoto" to
                        !profile.profilePhotoUrl.isNullOrBlank()
            )
        )
    }

    private fun format(value: Any?): String = when (value) {
        null -> "<null>"
        is String -> value.ifBlank { "<empty>" }
        is List<*> -> value.joinToString(
            prefix = "[", postfix = "]"
        )
        else -> value.toString()
    }
}
