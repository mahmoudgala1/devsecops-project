# Vulnerable App: DevSecOps Pipeline Demo

A small Java application that is **intentionally insecure**. It exists to test and demonstrate a DevSecOps CI/CD pipeline with **Jenkins**, **SonarQube** (SAST), and **OWASP Dependency-Check** (SCA).

> **WARNING:** This code contains real security flaws on purpose.
> Never deploy it, expose it to a network, or copy these patterns into real projects. Run it only in an isolated lab environment.

---

## Project structure

```
vulnerable-app/
├── pom.xml
├── README.md
└── src/
    ├── main/java/com/example/vulnapp/VulnerableApp.java
    └── test/java/com/example/vulnapp/VulnerableAppTest.java
```

## Tech stack

| Component | Version |
|---|---|
| Java | 17 |
| Build tool | Maven 3.8+ |
| Tests | JUnit 5.10 |
| Coverage | JaCoCo 0.8.12 |
| Database | H2 (in-memory) |
| SAST | SonarQube (Community Edition or later) |
| SCA | OWASP Dependency-Check 9.2.0 |

---

## Intentional vulnerabilities

### Code issues (found by SonarQube)

| # | Vulnerability | Method / location | CWE |
|---|---|---|---|
| 1 | Hardcoded credentials, API key, and encryption key | constants at the top of the class | CWE-798 |
| 2 | SQL injection and authentication bypass | `findUser`, `login` | CWE-89 |
| 3 | Resource leaks (unclosed `Statement`, `ResultSet`, `Reader`) | `findUser`, `login`, `readFile` | CWE-404 |
| 4 | OS command injection | `runCommand` | CWE-78 |
| 5 | Path traversal | `readFile` | CWE-22 |
| 6 | Weak hash algorithm (MD5, no salt) | `md5Hash` | CWE-328 |
| 7 | Weak cipher mode (AES/ECB) with hardcoded key | `encrypt`, `decrypt` | CWE-327 |
| 8 | Insecure random number generator | `generateToken` | CWE-330 |
| 9 | Insecure deserialization | `deserialize` | CWE-502 |
| 10 | XML external entity injection (XXE) | `parseXml` | CWE-611 |
| 11 | Sensitive data written to logs | `logLogin` | CWE-532 |
| 12 | Empty catch block | `safeParseInt` | CWE-390 |
| 13 | Null pointer dereference | `getRoleLabel` | CWE-476 |

### Vulnerable dependencies (found by OWASP Dependency-Check)

| Dependency | Version | Known issue |
|---|---|---|
| `log4j-core` | 2.14.1 | Log4Shell (CVE-2021-44228) |
| `commons-collections` | 3.2.1 | Deserialization gadget (CVE-2015-7501) |

---

## Prerequisites

- JDK 17
- Maven 3.8+
- A running SonarQube server (see below)
- Jenkins with the **SonarQube Scanner**, **Pipeline**, and **Git** plugins
- A **Linux** build agent (the command-injection tests use `sh`)

---

## Run locally

### Build and test

```bash
mvn clean verify
```

This compiles the code, runs the unit tests, and generates the coverage report at `target/site/jacoco/jacoco.xml`.

### Run the demo app

```bash
mvn package -DskipTests
java -jar target/vulnerable-app-1.0.0.jar
```

---

## Scan with SonarQube

### 1. Start SonarQube (Docker)

```bash
docker run -d --name sonarqube -p 9000:9000 sonarqube:community
```

Open `http://localhost:9000` and log in with `admin` / `admin`. You'll be asked to change the password.

### 2. Create a token

Go to **My Account → Security → Generate Token** and copy the token.

### 3. Run the analysis

```bash
mvn clean verify sonar:sonar \
  -Dsonar.host.url=http://localhost:9000 \
  -Dsonar.token=<YOUR_TOKEN>
```

Open the **vulnerable-app** project in SonarQube to see the findings and coverage.

---

## Scan dependencies (SCA)

```bash
mvn org.owasp:dependency-check-maven:check
```

Reports are written to `target/dependency-check-report.html` and `.json`.

- The first run downloads the NVD database and can take a long time.
- To speed it up, get a free NVD API key and pass `-Dnvd.api.key=<KEY>`.
- The build fails if any dependency has a CVSS score of 9 or higher (set in `pom.xml`).

---

## Jenkins pipeline

### Jenkins setup checklist

1. Install the plugins: SonarQube Scanner, Pipeline, Git.
2. Add the SonarQube token as a **Secret text** credential with ID `sonar-token`.
3. Under **Manage Jenkins → System → SonarQube servers**, add a server named `SonarQube` that uses that credential.
4. Under **Manage Jenkins → Tools**, configure **JDK 17** (name `jdk17`) and **Maven** (name `maven3`).
5. In SonarQube, add a webhook to `http://<jenkins-host>:8080/sonarqube-webhook/` (the trailing slash matters).

### Jenkinsfile

Save this as `Jenkinsfile` in the repo root:

```groovy
pipeline {
    agent any

    tools {
        jdk 'jdk17'
        maven 'maven3'
    }

    stages {
        stage('Checkout') {
            steps { checkout scm }
        }

        stage('Build & Test') {
            steps { sh 'mvn clean verify' }
            post {
                always { junit 'target/surefire-reports/*.xml' }
            }
        }

        stage('SonarQube Analysis (SAST)') {
            steps {
                withSonarQubeEnv('SonarQube') {
                    sh 'mvn sonar:sonar'
                }
            }
        }

        stage('Quality Gate') {
            steps {
                timeout(time: 5, unit: 'MINUTES') {
                    waitForQualityGate abortPipeline: true
                }
            }
        }

        stage('Dependency Scan (SCA)') {
            steps { sh 'mvn org.owasp:dependency-check-maven:check' }
            post {
                always {
                    archiveArtifacts artifacts: 'target/dependency-check-report.*', allowEmptyArchive: true
                }
            }
        }
    }

    post {
        always { cleanWs() }
    }
}
```

### Create the job

1. **New Item → Pipeline**
2. **Pipeline script from SCM** → Git → your repo URL
3. Script Path: `Jenkinsfile`
4. **Build Now**

---

## Expected results

| Stage | Expected outcome |
|---|---|
| Build & Test | Passes (all tests are green) |
| SonarQube Analysis | Completes, with multiple vulnerabilities, security hotspots, and bugs reported |
| Quality Gate | **Fails** and aborts the pipeline, because the code has security issues |
| Dependency Scan | Reports critical CVEs for Log4j and commons-collections |

A failing Quality Gate is the goal here. It proves the pipeline blocks insecure code before it reaches deployment.

To see the later stages run, temporarily set `abortPipeline: false` in the Quality Gate stage.

---

## Troubleshooting

| Problem | Fix |
|---|---|
| SonarQube container exits on Linux | Run `sudo sysctl -w vm.max_map_count=524288` |
| `waitForQualityGate` hangs | The SonarQube webhook to Jenkins is missing or unreachable |
| 401 Unauthorized from Sonar | Token is wrong or expired, or the credential ID doesn't match |
| Coverage shows 0% | Run `mvn verify` (not just `compile`) so the JaCoCo report is generated before the scan |
| Command-injection tests fail | The agent is Windows; the tests need `sh` (Linux/macOS) |
| Dependency-Check is very slow or fails to update | Use an NVD API key and cache `~/.m2/repository/org/owasp` between builds |

---

## Disclaimer

This project is for education and pipeline testing only. The authors accept no responsibility for any misuse of the code.
