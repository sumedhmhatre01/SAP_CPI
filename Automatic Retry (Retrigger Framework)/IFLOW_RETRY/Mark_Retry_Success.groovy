import com.sap.gateway.ip.core.customdev.util.Message
import groovy.util.XmlParser
import groovy.xml.XmlUtil
import java.time.OffsetDateTime
import java.time.ZoneId

def Message processData(Message message) {

    String metadataXml = message.getProperty("RetryMetadataXML")?.toString()
    if (!metadataXml || !metadataXml.trim()) {
        throw new IllegalStateException(
            "RetryMetadataXML property is missing; cannot mark retry as SUCCESS"
        )
    }

    Node metadata = new XmlParser(false, false).parseText(metadataXml)

    String messageId = metadata.messageId[0]?.text()?.trim()
    if (!messageId) {
        throw new IllegalStateException("messageId is missing from retry metadata")
    }

    int retryCount = metadata.retryCount[0].text().trim().toInteger()
    String now = OffsetDateTime.now(ZoneId.of("Asia/Kolkata")).toString()

    metadata.status[0].setValue("SUCCESS")
    metadata.updatedAt[0].setValue(now)
    if (metadata.nextRetryTime && metadata.nextRetryTime.size() > 0) {
        metadata.nextRetryTime[0].setValue("")
    }

    Node history = metadata.retryHistory[0]
    if (history == null) {
        history = metadata.appendNode("retryHistory")
    }

    history.appendNode("attempt", [
        number: retryCount.toString(),
        timestamp: now,
        outcome: "SUCCESS"
    ])

    String updatedMetadata = XmlUtil.serialize(metadata)

    message.setProperty("MessageID", messageId)
    message.setProperty("RetryStatus", "SUCCESS")
    message.setProperty("RetryMetadataXML", updatedMetadata)
    message.setBody(updatedMetadata)

    return message
}
