import com.sap.gateway.ip.core.customdev.util.Message
import java.time.OffsetDateTime
import java.time.ZoneId
import java.io.PrintWriter
import java.io.StringWriter

def Message processData(Message message) {

    // Read the exception captured by the SAP CPI Exception Subprocess.
    // CamelExceptionCaught is normally available as an exchange property.
    Throwable exception = message.getProperty("CamelExceptionCaught") as Throwable

    String errorMessage = exception?.getMessage() ?: "Unknown processing error"
    String errorClass = exception?.getClass()?.getName() ?: "Unknown"

    // Capture the full stack trace for diagnostic logging.
    String stackTrace = ""
    if (exception != null) {
        StringWriter writer = new StringWriter()
        PrintWriter printWriter = new PrintWriter(writer)
        exception.printStackTrace(printWriter)
        printWriter.flush()
        stackTrace = writer.toString()
    }

    // Try to find an HTTP status code in the exception or its causes.
    // Different CPI adapter/runtime exception classes expose status differently,
    // so this is best-effort. It may remain null for timeouts/connectivity errors.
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
            // This exception type does not expose getStatusCode().
        }

        current = current.getCause()
    }

    // Read framework context preserved by Generate_Message_ID.groovy.
    String messageId = message.getProperty("MessageID")?.toString()
    String originalPayload = message.getProperty("OriginalPayload")?.toString()

    // Timestamp in India Standard Time.
    String errorTimestamp = OffsetDateTime.now(
        ZoneId.of("Asia/Kolkata")
    ).toString()

    // Store captured details as exchange properties for subsequent steps.
    message.setProperty("ErrorMessage", errorMessage)
    message.setProperty("ErrorClass", errorClass)
    message.setProperty("ErrorStackTrace", stackTrace)
    message.setProperty("HTTPStatus", httpStatus)
    message.setProperty("ErrorTimestamp", errorTimestamp)
    message.setProperty("OriginalPayload", originalPayload)
    message.setProperty("MessageID", messageId)

    return message
}
