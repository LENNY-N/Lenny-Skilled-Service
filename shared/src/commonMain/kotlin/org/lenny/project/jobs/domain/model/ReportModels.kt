package org.lenny.project.jobs.domain.model

enum class ReportCategory {
    HARASSMENT,
    SAFETY,
    SPAM,
    FRAUD,
    INAPPROPRIATE_CONTENT,
    OTHER
}

enum class ReportEntityType {
    USER,
    REQUEST,
    BOOKING,
    CONVERSATION
}
