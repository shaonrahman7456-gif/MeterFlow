# MeterFlow Error Log
Record each observed error with date, environment, reproduction, root cause, fix and regression test.
Do not invent successful test results.
## Known setup checks
- If PostgreSQL connection fails, verify Docker is running and the `db` service is healthy.
- If port 8080 is occupied, stop the other process or set `PORT` to another port.
- If Maven cannot resolve dependencies, verify internet access and Java/Maven versions.
- If authentication fails, set `METERFLOW_ADMIN_PASSWORD` and restart the application.
