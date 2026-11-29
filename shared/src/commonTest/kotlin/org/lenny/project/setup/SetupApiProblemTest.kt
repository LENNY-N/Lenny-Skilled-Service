package org.lenny.project.setup

import kotlin.test.*
import org.lenny.project.setup.data.dto.parseSetupApiProblem
import org.lenny.project.setup.presentation.issues

class SetupApiProblemTest {
    @Test fun nestedFieldErrorsTakePriorityOverGenericDetail() {
        val problem = parseSetupApiProblem(400, """{"detail":"One or more request fields are invalid","errors":{"previousWork[0].description":["must not be blank"],"categories":["must not be null","select a category"]}}""")
        val issues = problem.issues()
        assertEquals(3, issues.size)
        assertEquals("previousWork[0].description", issues[0].field)
        assertEquals("must not be blank", issues[0].message)
        assertFalse(issues.any { it.message == problem.detail })
    }

    @Test fun detailThenTitleAreUsedWhenThereAreNoFieldErrors() {
        assertEquals("Phone already in use", parseSetupApiProblem(409, """{"detail":"Phone already in use","title":"Conflict"}""").issues().single().message)
        assertEquals("Unavailable", parseSetupApiProblem(503, """{"title":"Unavailable"}""").issues().single().message)
    }

    @Test fun malformedAndEmptyBodiesUseResourceFallback() {
        for (body in listOf("", "<html>Bad gateway</html>", "null", "{}")) {
            assertNotNull(parseSetupApiProblem(502, body).issues().single().resource)
        }
    }
}
