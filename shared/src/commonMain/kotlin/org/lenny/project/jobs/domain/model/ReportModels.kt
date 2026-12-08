package org.lenny.project.jobs.domain.model

enum class ReportCategory {
    HARASSMENT,
    SAFETY,
    SPAM,
    FRAUD,
    INAPPROPRIATE_CONTENT,
    NO_SHOW,
    LATE_ARRIVAL,
    OTHER
}

enum class ReportEntityType {
    USER,
    REQUEST,
    BOOKING,
    CONVERSATION,
    REVIEW
}
