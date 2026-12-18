package com.repforge.backend

import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.server.testing.testApplication
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class HealthTest {
    @Test
    fun `health reports ok and the build version`() = testApplication {
        application { module(version = "1.2.3") }

        val response = client.get("/health")

        assertEquals(HttpStatusCode.OK, response.status)
        assertTrue(response.contentType()?.match(ContentType.Application.Json) == true)
        assertEquals("""{"status":"ok","version":"1.2.3"}""", response.bodyAsText())
    }

    @Test
    fun `the default version is dev when not running from a built jar`() = testApplication {
        application { module() }

        assertEquals("""{"status":"ok","version":"dev"}""", client.get("/health").bodyAsText())
    }

    @Test
    fun `unknown paths are not found`() = testApplication {
        application { module(version = "1.2.3") }

        assertEquals(HttpStatusCode.NotFound, client.get("/v1/anything").status)
    }
}
