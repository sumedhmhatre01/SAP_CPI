import com.sap.gateway.ip.core.customdev.util.Message
import java.time.OffsetDateTime
import java.time.ZoneId

String escapeXmlValue(Object value) {
    if (value == null) {
        return ""
    }

    return value.toString()
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")
}

def Message processData(Message message) {

    String messageId = message.getProperty("MessageID")?.toString()
    if (!messageId) {
        throw new IllegalStateException("MessageID is missing; cannot create retry metadata")
    }

    String errorMessage =
        message.getProperty("ErrorMessage")?.toString() ?: "Unknown error"

    String errorClass =
        message.getProperty("ErrorClass")?.toString() ?: "Unknown"

    def statusValue = message.getProperty("HTTPStatus")
    Integer httpStatus = null
    if (statusValue != null && statusValue.toString().trim()) {
        try {
            httpStatus = statusValue.toString().toInteger()
        } catch (NumberFormatException ignored) {
            httpStatus = null
        }
    }

    OffsetDateTime now = OffsetDateTime.now(ZoneId.of("Asia/Kolkata"))
    String timestamp = now.toString()

    // Retry only known temporary HTTP or connectivity failures.
    boolean retryableStatus = httpStatus != null &&
        [408, 429, 500, 502, 503, 504].contains(httpStatus)

    String errorText = (errorClass + " " + errorMessage).toLowerCase()

    boolean retryableConnectionError =
        errorText.contains("timeout") ||
        errorText.contains("timed out") ||
        errorText.contains("connection refused") ||
        errorText.contains("connection reset") ||
        errorText.contains("socketexception") ||
        errorText.contains("connectexception")

    boolean retryable = retryableStatus || retryableConnectionError

    String nextRetryTime = retryable ? now.plusMinutes(5).toString() : ""

    String status = retryable ? "PENDING" : "DEAD"
    String retryableText = retryable.toString()

    // Build XML metadata. Values are escaped to keep the XML well-formed.
    String metadataXml = """<?xml version="1.0" encoding="UTF-8"?>
<RetryMetadata>
    <messageId>${escapeXmlValue(messageId)}</messageId>
    <retryCount>0</retryCount>
    <maxRetryAttempts>3</maxRetryAttempts>
    <status>${status}</status>
    <retryable>${retryableText}</retryable>
    <lastErrorCode>${escapeXmlValue(httpStatus)}</lastErrorCode>
    <lastErrorMessage>${escapeXmlValue(errorMessage)}</lastErrorMessage>
    <errorClass>${escapeXmlValue(errorClass)}</errorClass>
    <createdAt>${escapeXmlValue(timestamp)}</createdAt>
    <updatedAt>${escapeXmlValue(timestamp)}</updatedAt>
    <nextRetryTime>${escapeXmlValue(nextRetryTime)}</nextRetryTime>
    <retryHistory/>
</RetryMetadata>"""

    message.setProperty("RetryMetadata", metadataXml)
    message.setBody(metadataXml)

    return message
}
