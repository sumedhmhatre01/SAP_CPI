import com.sap.gateway.ip.core.customdev.util.Message
import java.util.UUID

def Message processData(Message message) {

    // Generate a stable ID for the original business message.
    String messageId = "MSG-" + UUID.randomUUID().toString()

    // Store ID as an exchange property.
    message.setProperty("MessageID", messageId)

    // Pass ID across the ProcessDirect boundary as a header.
    message.setHeader("X-Correlation-ID", messageId)

    // Initialize processing metadata.
    message.setProperty("ProcessingMode", "INITIAL")
    message.setProperty("RetryCount", 0)
    message.setProperty("MaxRetryAttempts", 3)

    // Read test scenario.
    String scenario = (
        message.getProperty("TestScenario")
        ?: message.getHeader("X-Test-Scenario", String)
        ?: "SUCCESS"
    ).toString().trim().toUpperCase()

    message.setProperty("TestScenario", scenario)

    // Explicitly pass scenario to IFLOW_PROCESSOR.
    message.setHeader("X-Test-Scenario", scenario)

    // Preserve original payload.
    String originalPayload = message.getBody(String)
    message.setProperty("OriginalPayload", originalPayload)

    return message
}