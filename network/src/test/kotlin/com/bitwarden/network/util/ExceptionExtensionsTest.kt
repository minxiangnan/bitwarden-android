package com.bitwarden.network.util

import com.bitwarden.network.exception.CookieRedirectException
import com.bitwarden.network.exception.ServerMessageException
import com.bitwarden.network.model.BitwardenError
import com.bitwarden.network.model.CreateCipherResponseJson
import com.bitwarden.network.model.toBitwardenError
import kotlinx.serialization.json.Json
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

class ExceptionExtensionsTest {

    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    @Test
    fun `parseErrorBodyOrNull with CookieRedirectException should extract message`() {
        val expectedMessage = "Your request was interrupted because the app " +
            "needed to re-authenticate. Please try again."
        val error = CookieRedirectException(hostname = "example.com", message = expectedMessage)
            .toBitwardenError()

        val result = error.parseErrorBodyOrNull<CreateCipherResponseJson.Invalid>(
            codes = listOf(NetworkErrorCode.BAD_REQUEST),
            json = json,
        )

        assertEquals(expectedMessage, result?.message)
    }

    @Test
    fun `parseErrorBodyOrNull with Http and matching code should parse body`() {
        val responseBody = """
            {
                "message": "Bad request",
                "validationErrors": {
                    "Name": ["Name is required"]
                }
            }
        """.trimIndent()
        val error = BitwardenError.Http(
            throwable = HttpException(
                Response.error<Unit>(400, responseBody.toResponseBody()),
            ),
        )

        val result = error.parseErrorBodyOrNull<CreateCipherResponseJson.Invalid>(
            codes = listOf(NetworkErrorCode.BAD_REQUEST),
            json = json,
        )

        assertEquals("Bad request", result?.message)
        assertEquals(
            mapOf("Name" to listOf("Name is required")),
            result?.validationErrors,
        )
    }

    @Test
    fun `parseErrorBodyOrNull with Http and non-matching code should return null`() {
        val responseBody = """
            {
                "message": "Bad request",
                "validationErrors": null
            }
        """.trimIndent()
        val error = BitwardenError.Http(
            throwable = HttpException(
                Response.error<Unit>(400, responseBody.toResponseBody()),
            ),
        )

        val result = error.parseErrorBodyOrNull<CreateCipherResponseJson.Invalid>(
            codes = listOf(NetworkErrorCode.UNAUTHORIZED),
            json = json,
        )

        assertNull(result)
    }

    @Test
    fun `serverErrorText reads Vaultwarden validation and message fields`() {
        val outdated = httpError(
            """{"Message":"修订过期","ValidationErrors":{"RevisionDate":["修订版本已过期"]}}""",
        )
        assertEquals("修订版本已过期", outdated.serverErrorText())

        val upgrade = httpError("""{"ErrorModel":{"Message":"需要升级账户才能使用 TOTP"}}""")
        assertEquals("需要升级账户才能使用 TOTP", upgrade.serverErrorText())

        val description = httpError("""{"error_description":"invalid cipher"}""")
        assertEquals("invalid cipher", description.serverErrorText())

        assertNull(httpError("<html>nope</html>").serverErrorText())
    }

    @Test
    fun `failureKeepingMessage keeps the sentence after a typed parse misses`() {
        val throwable = httpError(
            """{"Message":"保存失败","ValidationErrors":{"":["名称不能为空"]}}""",
        )
        val error = throwable.toBitwardenError()
        assertNull(
            error.parseErrorBodyOrNull<CreateCipherResponseJson.Invalid>(
                codes = listOf(NetworkErrorCode.BAD_REQUEST),
                json = json,
            ),
        )
        val kept = error.failureKeepingMessage(throwable)
        assertEquals("名称不能为空", (kept as ServerMessageException).message)
    }

    @Test
    fun `parseErrorBodyOrNull with Network should return null`() {
        val error = BitwardenError.Network(throwable = IOException("timeout"))

        val result = error.parseErrorBodyOrNull<CreateCipherResponseJson.Invalid>(
            codes = listOf(NetworkErrorCode.BAD_REQUEST),
            json = json,
        )

        assertNull(result)
    }

    private fun httpError(body: String): HttpException = HttpException(
        Response.error<Unit>(
            400,
            body.toResponseBody(),
        ),
    )
}
