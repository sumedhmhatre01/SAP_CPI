# SAP CPI -- Solace Advanced Event Mesh Integration (SMF)

## 1. Project Overview

This project demonstrates asynchronous messaging between two SAP Cloud
Integration (CPI) iFlows using **Solace Advanced Event Mesh**.

The integration uses the Solace Advanced Event Mesh adapter with the SMF
(Solace Message Format) protocol to publish and consume messages through
a Solace Queue.

Employee data is sent from Postman to SAP CPI using an HTTPS POST
request. The first iFlow publishes the incoming message to a Solace
Queue. The second iFlow consumes the message from the queue and stores
the employee data in the SAP CPI Data Store.

## 2. Architecture

``` text
                 POSTMAN
                    |
                    | HTTP POST
                    | Employee JSON
                    v
        +---------------------------+
        |          iFlow 1           |
        |                           |
        |       HTTPS Sender        |
        |            |              |
        |            v              |
        | AdvancedEventMesh Receiver|
        +---------------------------+
                    |
                    | SMF Protocol
                    | Persistent Delivery
                    v
        +---------------------------+
        |   SOLACE ADVANCED EVENT   |
        |           MESH            |
        |                           |
        |       Employee_Queue      |
        +---------------------------+
                    |
                    | SMF Protocol
                    v
        +---------------------------+
        |          iFlow 2           |
        |                           |
        | AdvancedEventMesh Sender  |
        |            |              |
        |            v              |
        |   Data Store Operations   |
        |         (Write)           |
        +---------------------------+
                    |
                    v
        +---------------------------+
        |     SAP CPI DATA STORE    |
        |                           |
        |     EMPLOYEE_DATASTORE    |
        +---------------------------+
```

## 3. Technologies Used

-   SAP Integration Suite
-   SAP Cloud Integration (CPI)
-   Solace Advanced Event Mesh
-   AdvancedEventMesh Adapter
-   SMF (Solace Message Format)
-   HTTPS Adapter
-   Postman
-   SAP CPI Data Store
-   JSON

## 4. Integration Flow Details

### iFlow 1 -- Postman to Solace

**Integration Flow Name:** `IFLOW_POSTMAN_TO_SOLACE`

**Objective:** Receive employee data from Postman and publish it to the
Solace Queue.

**Flow Components:**

  -----------------------------------------------------------------------
  Component               Configuration           Purpose
  ----------------------- ----------------------- -----------------------
  HTTPS Sender Adapter    HTTP POST               Receives employee JSON
                                                  from Postman

  AdvancedEventMesh       Queue                   Publishes messages to
  Receiver                                        Solace
  -----------------------------------------------------------------------

**Processing Flow:**

1.  Postman sends an HTTP POST request containing employee JSON.
2.  The HTTPS Sender Adapter receives the incoming request.
3.  The message is passed to the AdvancedEventMesh Receiver Adapter.
4.  The receiver publishes the message to the Solace Queue.
5.  Solace stores the message until a consumer retrieves it.

**Solace Destination:** `Employee_Queue`

**Delivery Mode:** Guaranteed (Persistent)

### iFlow 2 -- Solace to SAP CPI Data Store

**Integration Flow Name:** `IFLOW_SOLACE_TO_DATASTORE`

**Objective:** Consume employee messages from Solace and store them in
the SAP CPI Data Store.

**Flow Components:**

  -----------------------------------------------------------------------
  Component               Configuration           Purpose
  ----------------------- ----------------------- -----------------------
  AdvancedEventMesh       Queue                   Consumes messages from
  Sender                                          Solace

  Data Store Operations   Write                   Saves employee JSON in
                                                  CPI Data Store
  -----------------------------------------------------------------------

**Processing Flow:**

1.  The AdvancedEventMesh Sender Adapter connects to the Solace Queue.
2.  It consumes available employee messages.
3.  The received message is passed to Data Store Operations.
4.  The Write operation saves the original JSON payload.
5.  After successful processing, the message is acknowledged to Solace.

**Data Store Configuration:**

  Property            Value
  ------------------- ----------------------------
  Operation           Write
  Data Store Name     EMPLOYEE_DATASTORE
  Visibility          Global
  Entry ID            Dynamic message identifier
  Expiration Period   30 Days

## 5. Solace Configuration

The following Solace resources were configured:

  Property               Value
  ---------------------- ----------------
  Event Broker Service   SAP-CPI-SOLACE
  Message VPN            sap-cpi-solace
  Queue Name             Employee_Queue
  Protocol               SMF
  Secure Connection      TLS
  Delivery Mode          Guaranteed

### Security Configuration

