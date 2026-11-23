# Actual completion record — Image Studio

Prepared 23 November 2026. Version 1.0.0. Local implementation complete; owner acceptance pending.

Implemented Java/Spring Boot backend and browser frontend. Source is in this `app` directory; built executable is `target/image-studio-1.0.0.jar`. Local URL: http://127.0.0.1:8086.

Three JUnit tests passed, zero errors/failures in the recorded Maven build. Tests cover mixed valid/corrupt batch; output-name conflict skip; 400x200 to 100x50; JPEG white background; serial/concurrent PNG equivalence; orientation coordinate mapping. Browser walkthrough uploaded the synthetic sample and corrupt file and showed 1 completed, 1 failed, 100x50 output and download. The observed batch elapsed time was 191 ms; this is a single small sample, not a general throughput claim.

Verified environment: macOS, Oracle JDK 25.0.1, Maven 3.9.9, Spring Boot 4.1.3. Bytecode targets Java 21; other OS/JDK combinations have not been verified. Runtime data is local. No GitHub repository, hosted deployment, CI run or owner acceptance is claimed. Browser demo was performed by the assistant; the owner should independently try the workflow and confirm acceptance. README records setup, operation and current limits.
