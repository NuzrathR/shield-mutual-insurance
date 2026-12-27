# Report Update: Automated Code Quality and Container Security Scanning

## CI/CD security enhancements

The Shield Mutual Insurance CI/CD workflow was extended to include SonarCloud static code analysis and Aqua Security Trivy container-image vulnerability scanning while preserving the existing five-service Maven test and Amazon ECR publishing pipeline.

### SonarCloud static analysis

SonarCloud analysis is configured as an optional matrix job covering policy, claim, image, damage-assessment, and notification services. Each service is analyzed as its own SonarCloud project so results and quality metrics remain attributable to the responsible group member. The job runs after Maven tests and supports trusted same-repository pull requests. SonarCloud requires five projects bound to the GitHub repository, the organization key, five project keys, and a `SONAR_TOKEN` stored as a GitHub Actions secret. Until these values are configured and `SONAR_ENABLED=true` is set, the job is skipped; no token or project identifier is committed to source control. When enabled, a failed analysis/configuration prevents ECR publishing for that workflow run.

### Trivy container-image scanning

For pull requests and main-branch publishing runs, Trivy scans each service's built Docker image for operating-system and application-library vulnerabilities rated HIGH or CRITICAL, ignoring vulnerabilities without an available fix. A JSON scan report is uploaded as a per-service GitHub Actions artifact and retained for 30 days. Scan findings are initially report-only so pre-existing base-image vulnerabilities do not unexpectedly interrupt the already-working ECR deployment pipeline; a scanner execution failure still fails the job. The image that passes the scan step is the same local image subsequently tagged and pushed to ECR on `main`.

ECR scan-on-push remains enabled, providing a second image-scanning layer after publication. Pull requests do not receive AWS credentials and cannot push to ECR.

### Future hardening

After reviewing the initial Trivy reports and remediating fixable HIGH/CRITICAL findings, the workflow can be changed to fail the build when these vulnerabilities are detected (`exit-code: 1`). SonarCloud quality-gate enforcement can also be enabled after the team reviews and agrees on quality-gate thresholds. This staged approach adds visibility first without destabilizing the current deployment pipeline.
