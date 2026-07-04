# Design Choices

Every significant decision in this project, what the alternative was, and why
we chose what we chose.

---

## 1. Maven (with `pom.xml`) as the build tool

**Alternative:** Gradle.

Both work fine with Spring Boot. We chose Maven because it is the more common
default in enterprise Java, its fixed conventions make projects predictable,
and virtually every tutorial (including the Baeldung guide this assignment
follows) uses it. Gradle's main advantages (faster incremental builds,
flexible scripting) don't matter for a one-controller project.

## 2. Packaging as an executable "fat" `.jar`

**Alternatives:** a `.war` file deployed into an external Tomcat, or copying
the source to the server.

A **JAR (Java ARchive)** is Java's package format — technically a ZIP file
containing compiled **bytecode** (`.class` files), resources, and a manifest.
The `spring-boot-maven-plugin` upgrades it to an **executable fat jar**
(~19 MB): our classes **+ every dependency + the embedded Tomcat web server +
a launcher** in one self-contained file.

Why this wins:

- **One artifact, one command** — the whole web app runs with
  `java -jar app.jar`; nothing else to install or configure on the server.
- **Portable** — bytecode is OS/CPU independent, so the jar compiled on an
  ARM Mac runs unchanged on the x86 Linux VM.
- **Reproducible** — the exact bytes tested locally are the bytes running in
  the cloud.
- The `.war` + external Tomcat model is legacy for new services; the fat jar
  is also the foundation of containerized deployment (a Docker image is
  essentially "a JRE + this jar").

## 3. Targeting Java 17 bytecode (`<java.version>17</java.version>`)

**Alternative:** targeting the newest Java on the development machine (25/26).

We compile *with* a new JDK but *for* Java 17, because bytecode runs on any
JVM of the **same or newer** version. Java 17 is the oldest LTS that Spring
Boot supports and is what Ubuntu's package manager installs by default — so
the jar is guaranteed to run on the VM without hunting for a newer runtime.
Maximum compatibility, no downside for this app.

## 4. Building locally, copying only the jar to the VM

**Alternative:** clone/copy the whole project to the VM and run
`mvn clean package` there.

This is the choice that **is driven by the e2-micro's hardware**: it has
**1 GB RAM** (~500 MB free after the OS) and 2 shared, burst-limited vCPUs.
Compiling is far heavier than running — Maven is itself a Java process, it
resolves hundreds of dependencies, and the tests boot a full Spring context.
On 1 GB that is slow at best; at worst the Linux **OOM killer** terminates
the build. Running the finished jar, by contrast, is light.

| Step | Where | Why |
|---|---|---|
| `mvn clean package` | Local Mac | Needs CPU/RAM the e2-micro lacks |
| `gcloud compute scp … app.jar` | — | Ship one 19 MB file |
| `java -jar app.jar` | VM | Running is cheap; only a JRE needed |

This also matches the general principle **"build once, ship the artifact"** —
we would build locally even on a bigger VM; the micro instance just makes it
mandatory.

## 5. Installing only a JRE (headless) on the VM, not a JDK

**Alternative:** `default-jdk` / full OpenJDK.

The VM only *runs* bytecode; it never compiles. `openjdk-17-jre-headless`
is the smallest package that can do that — no compiler, no GUI libraries.
Less disk, less memory, smaller attack surface.

## 6. Capping the heap with `-Xmx256m`

**Alternative:** let the JVM pick its default (up to ¼ of RAM).

On a 1 GB machine, an unbounded JVM competing with the OS risks swapping or
the OOM killer. 256 MB is comfortable for a stateless one-endpoint service
and leaves headroom for the system.

## 7. Keeping the app alive with `nohup … &`

**Alternative:** a `systemd` service unit.

`nohup java -Xmx256m -jar app.jar > app.log 2>&1 &` survives the SSH session
closing and logs to a file — the simplest thing that satisfies the
assignment. The trade-off: no automatic restart after a crash or VM reboot.
For production, a `systemd` unit (auto-restart, boot-time start, journald
logging) would be the correct choice; it was overkill here.

## 8. Networking: default port 8080 + a GCP firewall rule

**Alternatives:** port 80, or a reverse proxy (nginx) in front.

We kept Spring Boot's default **8080** and opened it with a cloud firewall
rule (`allow-8080`, TCP 8080 from `0.0.0.0/0`). Port 80 would look nicer in
the browser but requires root privileges or a proxy — unnecessary complexity
for a demo. GCP's firewall denies all ingress by default, so the explicit
rule is what makes the browser test possible; `0.0.0.0/0` (any source) is
acceptable because the endpoint is public, read-only, static text.

## 9. `gcloud compute ssh/scp` instead of raw `ssh/scp`

**Alternative:** plain `ssh`/`scp` with manually managed keys.

The `gcloud` wrappers generate and distribute the SSH key pair
automatically, resolve the instance by name (no hard-coded IP — useful since
the VM's external IP is ephemeral and changes on restart), and reuse the
already-authenticated Google account.

## 10. Minimal application code

- **Two GET endpoints returning plain text** — the assignment asks for a
  basic professional web service; no database, no layers, no DTOs. Adding
  them would be complexity without purpose.
- **Empty `application.properties`** — every Spring Boot default (port 8080,
  root context path) is exactly what we want; configuring nothing is a
  deliberate choice, not an omission.
- **Controller in the same package as the main class** — so
  `@ComponentScan` finds it with zero extra configuration.
