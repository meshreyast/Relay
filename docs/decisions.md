When app connects, the PostgreSQL driver sends Java's default time zone along with the login.

Running the JVM in UTC to avoid bugs because of mismatched clocks.


Error should always be consistent. A type has been defined in the ErrorDetails class which represents the error shape.

Defined AppSettings files and declared all secrets in .env and application.properties with relay prefix to bind them.

Defined custom exceptions with custom status and error shape for each exception. Declared a globalException handler for all custom exceptions and fallback handler. All done according to instruction provided in API_CONTRACT.md.

CSRF is disabled because authentication uses an explicitly supplied
Authorization: Bearer header, not automatically attached cookies.
The application is stateless and does not use cookie-based sessions.

When mock_world's refund endpoint is fired I get an error with message - Refund of $5000 exceeds order total $89.0"

For /orders/{order_id} I get the order details which says status as pending.

For /shipments with an order Id I get {
"shipment_id": "shp_7a8410cab4",
"order_id": "ord_2001",
"status": "created"
}

What does the mock world's ledger show for the second email? What if the key had been different?

The ledger has the requests sent and they have a property called replayed. For the second one it is true. Meaning the mock world recognised the key, returned the saved response and did not send again.

With a different key (demo-2), replayed was false: the mock world treated it as a new request and sent the same email again. With no key, replayed was also false, because there was nothing to match it against. So only a repeated key prevents a duplicate.

What does the mock world forget when it restarts? What does that mean for your later drills?

It keeps everything in memory, so a restart clears the ledger, the saved idempotency keys and their responses, any order changes (a refunded order goes back to its starting status) and the failure settings.

For the drills: restart only Relay, never the mock world, in the middle of a drill. If the mock world restarts too, it no longer recognises a repeated key, so a retry sends the email again. The ledger is also empty, so the evidence of the first send is gone and the duplicate would not show.
