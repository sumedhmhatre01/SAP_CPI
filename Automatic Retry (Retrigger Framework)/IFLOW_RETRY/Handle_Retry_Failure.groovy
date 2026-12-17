import com.sap.gateway.ip.core.customdev.util.Message
import groovy.util.XmlParser
import groovy.xml.XmlUtil
import java.time.OffsetDateTime
import java.time.ZoneId
import java.io.PrintWriter
import java.io.StringWriter

def Message processData(Message message) {

    String metadataXml = message.getProperty("RetryMetadataXML")?.toString()
    if (!metadataXml || !metadataXml.trim()) {
        throw new IllegalStateException(
            "RetryMetadataXML property is missing in retry exception subprocess"
        )
    }

    Node metadata = new XmlParser(false, false).parseText(metadataXml)

    String messageId = metadata.messageId[0]?.text()?.trim()
    if (!messageId) {
        throw new IllegalStateException("messageId is missing from retry metadata")
    }

    int retryCount = metadata.retryCount[0].text().trim().toInteger()
    int maxRetryAttempts = metadata.maxRetryAttempts[0].text().trim().toInteger()

    Throwable exception = message.getProperty("CamelExceptionCaught") as Throwable
    String errorMessage = exception?.getMessage() ?: "Unknown retry processing error"
    String errorClass = exception?.getClass()?.getName() ?: "Unknown"
    String stackTrace = ""

    if (exception != null) {
        StringWriter writer = new StringWriter()
        PrintWriter printWriter = new PrintWriter(writer)
        exception.printStackTrace(printWriter)
        printWriter.flush()
        stackTrace = writer.toString()
    }

    Integer httpStatus = null
    Throwable current = exception
    while (current != null && httpStatus == null) {
        try {
            def statusMethod = current.getClass().getMethod("getStatusCode")
            def statusValue = statusMethod.invoke(current)
            if (statusValue != null) {
                httpStatus = statusValue.toString().toInteger()
            }
        } catch (Exception ignored) {
            // HTTP status extraction depends on the adapter exception type.
        }
        current = current.getCause()
    }

    String errorText = (errorClass + " " + errorMessage).toLowerCase()
    boolean retryableStatus = httpStatus != null &&
        [408, 429, 500, 502, 503, 504].contains(httpStatus)
    boolean retryableConnectionError =
        errorText.contains("timeout") ||
        errorText.contains("timed out") ||
        errorText.contains("connection refused") ||
        errorText.contains("connection reset") ||
        errorText.contains("socketexception") ||
        errorText.contains("connectexception")

    boolean retryable = retryableStatus || retryableConnectionError

    OffsetDateTime now = OffsetDateTime.now(ZoneId.of("Asia/Kolkata"))
    String timestamp = now.toString()

    metadata.lastErrorCode[0].setValue(httpStatus != null ? httpStatus.toString() : errorClass)
    metadata.lastErrorMessage[0].setValue(errorMessage)
    metadata.updatedAt[0].setValue(timestamp)

    if (metadata.errorClass && metadata.errorClass.size() > 0) {
        metadata.errorClass[0].setValue(errorClass)
    } else {
        metadata.appendNode("errorClass", errorClass)
    }

    if (metadata.errorStackTrace && metadata.errorStackTrace.size() > 0) {
        metadata.errorStackTrace[0].setValue(stackTrace)
    } else {
        metadata.appendNode("errorStackTrace", stackTrace)
    }

    Node history = metadata.retryHistory[0]
    if (history == null) {
        history = metadata.appendNode("retryHistory")
    }

    Node attempt = history.appendNode("attempt")
    attempt.appendNode("number", retryCount.toString())
    attempt.appendNode("timestamp", timestamp)
    attempt.appendNode("outcome", "FAILURE")
    attempt.appendNode("errorCode", httpStatus != null ? httpStatus.toString() : errorClass)
    attempt.appendNode("errorMessage", errorMessage)

    String nextRetryTime = ""
    String finalStatus

    if (!retryable || retryCount >= maxRetryAttempts) {
        finalStatus = "DEAD"
    } else {
        finalStatus = "PENDING"
        int delayMinutes = (retryCount == 1) ? 15 : 30
        nextRetryTime = now.plusMinutes(delayMinutes).toString()
    }

    metadata.status[0].setValue(finalStatus)

    if (metadata.nextRetryTime && metadata.nextRetryTime.size() > 0) {
        metadata.nextRetryTime[0].setValue(nextRetryTime)
    } else {
        metadata.appendNode("nextRetryTime", nextRetryTime)
    }

    if (metadata.retryable && metadata.retryable.size() > 0) {
        metadata.retryable[0].setValue(retryable.toString())
    }

    String updatedMetadata = XmlUtil.serialize(metadata)

    message.setProperty("MessageID", messageId)
    message.setProperty("RetryCount", retryCount)
    message.setProperty("RetryStatus", finalStatus)
    message.setProperty("NextRetryTime", nextRetryTime)
    message.setProperty("HTTPStatus", httpStatus)
    message.setProperty("ErrorMessage", errorMessage)
    message.setProperty("RetryMetadataXML", updatedMetadata)
    message.setBody(updatedMetadata)

    return message
}
