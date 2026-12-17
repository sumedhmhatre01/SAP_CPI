import com.sap.gateway.ip.core.customdev.util.Message

def Message processData(Message message) {

    String messageId = message.getProperty("MessageID")?.toString()
    if (!messageId) {
        throw new IllegalStateException(
            "MessageID exchange property is missing after Data Store Get"
        )
    }

    // The Data Store Get has restored the original payload as the message body.
    // Keep a stable correlation/idempotency key across all retry attempts.
    message.setHeader("X-Correlation-ID", messageId)
    message.setHeader("Idempotency-Key", messageId)
    message.setHeader("X-Processing-Mode", "RETRY")
    message.setProperty("ProcessingMode", "RETRY")

    // TEST ONLY: the mock receiver should succeed on the retry after the
    // initial SERVER_ERROR test. Remove this header in a real integration.
    message.setHeader("X-Test-Scenario", "SERVER_ERROR")
message.setProperty("TestScenario", "SERVER_ERROR")

    message.setHeader("Content-Type", "application/json")

    message.setProperty("Debug_Retry_MessageID", messageId)
    message.setProperty("Debug_Retry_Mode", "RETRY")
    message.setProperty("Debug_Retry_TestScenario", "SUCCESS")

    return message
}
