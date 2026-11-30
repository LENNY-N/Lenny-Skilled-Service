package org.lenny.project.jobs

import io.ktor.http.Url
import org.lenny.project.home.JobDraft
import org.lenny.project.jobs.domain.model.*
import org.lenny.project.jobs.presentation.toServiceRequestInput
import kotlin.test.*

class ServiceLocationTest {
    @Test fun sharedLinksSurviveDraftSubmissionAndOpenWithoutBeingGeocoded() {
        val link = "https://maps.app.goo.gl/ExamplePin123"
        val state = org.lenny.project.home.presentation.servicedetails.ServiceDetailsUiState(
            categoryId = "repairs", description = "Repair my leaking kitchen tap. Water drips continuously under the sink and collects inside the cabinet whenever the faucet is used.", preferredDate = "Tomorrow",
            exactLocation = "Blue gate", mapsLink = link)
        assertTrue(state.hasValidLocation)
        val input = assertNotNull(state.toJobDraft().toServiceRequestInput())
        assertEquals("Blue gate", input.exactLocation)
        assertEquals(link, input.locationUrl)
        assertEquals(link, serviceLocationMapsUrl(input.exactLocation, "Bole", false, input.locationUrl))
        assertEquals(link, serviceLocationMapsUrl(input.exactLocation, "Bole", true, input.locationUrl))
        assertTrue(state.copy(exactLocation = "").hasValidLocation)
        assertFalse(state.copy(mapsLink = "https://example.com/invalid").hasValidLocation)
        assertTrue(state.copy(mapsLink = "").hasValidLocation)
        assertFalse(state.copy(exactLocation = "", mapsLink = "").hasValidLocation)
    }

    @Test fun acceptsGoogleMapsShareLinksAndRejectsLookalikesAndOtherProtocols() {
        listOf("https://maps.app.goo.gl/Example123", "https://goo.gl/maps/Example123",
            "https://www.google.com/maps/place/Addis+Ababa", "https://maps.google.com/?q=9,38")
            .forEach { assertTrue(isGoogleMapsLink(it), it) }
        listOf("http://maps.app.goo.gl/Example123", "https://maps.app.goo.gl.evil.com/Example123",
            "https://google.com/search?q=location", "https://example.com/maps", "javascript:alert(1)",
            "https://user@maps.app.goo.gl/Example123", "https://maps.app.goo.gl:8080/Example123",
            "https://maps.app.goo.gl/", "https://goo.gl/not-maps/Example123", "copy this https://maps.app.goo.gl/Example123")
            .forEach { assertFalse(isGoogleMapsLink(it), it) }
    }

    @Test fun legacyCombinedLocationMigratesToSeparateRequestFields() {
        val pin = ServiceLocationPin(9.0192, 38.7525)
        val address = "House 12\nBlue gate behind the pharmacy"
        val location = serviceLocationValue(address, pin)
        val draft = JobDraft(categoryId = "repairs", description = "Repair my leaking kitchen tap. Water drips continuously under the sink and collects inside the cabinet whenever the faucet is used.", exactLocation = location)
        val input = assertNotNull(draft.toServiceRequestInput())
        assertEquals(pin.mapsUrl, input.locationUrl)
        assertEquals(address, input.exactLocation)
        val directions = Url(assertNotNull(serviceLocationMapsUrl(input.exactLocation, "Bole", true, input.locationUrl)))
        assertEquals(pin.coordinates, directions.parameters["destination"])
    }

    @Test fun supportsLinkOnlyAndEnforcesApiLocationLimits() {
        val draft = JobDraft(categoryId = "repairs", description = "Repair my leaking kitchen tap. Water drips continuously under the sink and collects inside the cabinet whenever the faucet is used.",
            locationUrl = "https://maps.app.goo.gl/Example123")
        val input = assertNotNull(draft.toServiceRequestInput())
        assertEquals("", input.exactLocation)
        assertEquals(draft.locationUrl, input.locationUrl)
        assertNull(draft.copy(locationUrl = null).toServiceRequestInput())
        assertNull(draft.copy(locationUrl = "https://example.com/pin").toServiceRequestInput())
        assertNull(draft.copy(exactLocation = "a".repeat(1001)).toServiceRequestInput())
        assertNotNull(draft.copy(exactLocation = "a".repeat(1000)).toServiceRequestInput())
        assertNull(draft.copy(locationUrl = "https://maps.app.goo.gl/" + "a".repeat(2048)).toServiceRequestInput())
    }

    @Test fun pinOnlyLocationIsValidAndRemovingPinPreservesAddress() {
        val pin = ServiceLocationPin(-9.5, -38.5)
        assertEquals(pin, serviceLocationPin(serviceLocationValue("", pin)))
        assertEquals("House 12", serviceLocationValue(serviceLocationAddress(serviceLocationValue("House 12", pin)), null))
        val nearZero = ServiceLocationPin(0.0000001, -0.0000001)
        assertEquals(nearZero, serviceLocationPin(serviceLocationValue("", nearZero)))
    }

    @Test fun manualDirectionsAreEncodedAndIncludeGeneralArea() {
        val url = Url(assertNotNull(serviceLocationMapsUrl("Gate #2 & courtyard", "Bole, Addis Ababa", true)))
        assertEquals("Gate #2 & courtyard, Bole, Addis Ababa", url.parameters["destination"])
        assertNull(serviceLocationMapsUrl("", "Bole", true))
    }

    @Test fun malformedOrOutOfRangePinsAreNeverUsedForDirections() {
        assertNull(serviceLocationPin("https://www.google.com/maps/search/?api=1&query=91,38"))
        assertNull(serviceLocationPin("https://example.com/maps/search/?api=1&query=9,38"))
        assertFalse(ServiceLocationPin(Double.NaN, 38.0).isValid)
        assertFalse(ServiceLocationPin(9.0, 181.0).isValid)
    }

    @Test fun dialerAcceptsFormattedPhoneButRejectsCommandsAndMissingNumbers() {
        assertEquals("tel:+251911234567", customerDialerUrl("+251 (91) 123-4567"))
        assertNull(customerDialerUrl(null))
        assertNull(customerDialerUrl(""))
        assertNull(customerDialerUrl("*123#"))
        assertNull(customerDialerUrl("+251911234567;123"))
        assertNull(customerDialerUrl("123"))
    }
}
