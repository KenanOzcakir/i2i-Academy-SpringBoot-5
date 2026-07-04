# Spring Boot on a Google Cloud VM

A small, beginner-friendly Java project where I build a minimal Spring Boot
REST service with Maven, run it locally, and then deploy the same app to a
Google Cloud e2-micro VM. The goal is to go through a complete, realistic
workflow: build once on my machine, ship a single `.jar` file to the cloud,
and reach it from a browser.

![Java](https://img.shields.io/badge/Java-17-red)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1.0-brightgreen)
![Maven](https://img.shields.io/badge/Maven-3.9-blue)
![GCP](https://img.shields.io/badge/Google%20Cloud-e2--micro-yellow)

## Overview

This project shows a complete, minimal deployment workflow:

1. Generate a Spring Boot project (Maven, `spring-boot-starter-webmvc`, jar packaging).
2. Write a REST controller with two GET endpoints.
3. Build and test the app locally (`mvn clean package`, `java -jar`).
4. Copy only the finished jar to the VM with `gcloud compute scp`.
5. Run it on the VM with a small heap and keep it alive with `nohup`.
6. Open firewall port 8080 and test from a real browser.

## The Setup

| Property | Value |
|---|---|
| Java (build target) | 17 |
| Spring Boot | 4.1.0 |
| Maven | 3.9.16 |
| VM | GCP e2-micro (2 shared vCPU, 1 GB RAM) |
| VM OS | Ubuntu 24.04 LTS |
| VM Java | OpenJDK 17 JRE (headless) |

## Endpoints

| Method | Path | Response |
|---|---|---|
| GET | `/` | `Welcome to i2i Academy` |
| GET | `/hello` | `Welcome to i2i Academy` |

## Project Structure

```
spring-boot-i2i-assignment/
├── src/main/java/com/i2i/assignment/
│   ├── SpringBootI2iAssignmentApplication.java   # main class, starts everything
│   └── HelloController.java                      # the REST endpoints
├── src/main/resources/application.properties     # empty on purpose — defaults are fine
├── pom.xml                                       # Maven build file
├── README.md
└── DESIGN-CHOICES.md                             # why I chose what I chose
```

## Requirements

- JDK 17+ and Maven on the local machine (or use the included `./mvnw` wrapper)
- A Google Cloud VM and the `gcloud` CLI logged in

## Getting Started (local)

```bash
# 1. Build the project (also runs the tests)
mvn clean package

# 2. Run the jar
java -jar target/spring-boot-i2i-assignment-0.0.1-SNAPSHOT.jar

# 3. Test it
curl http://localhost:8080
```

For quick development there is also `mvn spring-boot:run`, which skips the
packaging step.

## Deploying to the VM

I build **locally** and copy only the jar, because the e2-micro's 1 GB RAM is
enough to *run* the app but too small to *build* it comfortably.

```bash
# 1. Copy the jar to the VM
gcloud compute scp --zone "us-central1-b" --project "PROJECT_ID" \
  target/spring-boot-i2i-assignment-0.0.1-SNAPSHOT.jar i2i-ping:~/app.jar

# 2. SSH into the VM
gcloud compute ssh --zone "us-central1-b" "i2i-ping" --project "PROJECT_ID"

# 3. (once) Install a Java runtime — a JRE is enough, the VM never compiles
sudo apt update && sudo apt install -y openjdk-17-jre-headless

# 4. Run it in the background so it survives closing the terminal.
#    -Xmx256m caps the memory because the VM only has 1 GB.
nohup java -Xmx256m -jar ~/app.jar > ~/app.log 2>&1 &

# 5. Watch the logs / test from inside the VM
tail -f app.log
curl localhost:8080

# (to stop it later)
pkill -f app.jar
```

Port 8080 must be open in the GCP firewall (all ingress is blocked by
default). My project already had an `allow-8080` rule; otherwise:

```bash
gcloud compute firewall-rules create allow-8080 \
  --project "PROJECT_ID" --direction INGRESS \
  --allow tcp:8080 --source-ranges 0.0.0.0/0
```

Then it is reachable from any browser at `http://VM_EXTERNAL_IP:8080`.

## Results

Both endpoints answered correctly in all three places:

| Where | Test | Result |
|---|---|---|
| Local machine | `curl http://localhost:8080` | ✅ `Welcome to i2i Academy` |
| Inside the VM | `curl localhost:8080` | ✅ `Welcome to i2i Academy` |
| **Public internet** | **browser → `http://VM_EXTERNAL_IP:8080`** | ✅ **`Welcome to i2i Academy`** |

### Understanding the Output

The response is plain text because the controller methods return a `String`
from a `@RestController` — Spring writes it directly into the HTTP response
body with status `200 OK`. There is no HTML template and no JSON here on
purpose; the assignment only needs a working endpoint.

## Conclusion

The "build once, ship the artifact" approach worked exactly as intended: the
jar compiled on an ARM Mac ran unchanged on the x86 Linux VM, because Java
bytecode only cares about the JVM version (17), not the OS or CPU. The
e2-micro handled the running app easily on a 256 MB heap.

This setup is specific to a tiny demo service. A production deployment would
add a `systemd` service (auto-restart), a reserved static IP, HTTPS, and
probably a container image — but the core workflow would stay the same.

## License

Released under the MIT License. Free to use for learning and reference.
