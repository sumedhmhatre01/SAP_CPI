import com.sap.gateway.ip.core.customdev.util.Message
import groovy.util.XmlSlurper
import java.time.OffsetDateTime
import java.time.ZoneId

def Message processData(Message message) {

    String body = message.getBody(String)
    if (!body || !body.trim()) {
        throw new IllegalStateException("Data Store Select returned an empty entry")
    }

    def document = new XmlSlurper(false, false).parseText(body)

    // General Splitter may retain the Data Store Select envelope:
    // <messages><message id="..."><RetryMetadata>...</RetryMetadata></message></messages>
    // It may also provide the metadata element directly.
    def metadata = document.depthFirst().find { node ->
        node.name().toString().tokenize(':').last() == "RetryMetadata"
    }

    if (metadata == null) {
        throw new IllegalStateException(
            "RetryMetadata element was not found in the split Data Store entry. " +
            "Check the Data Store Select output and General Splitter XPath."
        )
    }

    String messageId = metadata.messageId.text()?.trim()
    String status = metadata.status.text()?.trim()?.toUpperCase()
    String nextRetryTimeText = metadata.nextRetryTime.text()?.trim()

    if (!messageId) {
        throw new IllegalStateException("messageId is missing from retry metadata")
    }

    int retryCount
    int maxRetryAttempts
    try {
        retryCount = metadata.retryCount.text().trim().toInteger()
        maxRetryAttempts = metadata.maxRetryAttempts.text().trim().toInteger()
    } catch (Exception e) {
        throw new IllegalStateException(
            "retryCount or maxRetryAttempts is missing/invalid in retry metadata", e
        )
    }

    boolean eligible = false
    String reason

    if (status != "PENDING") {
        reason = "Status is not PENDING"
    } else if (retryCount >= maxRetryAttempts) {
        reason = "Maximum retry attempts reached"
    } else if (!nextRetryTimeText) {
        reason = "nextRetryTime is missing"
    } else {
        try {
            OffsetDateTime nextRetryTime = OffsetDateTime.parse(nextRetryTimeText)
            OffsetDateTime now = OffsetDateTime.now(ZoneId.of("Asia/Kolkata"))
            eligible = !nextRetryTime.isAfter(now)
            reason = eligible ? "Retry is due" : "Retry time has not arrived"
        } catch (Exception e) {
            reason = "Invalid nextRetryTime: " + nextRetryTimeText
        }
    }

    message.setProperty("MessageID", messageId)
    message.setProperty("RetryCount", retryCount)
    message.setProperty("MaxRetryAttempts", maxRetryAttempts)
    message.setProperty("RetryStatus", status ?: "")
    message.setProperty("NextRetryTime", nextRetryTimeText ?: "")
    message.setProperty("RetryEligible", eligible)
    message.setProperty("RetryEligibilityReason", reason)

    return message
}
