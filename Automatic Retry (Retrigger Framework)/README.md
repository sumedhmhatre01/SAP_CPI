# SAP CPI Automatic Retry Framework

A timer-driven automatic retry and retrigger framework built using SAP Integration Suite – Cloud Integration (SAP CPI). It captures failed messages, preserves original payloads, schedules retry attempts and maintains processing status and retry history.

## Architecture

```mermaid
flowchart TD
    A[Postman / Sender] --> B[IFLOW_MAIN]
    B --> C[IFLOW_PROCESSOR]
    C --> D[IFLOW_MOCK_RECEIVER]
    B -->|Failure| E[Exception Subprocess]
    E --> F[(RETRY_PAYLOAD)]
    E --> G[(RETRY_METADATA)]
    H[Timer] --> I[IFLOW_RETRY]
    G --> I
    F --> I
    I -->|ProcessDirect| C
    I -->|Update status and history| G
```

## Integration Flows

| Integration flow | Responsibility |
|---|---|
| `IFLOW_MAIN` | Receives incoming messages, generates a correlation ID, invokes processing and captures failures. |
| `IFLOW_PROCESSOR` | Provides reusable processing logic and invokes the HTTP receiver. |
| `IFLOW_RETRY` | Selects stored metadata, checks eligibility, retrieves payloads, invokes processing and updates retry status. |
| `IFLOW_MOCK_RECEIVER` | Simulates successful responses and HTTP failure scenarios for testing. |

## Folder Structure

```text
sap-cpi-automatic-retry-framework/
├── IFLOW_MAIN/
│   ├── Generate_Message_ID.groovy
│   ├── Capture_Error_Details.groovy
│   └── Build_Retry_Metadata.groovy
├── IFLOW_PROCESSOR/
│   └── Prepare_Receiver_Request.groovy
├── IFLOW_RETRY/
│   ├── Check_Retry_Eligibility.groovy
│   ├── Mark_Retry_In_Progress.groovy
│   ├── Preserve_Retry_Metadata.groovy
│   ├── Prepare_Retry_Request.groovy
│   ├── Mark_Retry_Success.groovy
│   └── Handle_Retry_Failure.groovy
├── IFLOW_MOCK_RECEIVER/
│   └── Mock_Receiver_Response.groovy
└── README.md
```

## Groovy Scripts

| Script | Responsibility |
|---|---|
| Generate_Message_ID | Generates a unique message ID and preserves the original payload. |
| Capture_Error_Details | Captures exception details and HTTP status where available. |
| Build_Retry_Metadata | Creates XML metadata and schedules the initial retry. |
| Prepare_Receiver_Request | Prepares receiver headers and correlation information. |
| Check_Retry_Eligibility | Checks status, retry count and scheduled retry time. |
| Mark_Retry_In_Progress | Increments the retry counter and updates processing status. |
| Preserve_Retry_Metadata | Preserves metadata before retrieving the original payload. |
| Prepare_Retry_Request | Restores correlation headers and prepares the retry request. |
| Mark_Retry_Success | Records successful processing and clears the next retry time. |
| Handle_Retry_Failure | Records failures, calculates the next retry time and handles exhausted attempts. |
| Mock_Receiver_Response | Simulates receiver responses for testing. |

## Retry Policy

| Event | Delay / action |
|---|---|
| Initial retryable failure | First retry after 5 minutes |
| First retry failure | Second retry after 15 minutes |
| Second retry failure | Third retry after 30 minutes |
| Third retry failure | Mark as DEAD |
| Successful retry | Mark as SUCCESS |
| Non-retryable failure | Mark as DEAD |

Maximum retry attempts: **3**, excluding initial processing. The timer checks every minute during testing; a five-minute polling interval is recommended for normal operation. Actual execution occurs on an eligible timer run, not necessarily at the exact scheduled timestamp.

## Data Store Configuration

| Data store | Content | Visibility | Entry ID |
|---|---|---|---|
| RETRY_PAYLOAD | Original message payload | Global | MessageID |
| RETRY_METADATA | XML retry metadata | Global | MessageID |

Metadata writes use overwrite mode. Select and Get operations retain entries by disabling Delete on Completion. The configured retention period is 30 days.

Metadata includes message ID, retry count, maximum attempts, status, retryability, error details, creation and update timestamps, next retry time and retry history.

## Processing Statuses

- **PENDING:** Waiting for an eligible retry.
- **IN_PROGRESS:** Retry attempt started.
- **SUCCESS:** Retry completed successfully.
- **DEAD:** Non-retryable failure or retry attempts exhausted.

## SAP CPI Components

HTTPS Sender, HTTP Receiver, ProcessDirect, Timer Start Event, Content Modifier, Groovy Script, Data Store Write / Select / Get, General Splitter, Router, Request Reply and Exception Subprocess.

The shared ProcessDirect address is `/retry/processor`. The main and mock HTTPS paths are `/retry/main` and `/mock/employee` respectively. Configure authentication and receiver addresses for your own tenant; never commit credentials or service keys.

## Testing and Verification

| Scenario | Expected result | Verification |
|---|---|---|
| Initial HTTP 500 | PENDING; first retry scheduled after 5 minutes | Verified |
| Successful first retry | SUCCESS; retry count 1 | Verified |
| First retry returns HTTP 500 | PENDING; next retry after 15 minutes | Verified |
| Second retry returns HTTP 500 | PENDING; next retry after 30 minutes | Verified |
| Third retry returns HTTP 500 | DEAD; no next retry | Pending verification |
| HTTP 400 | DEAD; no retry | Pending verification |
| HTTP 503 / timeout | Retry according to error classification | Pending verification |

Use dummy data and the `X-Test-Scenario` header to simulate receiver behavior. The retry preparation script currently uses a configurable-in-code test scenario; remove test-specific behavior before real integration use.

## Monitoring

Use Message Processing monitoring to inspect iFlow executions and Manage Data Stores to inspect stored metadata and payloads. A completed message processing log does not necessarily mean business processing succeeded: verify the metadata status and retry history.

## Limitations and Production Considerations

- The IN_PROGRESS status update is not an atomic lock. Concurrent execution and abandoned-record recovery require additional safeguards.
- Stable correlation IDs support tracing, but receiver-side idempotency is required to prevent duplicate business effects.
- Selecting a limited batch of retained metadata can cause pending records to be missed if terminal records accumulate. Define an archival and cleanup strategy.
- Validate exception classification, failure handling scope, retention, security and monitoring before production deployment.
- Avoid retaining sensitive payloads and full stack traces unnecessarily.
- This repository structure uses normalized script names; retain the latest deployed script contents when organizing the files.
