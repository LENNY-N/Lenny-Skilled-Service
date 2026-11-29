package org.lenny.project.setup.domain.model

/** Structured backend errors, without transport or UI dependencies. */
class SetupRequestException(
    val statusCode: Int,
    val code: String? = null,
    val detail: String? = null,
    val title: String? = null,
    val fieldErrors: Map<String, List<String>> = emptyMap()
) : Exception(detail ?: title ?: "Setup request failed")
