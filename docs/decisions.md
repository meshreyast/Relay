When app connects, the PostgreSQL driver sends Java's default time zone along with the login.

Running the JVM in UTC to avoid bugs because of mismatched clocks.
