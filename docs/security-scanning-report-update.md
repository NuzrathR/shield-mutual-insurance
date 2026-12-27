# Report Update: Automated Container Security Scanning

## CI/CD security enhancement

The Shield Mutual Insurance GitHub Actions workflow includes Aqua Security Trivy container-image vulnerability scanning while preserving the existing five-service Maven test and Amazon ECR publishing pipeline. SonarCloud is not part of this setup; no SonarCloud account, project keys, or token are required.

### Trivy container-image scanning

For pull requests and main-branch publishing runs, Trivy scans each service's built Docker image for operating-system and application-library vulnerabilities rated HIGH or CRITICAL, ignoring vulnerabilities without an available fix. A JSON scan report is uploaded as a per-service GitHub Actions artifact and retained for 30 days. Findings are initially report-only so pre-existing base-image vulnerabilities do not unexpectedly interrupt the working ECR deployment pipeline; scanner execution errors still fail the job. The same image that passes the Trivy scan is subsequently tagged and pushed to ECR on `main`.

ECR scan-on-push remains enabled, providing a second image-scanning layer after publication. Pull requests do not receive AWS credentials and cannot push to ECR.

### Future hardening

After reviewing the initial Trivy reports and remediating fixable HIGH/CRITICAL findings, the workflow can be changed to fail builds when these vulnerabilities are detected (`exit-code: 1`). This staged approach adds visibility first without destabilizing the current deployment pipeline.