Solace credentials were maintained in SAP CPI Security Material.

  ------------------------------------------------------------------------------------
  Artifact                Name                                 Purpose
  ----------------------- ------------------------------------ -----------------------
  User Credentials        SOLACE_CREDENTIALS                   Stores Solace username
                                                               and password

  Secure Parameter        SolaceMessaging_AEMBroker_Password   Secure password
                                                               parameter for the
                                                               Advanced Event Mesh
                                                               adapter
  ------------------------------------------------------------------------------------

Actual passwords and sensitive connection information should never be
committed to GitHub.

## 6. Sample Employee JSON Payload

The following JSON payload was used for testing through Postman.

``` json
{
    "EmployeeID": 101,
    "FirstName": "Sumedh",
    "LastName": "Mhatre",
    "Department": "IT",
    "Salary": 45000
}
```

## 7. Testing with Postman

### Request Configuration

  Property        Value
  --------------- -------------------------------------
  Method          POST
  URL             Deployed SAP CPI HTTPS endpoint
  Authorization   No Auth (as configured for testing)
  Content-Type    application/json
  Body            Raw JSON

### Testing Procedure

1.  Deploy `IFLOW_POSTMAN_TO_SOLACE`.
2.  Copy its HTTPS endpoint.
3.  Open Postman.
4.  Create a POST request.
5.  Enter the deployed CPI endpoint.
6.  Select Body → Raw → JSON.
7.  Enter the employee JSON payload.
8.  Click Send.
9.  Verify the HTTP response.
10. Open Solace Broker Manager and inspect `Employee_Queue`.

### Expected Result

-   Postman successfully sends employee data.
-   SAP CPI receives the request.
-   The AdvancedEventMesh Receiver publishes the message.
-   Solace successfully stores the message in `Employee_Queue`.

## 8. Message Consumption and Verification

After deploying `IFLOW_SOLACE_TO_DATASTORE`, the second iFlow consumes
the queued message.

  Verification                Expected Result
  --------------------------- -----------------
  iFlow 1 Deployment          Successful
  Postman Request             HTTP 200 OK
  Solace Message Publishing   Successful
  Queue Message Consumption   Successful
  iFlow 2 Processing          Completed
  CPI Data Store Write        Successful
  Employee JSON Storage       Verified

## 9. Key Concepts Demonstrated

-   Asynchronous messaging using Solace Advanced Event Mesh.
-   Communication between independent SAP CPI iFlows.
-   Publishing messages to Solace Queues.
-   Consuming messages from Solace Queues.
-   Guaranteed messaging and persistent delivery.
-   Secure broker connectivity using TLS.
-   Credential management using SAP CPI Security Material.
-   Secure Parameter configuration.
-   Message acknowledgement after successful processing.
-   SAP CPI Data Store operations.
-   Testing integrations using Postman.

## 10. Advantages of This Architecture

-   **Loose Coupling:** The publishing and consuming iFlows operate
    independently.
-   **Asynchronous Processing:** The publisher does not need to wait for
    the consumer to finish processing.
-   **Reliable Messaging:** Persistent delivery helps retain messages
    until consumption.
-   **Scalability:** Producers and consumers can be developed and scaled
    independently.
-   **Message Buffering:** Solace Queue temporarily holds messages when
    the consumer is unavailable.
-   **Reusability:** The same messaging architecture can be reused for
    different integration scenarios.

## 11. Project Structure

``` text
SAP-CPI-Solace-Integration/
│
├── Advanced-Event-Mesh-SMF/
│   ├── IFLOW_POSTMAN_TO_SOLACE/
│   ├── IFLOW_SOLACE_TO_DATASTORE/
│   ├── Screenshots/
│   │   ├── Solace-Broker/
│   │   ├── Queue-Configuration/
│   │   ├── IFlow-1/
│   │   ├── IFlow-2/
│   │   └── Postman-Testing/
│   └── README.md
│
└── AMQP/
    └── README.md
```

## 12. Conclusion

This project demonstrates how SAP Cloud Integration can communicate with
Solace Advanced Event Mesh using the SMF protocol.

Two independent SAP CPI iFlows were implemented:

-   The first iFlow receives employee data from Postman through HTTPS
    and publishes it to a Solace Queue.
-   The second iFlow consumes the message from Solace and stores the
    employee data in SAP CPI Data Store.

The end-to-end integration was deployed and tested, demonstrating
asynchronous message exchange between SAP CPI and Solace Advanced Event
Mesh.

------------------------------------------------------------------------

**Project:** SAP CPI -- Solace Advanced Event Mesh Integration\
**Messaging Protocol:** SMF (Solace Message Format)\
**Platform:** SAP Integration Suite -- Cloud Integration
