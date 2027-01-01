When app connects, the PostgreSQL driver sends Java's default time zone along with the login.

Running the JVM in UTC to avoid bugs because of mismatched clocks.


Error should always be consistent. A type has been defined in the ErrorDetails class which represents the error shape.

Defined AppSettings files and declared all secrets in .env and application.properties with relay prefix to bind them.

Defined custom exceptions with custom status and error shape for each exception. Declared a globalException handler for all custom exceptions and fallback handler. All done according to instruction provided in API_CONTRACT.md.

CSRF is disabled because authentication uses an explicitly supplied
Authorization: Bearer header, not automatically attached cookies.
The application is stateless and does not use cookie-based sessions.

When mock_world's refund endpoint is fired I get and error with message - Refund of $5000 exceeds order total $89.0"

For /orders/{order_id} I get the order details which says status as pending.

For /shipments with an order Id I get {
"shipment_id": "shp_7a8410cab4",
"order_id": "ord_2001",
"status": "created"
}

What does the mock world's ledger show for the second email? What if the key had been different?

The ledger has the requests sent and they have a property called replayed. For the second one it is true. Meaning the idempotency key is repeated and the email is a duplicate.

What does the mock world forget when it restarts? What does that mean for your later drills?

The mock world forgets that the previously stored email requests.