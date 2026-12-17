import com.sap.gateway.ip.core.customdev.util.Message

def Message processData(Message message) {
    String metadataXml = message.getBody(String)

    if (!metadataXml || !metadataXml.trim()) {
        throw new IllegalStateException(
            "Cannot preserve retry metadata because the message body is empty"
        )
    }

    message.setProperty("RetryMetadataXML", metadataXml)
    return message
}
