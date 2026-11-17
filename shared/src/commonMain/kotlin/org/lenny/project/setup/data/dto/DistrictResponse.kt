package org.lenny.project.setup.data.dto

import kotlinx.serialization.Serializable

@Serializable
internal data class DistrictResponse(val id: String, val name: String, val city: String)
