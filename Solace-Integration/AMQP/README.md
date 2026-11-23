# SAP CPI -- Solace AMQP Integration

## 1. Project Overview

This project demonstrates asynchronous messaging between SAP Cloud
Integration (CPI) iFlows using **Solace Advanced Event Mesh with AMQP
1.0**.

Employee data is submitted from Postman to an HTTPS endpoint exposed by
the first iFlow. The first iFlow publishes the incoming message to a
Solace queue using the SAP CPI AMQP Receiver adapter. A second iFlow
uses the AMQP Sender adapter to consume messages from the same queue and
write the payload to the SAP CPI Data Store.

The AMQP publisher was tested successfully: Postman returned HTTP 200
OK, and the message was observed in the Solace queue after the competing
consumer was stopped. Complete consumer-side verification should be
recorded after deploying and testing the second iFlow.

## 2. Architecture

``` text
                    POSTMAN
                       |
                       | HTTP POST
                       | Employee JSON
                       v
          +-----------------------------+
          |            iFlow 1          |
          |                             |
          |         HTTPS Sender        |
          |              |              |
          |              v              |
          |         AMQP Receiver       |
          +-----------------------------+
                       |
                       | AMQP 1.0 over TCP/TLS
                       v
          +-----------------------------+
          |    SOLACE ADVANCED EVENT    |
          |             MESH            |
          |                             |
          |        Employee_Queue       |
          +-----------------------------+
                       |
                       | AMQP 1.0 over TCP/TLS
                       v
          +-----------------------------+
          |            iFlow 2          |
          |                             |
          |          AMQP Sender        |
          |              |              |
          |              v              |
          |     Data Store Operations   |
          |            (Write)          |
          +-----------------------------+
                       |
                       v
          +-----------------------------+
          |       SAP CPI DATA STORE    |
          |                             |
          |       EMPLOYEE_DATASTORE    |
          +-----------------------------+
```

## 3. Technologies Used

-   SAP Integration Suite
-   SAP Cloud Integration (CPI)
-   Solace Advanced Event Mesh
-   AMQP 1.0
-   AMQP Sender and Receiver adapters
-   HTTPS Sender adapter
-   Postman
-   SAP CPI Data Store
-   JSON
-   TLS-secured TCP connection

## 4. Integration Flow Details

### iFlow 1 -- Postman to Solace using AMQP

**Integration Flow Name:** `IFLOW_POSTMAN_TO_SOLACE_AMQP`

**Objective:** Receive employee data from Postman and publish it to the
Solace queue using AMQP.

**Flow Components:**

  -----------------------------------------------------------------------
  Component               Configuration           Purpose
  ----------------------- ----------------------- -----------------------
  HTTPS Sender Adapter    HTTP POST               Receives employee JSON
                                                  from Postman

  AMQP Receiver Adapter   Queue destination       Publishes the message
                                                  to Solace
  -----------------------------------------------------------------------

**Processing Flow:**

1.  Postman sends an HTTP POST request containing employee JSON.
2.  The HTTPS Sender adapter receives the request.
3.  The message is passed to the AMQP Receiver adapter.
4.  The AMQP Receiver publishes the message to `Employee_Queue`.
5.  Solace holds the message until a consumer receives it.

**AMQP Receiver connection settings used:**

  Property              Value
  --------------------- ----------------------------------------------------
  Transport             TCP
  Host                  `mr-connection-4380m6j9pib.messaging.solace.cloud`
  Port                  `5671`
  TLS                   Enabled
  Authentication        SASL
  Credential artifact   `SOLACE_CREDENTIALS`
  Proxy Type            Internet
  Destination           `Employee_Queue`

Use the broker hostname shown in your own Solace console if it differs.
The host field was configured with the hostname only, with the port
entered separately. Do not include `amqps://` in the Host field when the
adapter provides separate Host and Port fields.

### iFlow 2 -- Solace to SAP CPI Data Store using AMQP

**Integration Flow Name:** `IFLOW_SOLACE_AMQP_TO_DATASTORE`

**Objective:** Consume employee messages from Solace and write the
payload to the SAP CPI Data Store.

**Flow Components:**

  -----------------------------------------------------------------------
  Component               Configuration           Purpose
  ----------------------- ----------------------- -----------------------
  AMQP Sender Adapter     Queue consumer          Consumes messages from
                                                  Solace

  Data Store Operations   Write                   Saves employee JSON in
                                                  CPI Data Store
  -----------------------------------------------------------------------

**Processing Flow:**

1.  The AMQP Sender connects to Solace.
2.  It consumes messages from `Employee_Queue`.
3.  The message is passed to Data Store Operations.
4.  The Write operation stores the payload in the CPI Data Store.
5.  The message is settled/acknowledged according to the AMQP adapter's
    configured processing and retry behavior.

**AMQP Sender connection settings:**

  Property              Value
  --------------------- ----------------------------------------------------
  Transport             TCP
  Host                  `mr-connection-4380m6j9pib.messaging.solace.cloud`
  Port                  `5671`
  TLS                   Enabled
  Authentication        SASL
  Credential artifact   `SOLACE_CREDENTIALS`
  Proxy Type            Internet
  Queue                 `Employee_Queue`

**AMQP Sender processing settings configured for the exercise:**

  Property                             Value
  ------------------------------------ ------------------
  Queue Name                           `Employee_Queue`
  Number of Concurrent Processes       1
  Max. Number of Prefetched Messages   5
  Consume Expired Messages             Unchecked
  Max. Number of Retries               5
  Delivery Status After Max. Retries   REJECTED

### Data Store Configuration

