## 1. Worker execution

- [x] 1.1 Implement the worker protocol and ordered agent boundaries with isolated telemetry tests.
- [x] 1.2 Add bounded waits, failure diagnostics and worker cleanup.

## 2. Compatibility suite

- [x] 2.1 Route scenarios through reusable workers and preserve isolated capture and focused execution.
- [x] 2.2 Check the launch count, timings and unchanged assertions on JDKs 25, 26 and 27.

## Local verification

The baseline on JDK 27 ran 56 fixture JVMs in 207.0 seconds.
Each standard run matched all 56 baseline scenario names, modes and sequence numbers with four fixture JVMs.
The times below measure the JUnit compatibility class and exclude reactor setup.

| JDK | Seconds | Passed | Optional evaluation skipped |
| --- | ---: | ---: | ---: |
| 25 | 58.25 | 21 | 1 |
| 26 | 59.30 | 21 | 1 |
| 27 | 56.93 | 21 | 1 |

The three export boundary tests passed on all three JDKs.
Focused JUnit probes on JDK 27 also checked worker shutdown, isolated comparison, optional evaluation, both offline captures and an intentional startup timeout.
