
import com.sap.gateway.ip.core.customdev.util.Message

def Message processData(Message message) {

    // Capture incoming values for debugging.
    String incomingHeader =
        message.getHeader("X-Test-Scenario", String)

    String incomingProperty =
        message.getProperty("TestScenario")?.toString()

    message.setProperty("Debug_Incoming_Header", incomingHeader)
    message.setProperty("Debug_TestScenario_Property", incomingProperty)

    /*
     * Read scenario from incoming HTTP header first.
     * Fall back to exchange property, then SUCCESS.
     */
    String scenario = (
        incomingHeader
        ?: incomingProperty
        ?: "SUCCESS"
    ).toString().trim().toUpperCase()

    int responseCode
    String responseBody

    switch (scenario) {

        case "SUCCESS":
            responseCode = 200
            responseBody = '{"status":"SUCCESS","message":"Mock employee processed successfully"}'
            break

        case "SERVER_ERROR":
            responseCode = 500
            responseBody = '{"status":"ERROR","message":"Simulated Internal Server Error"}'
            break

        case "UNAVAILABLE":
            responseCode = 503
            responseBody = '{"status":"ERROR","message":"Simulated Service Unavailable"}'
            break

        case "VALIDATION_ERROR":
            responseCode = 400
            responseBody = '{"status":"ERROR","message":"Simulated invalid employee data"}'
            break

        case "TIMEOUT":

            // TEST ONLY: Deliberately delay the response.
            // Default delay: 65000 ms; maximum: 120000 ms.
            // Do not use Thread.sleep in production.

            int delayMs = 65000

            String requestedDelay =
                message.getHeader("X-Test-Delay-Ms", String)

            if (requestedDelay) {
                try {
                    delayMs = Integer.parseInt(requestedDelay)
                } catch (NumberFormatException ignored) {
                    delayMs = 65000
                }
            }

            delayMs = Math.max(0, Math.min(delayMs, 120000))

            Thread.sleep(delayMs)

            responseCode = 200
            responseBody = '{"status":"SUCCESS","message":"Delayed mock response"}'
            break

        default:
            responseCode = 400
            responseBody = '{"status":"ERROR","message":"Unknown X-Test-Scenario"}'
            break
    }

    // Set HTTP response status.
    message.setHeader("CamelHttpResponseCode", responseCode)

    // Set response content type.
    message.setHeader("Content-Type", "application/json")

    // Set response body.
    message.setBody(responseBody)

    // Store debugging information.
    message.setProperty("DebugScenario", scenario)
    message.setProperty("DebugResponseCode", responseCode)

    return message
}
