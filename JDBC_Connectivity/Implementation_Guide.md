# Implementation Guide --- SAP CPI JDBC Connectivity

## Build the integration process

1.  Create `JDBC_EMPLOYEE_CRUD` with HTTPS sender address
    `/jdbc/employees`.
2.  Connect Start to a Router named `Route_HTTP_Method`.
3.  Configure GET, POST, PUT and DELETE conditions using
    `CamelHttpMethod`, plus a default route.
4.  Add the processing steps described below.
5.  Connect each CRUD Content Modifier to Request Reply and its JDBC
    receiver using `SUPABASE_JDBC`.
6.  Complete the process with End events or the appropriate valid
    process termination.
7.  Add `employee_id` to Allowed Headers, save and deploy.

## GET

Content Modifier `Prepare_GET_Request`: set Message Body type to
Constant.

``` xml
<root>
  <SelectEmployees>
    <dbTableName action="SELECT">
      <table>sap_cpi_jdbc.employees</table>
      <access>
        <employee_id/>
        <employee_name/>
        <department/>
        <salary/>
      </access>
    </dbTableName>
  </SelectEmployees>
</root>
```

## POST and PUT

Add a JSON to XML Converter before the respective Content Modifier. The
converted XML must have the `root` element used by the following XPath
expressions.

  Exchange property   Source type   Source value
  ------------------- ------------- ---------------------
  EmployeeID          XPath         /root/employee_id
  EmployeeName        XPath         /root/employee_name
  Department          XPath         /root/department
  Salary              XPath         /root/salary

For POST, use `Prepare_INSERT_Request`, with Message Body type
Expression.

``` xml
<root>
  <InsertEmployee>
    <dbTableName action="INSERT">
      <table>sap_cpi_jdbc.employees</table>
      <access>
        <employee_id>${property.EmployeeID}</employee_id>
        <employee_name>${property.EmployeeName}</employee_name>
        <department>${property.Department}</department>
        <salary>${property.Salary}</salary>
      </access>
    </dbTableName>
  </InsertEmployee>
</root>
```

For PUT, use `Prepare_UPDATE_Request`, with Message Body type
Expression.

``` xml
<root>
  <UpdateEmployee>
    <dbTableName action="UPDATE">
      <table>sap_cpi_jdbc.employees</table>
      <access>
        <employee_name>${property.EmployeeName}</employee_name>
        <department>${property.Department}</department>
        <salary>${property.Salary}</salary>
      </access>
      <key1>
        <employee_id>${property.EmployeeID}</employee_id>
      </key1>
    </dbTableName>
  </UpdateEmployee>
</root>
```

## DELETE

Use `Prepare_DELETE_Request`. Create exchange property `EmployeeID` with
source type Expression and value `${header.employee_id}`. Set Message
Body type to Expression.

``` xml
<root>
  <DeleteEmployee>
    <dbTableName action="DELETE">
      <table>sap_cpi_jdbc.employees</table>
      <key1>
        <employee_id>${property.EmployeeID}</employee_id>
      </key1>
    </dbTableName>
  </DeleteEmployee>
</root>
```

## Default route

Use `Unsupported_HTTP_Method` Content Modifier. Create headers
`CamelHttpResponseCode` (Constant: 405) and `Content-Type` (Constant:
application/json). Set the body to Constant:

``` json
{"error":"Unsupported HTTP method","status":405}
```

Do not connect this branch to JDBC. Runtime verification of this
response remains pending.

## Production considerations

The XML templates document the learning implementation. Validate
mandatory fields and numeric IDs, reject missing update/delete keys, and
safely XML-escape incoming text before interpolation. Review
authorization, error handling and database permissions before production
deployment.
