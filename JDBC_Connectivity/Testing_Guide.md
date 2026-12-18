# Testing Guide --- SAP CPI JDBC Connectivity

## Setup

Use Postman with the authentication configured for the deployed HTTPS
sender. Define `{{baseUrl}}` as the tenant endpoint prefix, including
any required `/http` prefix, without a trailing slash. Copy the actual
deployed endpoint from SAP CPI monitoring.

For POST and PUT use `Content-Type: application/json`. GET and DELETE
require no request body.

## Test sequence

  Step   Method   URL suffix                        Expected outcome
  ------ -------- --------------------------------- --------------------------
  1      GET      /jdbc/employees                   Employee records
  2      POST     /jdbc/employees                   insert_count = 1
  3      PUT      /jdbc/employees                   update_count = 1
  4      GET      /jdbc/employees                   Updated employee visible
  5      DELETE   /jdbc/employees?employee_id=105   delete_count = 1
  6      GET      /jdbc/employees                   Test employee absent

Use employee ID 105 only if it is unused and reserved for testing.
Otherwise substitute a safe test ID consistently. Do not modify existing
business records.

### POST request body

``` json
{"employee_id":105,"employee_name":"Karan","department":"IT","salary":60000}
```

### PUT request body

``` json
{"employee_id":105,"employee_name":"Karan Sharma","department":"Finance","salary":75000}
```

### DELETE request

``` text
DELETE {{baseUrl}}/jdbc/employees?employee_id=105
```

## Recorded validation

  Operation       Reported result
  --------------- ----------------------------
  Deployment      Successful
  GET             Successful
  POST            Successful
  PUT             Successful
  DELETE          Successful
  Default route   Configured; not yet tested

The four CRUD outcomes were confirmed by the developer. Exact HTTP
status codes, raw response captures and additional GET verification
results were not supplied for this consolidated test. Expected counts
above are acceptance criteria, not archived response evidence.

## Additional tests to perform

-   PATCH: expect HTTP 405 if the sender passes the request to the
    Router.
-   Duplicate employee ID: verify safe error handling.
-   Missing or invalid employee ID: verify rejection without unintended
    database changes.
-   Nonexistent ID: verify zero affected rows or a deliberately mapped
    not-found response.
-   Invalid JSON and missing required fields: verify validation
    behavior.
-   Database connectivity failure: verify safe error handling and
    monitoring.

These negative tests are recommendations, not confirmed results.

## Troubleshooting

Check the deployed endpoint and authentication for access failures.
Inspect the Router method header if routing fails. For DELETE, verify
Allowed Headers and the extracted employee ID. For JDBC errors, inspect
the data source alias, connection settings, XML request and message
processing log. Avoid logging sensitive payloads in production.
