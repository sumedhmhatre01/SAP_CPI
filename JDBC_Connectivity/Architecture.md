# Architecture --- SAP CPI JDBC Connectivity

## Overview

`JDBC_EMPLOYEE_CRUD` exposes one HTTPS endpoint, `/jdbc/employees`, for
employee CRUD operations against Supabase PostgreSQL.

## Logical architecture

``` mermaid
flowchart LR
    A[Postman] -->|HTTPS| B[Start]
    B --> R{HTTP method}
    R -->|GET| G[Prepare_GET_Request]
    R -->|POST| J[JSON to XML]
    J --> P[Prepare_INSERT_Request]
    R -->|PUT| K[JSON to XML]
    K --> U[Prepare_UPDATE_Request]
    R -->|DELETE| D[Prepare_DELETE_Request]
    R -->|Default| F[Unsupported_HTTP_Method]
    G --> Q1[Request Reply]
    P --> Q2[Request Reply]
    U --> Q3[Request Reply]
    D --> Q4[Request Reply]
    Q1 -. JDBC .-> DB[(Supabase PostgreSQL)]
    Q2 -. JDBC .-> DB
    Q3 -. JDBC .-> DB
    Q4 -. JDBC .-> DB
    Q1 --> E[End]
    Q2 --> E
    Q3 --> E
    Q4 --> E
    F --> E
```

The diagram is a logical reconstruction, not an original SAP CPI
screenshot. Each Request Reply invokes a JDBC receiver and continues
after receiving the database response. The default branch does not
invoke JDBC.

## Component responsibilities

  -----------------------------------------------------------------------
  Component                           Responsibility
  ----------------------------------- -----------------------------------
  HTTPS Sender                        Receives authenticated HTTP
                                      requests

  Router                              Selects a branch using
                                      CamelHttpMethod

  JSON to XML Converter               Converts POST and PUT payloads

  Content Modifier                    Extracts values and builds XML SQL
                                      requests

  Request Reply                       Invokes the receiver synchronously

  JDBC Receiver                       Executes database operations using
                                      the configured data source

  PostgreSQL                          Stores employee records
  -----------------------------------------------------------------------

## Data model

Schema: `sap_cpi_jdbc`; table: `employees`.

  Column          Type
  --------------- ---------------------
  employee_id     INTEGER PRIMARY KEY
  employee_name   VARCHAR(100)
  department      VARCHAR(100)
  salary          NUMERIC(10,2)

## Response and security boundaries

Database responses return through the integration process to the HTTP
client. The default route is configured for HTTP 405, but its runtime
behavior has not been confirmed. Authentication and database credentials
must remain outside public source control. Input validation, XML
escaping and least-privilege database access should be reviewed before
production use.
