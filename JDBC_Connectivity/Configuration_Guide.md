# Configuration Guide --- SAP CPI JDBC Connectivity

## Prerequisites

-   SAP Cloud Integration tenant with deployment permissions.
-   Existing Supabase PostgreSQL database and employee table.
-   Compatible PostgreSQL JDBC driver and configured JDBC data source.
-   Postman and authorized HTTPS sender credentials.

## Database connection

Use the existing schema `sap_cpi_jdbc` and table `employees`. Do not
recreate or drop them.

Configure the JDBC data source with alias `SUPABASE_JDBC`. Use the
Supabase session pooler connection details as a matching set.

``` text
jdbc:postgresql://<pooler-host>:5432/postgres?sslmode=require
```

Use the pooler username and database password in the appropriate
protected configuration. The URL above is a placeholder; it is not a
live endpoint. For production, review certificate verification and the
applicable TLS settings.

## HTTPS sender

  Setting           Value
  ----------------- ------------------------------------------
  iFlow             JDBC_EMPLOYEE_CRUD
  Address           /jdbc/employees
  Authentication    Existing authorized sender configuration
  Allowed Headers   employee_id

Preserve any other required allowed headers. The DELETE query parameter
was successfully accessed as `employee_id` in this implementation.

## JDBC receiver

Use the existing data source in each CRUD branch.

  Setting                  Configured value
  ------------------------ ------------------
  JDBC Data Source Alias   SUPABASE_JDBC
  Connection timeout       30 seconds
  Query/response timeout   60 seconds
  Maximum records          1000
  Batch mode               Disabled

These are the settings recorded during implementation; field labels and
availability can vary by adapter version. Use the XML SQL request format
supported by the receiver. The exact Processing-tab selections were not
independently captured.

## Router

Use non-XML expression conditions:

  Route    Condition
  -------- ----------------------------------------
  GET      `${header.CamelHttpMethod} = 'GET'`
  POST     `${header.CamelHttpMethod} = 'POST'`
  PUT      `${header.CamelHttpMethod} = 'PUT'`
  DELETE   `${header.CamelHttpMethod} = 'DELETE'`

Configure a separate default route. Set `CamelHttpResponseCode` to `405`
and `Content-Type` to `application/json` in its Content Modifier.

## Deployment

Save, validate and deploy the iFlow. Confirm Started status in Manage
Integration Content and copy the deployed endpoint for testing. Never
commit credentials, private URLs or unreviewed exported artifacts.
