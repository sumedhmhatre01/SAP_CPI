import com.sap.gateway.ip.core.customdev.util.Message

def Message processData(Message message) {

    // Read MessageID from the incoming correlation header.
    String messageId =
        message.getHeader("X-Correlation-ID", String)

    if (!messageId) {
        throw new IllegalStateException(
            "X-Correlation-ID is missing"
        )
    }

    message.setProperty("MessageID", messageId)

    // Read scenario from incoming header FIRST.
    String scenario =
        message.getHeader("X-Test-Scenario", String)

    if (!scenario) {
        scenario = message.getProperty("TestScenario")?.toString()
    }

    if (!scenario) {
        scenario = "SUCCESS"
    }

    scenario = scenario.trim().toUpperCase()

    // Store scenario for downstream use.
    message.setProperty("TestScenario", scenario)

    // Forward request headers.
    message.setHeader("X-Correlation-ID", messageId)
    message.setHeader("Idempotency-Key", messageId)
    message.setHeader("X-Processing-Mode",
        message.getProperty("ProcessingMode")?.toString() ?: "INITIAL")
    message.setHeader("X-Test-Scenario", scenario)
    message.setHeader("Content-Type", "application/json")

    // Diagnostic properties.
    message.setProperty("Debug_Processor_Scenario", scenario)
    message.setProperty("Debug_Processor_MessageID", messageId)

    return message
}