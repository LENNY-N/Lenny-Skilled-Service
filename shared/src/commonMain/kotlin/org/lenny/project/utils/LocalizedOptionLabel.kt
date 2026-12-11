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
    val label = when (value.trim()) {
        "Today" -> Res.string.options_today
        "Tomorrow" -> Res.string.options_tomorrow
        "This Weekend" -> Res.string.options_this_weekend
        "Next Week" -> Res.string.options_next_week
        "Flexible" -> Res.string.options_flexible
        "8:00 AM – 11:00 AM" -> Res.string.options_8_00_am_11_00_am
        "11:00 AM – 2:00 PM" -> Res.string.options_11_00_am_2_00_pm
        "2:00 PM – 5:00 PM" -> Res.string.options_2_00_pm_5_00_pm
        "5:00 PM – 8:00 PM" -> Res.string.options_5_00_pm_8_00_pm
        "Today (< 24h)" -> Res.string.options_today_24h
        "2+ years" -> Res.string.options_2_years
        "5+ years" -> Res.string.options_5_years
        "10+ years" -> Res.string.options_10_years
        "Any experience" -> Res.string.options_any_experience
        "Under ETB 400" -> Res.string.options_under_etb_400
        "ETB 400 - 600" -> Res.string.options_etb_400_600
        "ETB 600+" -> Res.string.options_etb_600
        "Any rate" -> Res.string.options_any_rate
        "Government ID" -> Res.string.provider_setup_government_id
        "Kebele ID Card" -> Res.string.provider_setup_kebele_id
        "Valid Passport" -> Res.string.provider_setup_passport
        "Renewed Driver's License" -> Res.string.options_renewed_driver_s_license
        "Rating: High to Low" -> Res.string.options_rating_high_to_low
        "Rating: Low to High" -> Res.string.options_rating_low_to_high
        "Nearest First" -> Res.string.options_nearest_first
        "Price: Low to High" -> Res.string.options_price_low_to_high
        "Most Recent" -> Res.string.options_most_recent
        "Lowest Price" -> Res.string.options_lowest_price
        "Highest Rated" -> Res.string.options_highest_rated
        "Current Jobs" -> Res.string.customer_home_current_jobs
        "Recommended" -> Res.string.options_recommended
        "Invites" -> Res.string.options_invites
        "Home" -> Res.string.customer_home_title
        "Jobs" -> Res.string.home_tab_jobs
        "Profile" -> Res.string.edit_profile_profile
        "Normal" -> Res.string.options_normal
        "Urgent" -> Res.string.options_urgent
        "Confirmed" -> Res.string.home_confirmed
        "Scheduled" -> Res.string.home_scheduled
        "In Progress" -> Res.string.home_in_progress
        "Completed" -> Res.string.home_completed
        "Waiting for confirmation" -> Res.string.jobs_waiting_for_confirmation
        "Under review" -> Res.string.jobs_under_review
        "Cancelled" -> Res.string.marketplace_status_cancelled
        "Monday" -> Res.string.provider_setup_monday
        "Tuesday" -> Res.string.provider_setup_tuesday
        "Wednesday" -> Res.string.provider_setup_wednesday
        "Thursday" -> Res.string.provider_setup_thursday
        "Friday" -> Res.string.provider_setup_friday
        "Saturday" -> Res.string.provider_setup_saturday
        "Sunday" -> Res.string.provider_setup_sunday
        "Plumbing" -> Res.string.options_plumbing
        "Electrical" -> Res.string.options_electrical
        "Tutor" -> Res.string.options_tutor
        "Carpentry" -> Res.string.options_carpentry
        "Cleaning" -> Res.string.options_cleaning
        "Painting" -> Res.string.options_painting
        "Bole / Megenagna" -> Res.string.options_bole_megenagna
        "Bole" -> Res.string.options_bole
        "Kirkos", "Chirkos" -> Res.string.options_kirkos
        "Yeka" -> Res.string.options_yeka
        "Nifas Silk", "Nifas Silk-Lafto", "Nifas Silk Lafto" -> Res.string.options_nifas_silk
        "Arada" -> Res.string.options_arada
        "Lideta" -> Res.string.options_lideta
        "Kolfe Keranio", "Kolfe-Keranio", "Kolfe Keranyo", "Kolfe-Keranyo" -> Res.string.options_kolfe_keranio
        "Akaki Kality", "Akaki Kaliti", "Akaki-Kality", "Akaki-Kaliti" -> Res.string.options_akaki_kality
        "Gullele", "Gulele" -> Res.string.options_gullele
        "Addis Ketema", "Addis-Ketema" -> Res.string.options_addis_ketema
        "Lemi Kura", "Lemi-Kura" -> Res.string.options_lemi_kura
        "Addis Ababa" -> Res.string.options_addis_ababa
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
