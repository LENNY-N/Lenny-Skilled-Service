package org.lenny.project.utils

import lenny.shared.generated.resources.options_yeka
import lenny.shared.generated.resources.options_tutor
import lenny.shared.generated.resources.options_plumbing
import lenny.shared.generated.resources.options_painting
import lenny.shared.generated.resources.options_nifas_silk
import lenny.shared.generated.resources.options_lideta
import lenny.shared.generated.resources.options_kolfe_keranio
import lenny.shared.generated.resources.options_kirkos
import lenny.shared.generated.resources.options_electrical
import lenny.shared.generated.resources.options_cleaning
import lenny.shared.generated.resources.options_carpentry
import lenny.shared.generated.resources.options_bole_megenagna
import lenny.shared.generated.resources.options_bole
import lenny.shared.generated.resources.options_arada
import lenny.shared.generated.resources.options_akaki_kality
import lenny.shared.generated.resources.options_addis_ababa
import lenny.shared.generated.resources.options_addis_ketema
import lenny.shared.generated.resources.options_gullele
import lenny.shared.generated.resources.options_lemi_kura
import androidx.compose.runtime.Composable
import lenny.shared.generated.resources.Res
import org.jetbrains.compose.resources.stringResource
import lenny.shared.generated.resources.customer_home_current_jobs
import lenny.shared.generated.resources.customer_home_title
import lenny.shared.generated.resources.edit_profile_profile
import lenny.shared.generated.resources.home_completed
import lenny.shared.generated.resources.home_confirmed
import lenny.shared.generated.resources.home_in_progress
import lenny.shared.generated.resources.home_scheduled
import lenny.shared.generated.resources.home_tab_jobs
import lenny.shared.generated.resources.jobs_under_review
import lenny.shared.generated.resources.jobs_waiting_for_confirmation
import lenny.shared.generated.resources.marketplace_status_cancelled
import lenny.shared.generated.resources.options_10_years
import lenny.shared.generated.resources.options_11_00_am_2_00_pm
import lenny.shared.generated.resources.options_2_00_pm_5_00_pm
import lenny.shared.generated.resources.options_2_years
import lenny.shared.generated.resources.options_5_00_pm_8_00_pm
import lenny.shared.generated.resources.options_5_years
import lenny.shared.generated.resources.options_8_00_am_11_00_am
import lenny.shared.generated.resources.options_any_experience
import lenny.shared.generated.resources.options_any_rate
import lenny.shared.generated.resources.options_etb_400_600
import lenny.shared.generated.resources.options_etb_600
import lenny.shared.generated.resources.options_flexible
import lenny.shared.generated.resources.options_highest_rated
import lenny.shared.generated.resources.options_invites
import lenny.shared.generated.resources.options_job_posts
import lenny.shared.generated.resources.options_lowest_price
import lenny.shared.generated.resources.options_most_recent
import lenny.shared.generated.resources.options_nearest_first
import lenny.shared.generated.resources.options_next_week
import lenny.shared.generated.resources.options_normal
import lenny.shared.generated.resources.options_price_low_to_high
import lenny.shared.generated.resources.options_rating_high_to_low
import lenny.shared.generated.resources.options_rating_low_to_high
import lenny.shared.generated.resources.options_recommended
import lenny.shared.generated.resources.options_renewed_driver_s_license
import lenny.shared.generated.resources.options_this_weekend
import lenny.shared.generated.resources.options_today
import lenny.shared.generated.resources.options_today_24h
import lenny.shared.generated.resources.options_tomorrow
import lenny.shared.generated.resources.options_under_etb_400
import lenny.shared.generated.resources.options_urgent
import lenny.shared.generated.resources.provider_setup_friday
import lenny.shared.generated.resources.provider_setup_government_id
import lenny.shared.generated.resources.provider_setup_kebele_id
import lenny.shared.generated.resources.provider_setup_monday
import lenny.shared.generated.resources.provider_setup_passport
import lenny.shared.generated.resources.provider_setup_saturday
import lenny.shared.generated.resources.provider_setup_sunday
import lenny.shared.generated.resources.provider_setup_thursday
import lenny.shared.generated.resources.provider_setup_tuesday
import lenny.shared.generated.resources.provider_setup_wednesday

/**
 * Display labels for the existing local UI option values. Keep the values passed to
 * callbacks and stored in drafts unchanged. Backend text must be displayed directly.
 */