The second iFlow uses Data Store Operations with the Write operation.

  Property            Value
  ------------------- ----------------------------
  Operation           Write
  Data Store Name     `EMPLOYEE_DATASTORE`
  Visibility          Global
  Entry ID            Dynamic message identifier
  Expiration Period   30 days

Use a unique Entry ID for each message so that one employee payload does
not overwrite another. Confirm that the chosen expression is available
and populated in the iFlow runtime.

## 5. Solace Broker Configuration

The Solace resources used in this exercise:

  Property               Value
  ---------------------- ------------------
  Event Broker Service   `SAP-CPI-SOLACE`
  Message VPN            `sap-cpi-solace`
  Queue Name             `Employee_Queue`
  Messaging Protocol     AMQP 1.0
  Transport              TCP
  Secure AMQP Port       `5671`

The queue is used by both the AMQP publisher and consumer iFlows. Only
one active consumer should be used during isolated publisher testing;
another deployed iFlow consuming from the same queue can take messages
before they are visible in the queue statistics.

## 6. Security Configuration

The Solace username and password are maintained in SAP CPI Security
Material.

  -----------------------------------------------------------------------
  Artifact                Name                    Purpose
  ----------------------- ----------------------- -----------------------
  User Credentials        `SOLACE_CREDENTIALS`    Stores the Solace
                                                  username and password

  -----------------------------------------------------------------------

The AMQP adapter uses SASL authentication and a TLS-secured connection.

**Security note:** Never commit passwords, tokens, private keys, or
other secrets to GitHub. Keep credentials in SAP CPI Security Material
and use placeholders in any configuration examples.

## 7. Sample Employee JSON Payload

The following sample payload can be sent from Postman:

``` json
{
    "EmployeeID": 201,
    "FirstName": "Amit",
    "LastName": "Patil",
    "Department": "Sales",
    "Salary": 50000
}
```

## 8. Testing iFlow 1 with Postman

### Request Configuration

  Property        Value
  --------------- -----------------------------------------------------
  Method          POST
  URL             Deployed SAP CPI HTTPS endpoint
  Authorization   No Auth, if configured that way in the HTTPS sender
  Content-Type    `application/json`
  Body            Raw JSON

### Testing Procedure

1.  Deploy `IFLOW_POSTMAN_TO_SOLACE_AMQP`.
2.  Copy the HTTPS endpoint generated by SAP CPI.
3.  Open Postman and create a POST request.
4.  Enter the CPI endpoint.
5.  Set `Content-Type` to `application/json`.
6.  Select Body → Raw → JSON.
7.  Enter the sample employee payload.
8.  Click Send.
9.  Verify the HTTP response.
10. Open Solace Broker Manager and inspect `Employee_Queue`.

### Publisher Test Result

The AMQP publisher test was successful:

-   Postman returned **HTTP 200 OK**.
-   The message was observed in `Employee_Queue`.
-   The queue message became visible after the previously deployed
    Advanced Event Mesh consumer iFlow was undeployed. This avoided that
    other consumer taking messages from the shared queue during the AMQP
    publisher test.

## 9. Testing iFlow 2

After deploying `IFLOW_SOLACE_AMQP_TO_DATASTORE`:

1.  Confirm that the AMQP Sender iFlow is Started.
2.  Check SAP CPI Message Processing for the consumer iFlow.
3.  Confirm that the message is processed successfully.
4.  Open the CPI Data Store and inspect `EMPLOYEE_DATASTORE`.
5.  Verify that the employee JSON is stored under its unique Entry ID.
6.  Check the Solace queue statistics to confirm that the message has
    been consumed.

Record the actual deployment and test outcome here after completing the
consumer-side test.

## 10. Key Concepts Demonstrated

-   Asynchronous messaging between independent SAP CPI iFlows.
-   AMQP 1.0 messaging with Solace Advanced Event Mesh.
-   Publishing messages to a Solace queue using the AMQP Receiver
    adapter.
-   Consuming messages from a Solace queue using the AMQP Sender
    adapter.
-   TCP transport with TLS.
-   SASL authentication.
-   SAP CPI Security Material for credentials.
-   Queue-based message buffering.
-   SAP CPI Data Store Write operations.
-   Testing integrations using Postman.

## 11. Advantages of This Architecture

-   **Loose Coupling:** The publishing and consuming iFlows operate
    independently.
-   **Asynchronous Processing:** The publisher does not need to wait for
    the consumer to finish processing.
-   **Message Buffering:** Solace can hold messages until a consumer is
    available.
-   **Independent Components:** Publisher and consumer iFlows can be
    maintained separately.
-   **Interoperability:** AMQP is a messaging protocol supported by
    multiple platforms and products.

## 12. Conclusion

This project demonstrates how SAP Cloud Integration can exchange
messages with Solace Advanced Event Mesh using AMQP 1.0.

Two independent iFlows are designed for this scenario:

-   The first iFlow receives employee data from Postman through HTTPS
    and publishes it to a Solace queue using the AMQP Receiver adapter.
-   The second iFlow consumes messages from the same queue using the
    AMQP Sender adapter and writes the payload to SAP CPI Data Store.

The AMQP publisher was successfully tested with Postman and Solace queue
monitoring. Complete end-to-end consumer verification should be
documented after confirming successful Data Store storage by the AMQP
consumer iFlow.

------------------------------------------------------------------------

**Project:** SAP CPI -- Solace AMQP Integration\
**Messaging Protocol:** AMQP 1.0\
**Transport:** TCP with TLS\
**Platform:** SAP Integration Suite -- Cloud Integration
