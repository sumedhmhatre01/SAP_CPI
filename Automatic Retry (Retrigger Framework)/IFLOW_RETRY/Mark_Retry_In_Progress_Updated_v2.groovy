import com.sap.gateway.ip.core.customdev.util.Message
import groovy.util.XmlSlurper
import groovy.xml.XmlUtil
import java.time.OffsetDateTime
import java.time.ZoneId

def Message processData(Message message) {

    String body = message.getBody(String)
    if (!body || !body.trim()) {
        throw new IllegalStateException("Retry metadata body is empty")
    }

    def document = new XmlSlurper(false, false).parseText(body)

    // Locate RetryMetadata even when General Splitter retains the outer
    // Data Store Select <messages><message id="..."> envelope.
    def metadata = document.depthFirst().find { node ->
        node.name().toString().tokenize(':').last() == "RetryMetadata"
    }

    if (metadata == null) {
        throw new IllegalStateException("RetryMetadata element was not found")
    }

    String messageId = metadata.messageId.text()?.trim()
    String status = metadata.status.text()?.trim()?.toUpperCase()
    boolean eligible = message.getProperty("RetryEligible") == true ||
        message.getProperty("RetryEligible")?.toString()?.equalsIgnoreCase("true")

    if (!messageId) {
        throw new IllegalStateException("messageId is missing from retry metadata")
    }
    if (status != "PENDING" || !eligible) {
        throw new IllegalStateException(
            "Cannot start retry. status=" + status +
            ", RetryEligible=" + message.getProperty("RetryEligible")
        )
    }

    int retryCount = metadata.retryCount.text().trim().toInteger()
    int maxRetryAttempts = metadata.maxRetryAttempts.text().trim().toInteger()

    if (retryCount >= maxRetryAttempts) {
        throw new IllegalStateException("Maximum retry attempts reached")
    }

    int currentAttempt = retryCount + 1
    String now = OffsetDateTime.now(ZoneId.of("Asia/Kolkata")).toString()

    metadata.retryCount[0].replaceBody(currentAttempt.toString())
    metadata.status[0].replaceBody("IN_PROGRESS")
    metadata.updatedAt[0].replaceBody(now)

    // Persist only the original RetryMetadata document, not the Data Store
    // Select/Splitter envelope. This avoids nesting envelopes on later selects.
    String updatedMetadata = XmlUtil.serialize(metadata)

    message.setProperty("MessageID", messageId)
    message.setProperty("RetryCount", currentAttempt)
    message.setProperty("MaxRetryAttempts", maxRetryAttempts)
    message.setProperty("RetryStatus", "IN_PROGRESS")
    message.setProperty("RetryMetadataXML", updatedMetadata)
    message.setBody(updatedMetadata)

    return message
}