@Composable
fun localizedOptionLabel(value: String): String {
    val label = when (value.trim().lowercase()) {
        "today" -> Res.string.options_today
        "tomorrow" -> Res.string.options_tomorrow
        "this weekend" -> Res.string.options_this_weekend
        "next week" -> Res.string.options_next_week
        "flexible" -> Res.string.options_flexible
        "8:00 am – 11:00 am" -> Res.string.options_8_00_am_11_00_am
        "11:00 am – 2:00 pm" -> Res.string.options_11_00_am_2_00_pm
        "2:00 pm – 5:00 pm" -> Res.string.options_2_00_pm_5_00_pm
        "5:00 pm – 8:00 pm" -> Res.string.options_5_00_pm_8_00_pm
        "today (< 24h)" -> Res.string.options_today_24h
        "2+ years" -> Res.string.options_2_years
        "5+ years" -> Res.string.options_5_years
        "10+ years" -> Res.string.options_10_years
        "any experience" -> Res.string.options_any_experience
        "under etb 400" -> Res.string.options_under_etb_400
        "etb 400 - 600" -> Res.string.options_etb_400_600
        "etb 600+" -> Res.string.options_etb_600
        "any rate" -> Res.string.options_any_rate
        "government id" -> Res.string.provider_setup_government_id
        "kebele id card" -> Res.string.provider_setup_kebele_id
        "valid passport" -> Res.string.provider_setup_passport
        "renewed driver's license" -> Res.string.options_renewed_driver_s_license
        "rating: high to low" -> Res.string.options_rating_high_to_low
        "rating: low to high" -> Res.string.options_rating_low_to_high
        "nearest first" -> Res.string.options_nearest_first
        "price: low to high" -> Res.string.options_price_low_to_high
        "most recent" -> Res.string.options_most_recent
        "lowest price" -> Res.string.options_lowest_price
        "highest rated" -> Res.string.options_highest_rated
        "current jobs" -> Res.string.customer_home_current_jobs
        "recommended" -> Res.string.options_recommended
        "invites" -> Res.string.options_invites
        "job posts" -> Res.string.options_job_posts
        "home" -> Res.string.customer_home_title
        "jobs" -> Res.string.home_tab_jobs
        "profile" -> Res.string.edit_profile_profile
        "normal" -> Res.string.options_normal
        "urgent" -> Res.string.options_urgent
        "confirmed" -> Res.string.home_confirmed
        "scheduled" -> Res.string.home_scheduled
        "in progress" -> Res.string.home_in_progress
        "completed" -> Res.string.home_completed
        "waiting for confirmation" -> Res.string.jobs_waiting_for_confirmation
        "under review" -> Res.string.jobs_under_review
        "cancelled", "canceled" -> Res.string.marketplace_status_cancelled
        "monday" -> Res.string.provider_setup_monday
        "tuesday" -> Res.string.provider_setup_tuesday
        "wednesday" -> Res.string.provider_setup_wednesday
        "thursday" -> Res.string.provider_setup_thursday
        "friday" -> Res.string.provider_setup_friday
        "saturday" -> Res.string.provider_setup_saturday
        "sunday" -> Res.string.provider_setup_sunday
        "plumbing" -> Res.string.options_plumbing
        "electrical" -> Res.string.options_electrical
        "tutor" -> Res.string.options_tutor
        "carpentry" -> Res.string.options_carpentry
        "cleaning" -> Res.string.options_cleaning
        "painting" -> Res.string.options_painting
        "bole / megenagna" -> Res.string.options_bole_megenagna
        "bole" -> Res.string.options_bole
        "kirkos", "chirkos" -> Res.string.options_kirkos
        "yeka" -> Res.string.options_yeka
        "nifas silk", "nifas silk-lafto", "nifas silk lafto" -> Res.string.options_nifas_silk
        "arada" -> Res.string.options_arada
        "lideta" -> Res.string.options_lideta
        "kolfe keranio", "kolfe-keranio", "kolfe keranyo", "kolfe-keranyo" -> Res.string.options_kolfe_keranio
        "akaki kality", "akaki kaliti", "akaki-kality", "akaki-kaliti" -> Res.string.options_akaki_kality
        "gullele", "gulele" -> Res.string.options_gullele
        "addis ketema", "addis-ketema" -> Res.string.options_addis_ketema
        "lemi kura", "lemi-kura" -> Res.string.options_lemi_kura
        "addis ababa" -> Res.string.options_addis_ababa
        else -> null
    }
    return label?.let { stringResource(it) } ?: value
}

@Composable
fun localizedServiceArea(area: String): String {
    if (area.isBlank()) return area
    val parts = area.split(",")
    val localized = ArrayList<String>(parts.size)
    for (part in parts) {
        localized.add(localizedOptionLabel(part.trim()))
    }
    return localized.joinToString(", ")
}
