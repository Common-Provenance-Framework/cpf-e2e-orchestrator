# CPF-E2E-Orchestrator
End-to-end test orchestrator of the Common Provenance Framework.

The orchestrator runs a suite of scenarios against a deployed CPF. Each scenario declares provenance controllers, the chain of components they finalize, and what must hold once the chain is stored. For every scenario the orchestrator:

1. Registers the controllers through [org-sim-service](https://github.com/Common-Provenance-Framework/org-sim-service), each one with the CPF Store of its organization.
2. Finalizes the declared components through org-sim-service, which signs them and submits them to CPF Store.
3. Reads the components back from CPF Store and from the NRO Service (trusted party) of each organization.
4. Evaluates the scenario's expectations and records a verdict.

Suite runs and their reports are kept in PostgreSQL and served over a REST API.

## Run with Docker

The orchestrator does not start the services it tests. It needs:
- PostgreSQL (`cpf-e2e-postgres`), for suite runs and reports
- org-sim-service, which plays the provenance controllers
- CPF Store and NRO Service for every organization a scenario uses

### Prerequisites

1. Docker Engine installed on the machine where you run the orchestrator. Follow [these](https://docs.docker.com/get-started/get-docker/) instructions.
2. NRO-Service up and running. Follow [these](https://github.com/Common-Provenance-Framework/NRO-Service/blob/main/README.md) instructions.
3. CPF-Store up and running. Follow [these](https://github.com/Common-Provenance-Framework/CPF-Storage/blob/main/README.md) instructions.
4. org-sim-service up and running. Follow [these](https://github.com/Common-Provenance-Framework/org-sim-service) instructions.

The orchestrator knows three organizations, `org-a`, `org-b` and `org-c`, each with its own CPF Store and NRO Service. Every controller of a scenario is placed on one of them, so a scenario with three controllers needs all three organizations. The shipped `poc-single-org` scenario needs only `org-a`.

### Clone this repository

```bash
git clone git@github.com:Common-Provenance-Framework/cpf-e2e-orchestrator.git
```

### Build and start

Run commands from the `cpf-e2e-orchestrator` root directory.

The service URLs must be reachable from inside the orchestrator container, where `localhost` is the container itself. The orchestrator also hands the Store URL to org-sim-service when it registers a controller, so org-sim-service must reach the Store under the same URL.

Examples:
- Docker Desktop, services published on your machine: `http://host.docker.internal:8081`
- Sandbox/server: `http://<server-ip-or-dns>:8081`
- Kubernetes: `http://cpf-store.cpf-org-a.svc.cluster.local:8080`

`TRUSTED_PARTY_CERTIFICATES` is the certificate the trusted party signs its evidence with. With the NRO-Service instructions above, it is `certs/service/nro.pem` of NRO-Service.

#### Start PostgreSQL

```bash
docker network create cpf-e2e
docker run --detach --name cpf-e2e-postgres --network cpf-e2e \
  --env POSTGRES_DB=e2edb \
  --env POSTGRES_USER=e2e \
  --env POSTGRES_PASSWORD=e2e \
  postgres:16
```

#### Start the orchestrator

```bash
export ORG_SIM_URL=http://host.docker.internal:8090
export ORG_A_STORE_URL=http://host.docker.internal:8081
export ORG_A_TRUSTED_PARTY_URL=http://host.docker.internal:8082
export NRO_SERVICE_DIR="../NRO-Service"

docker build --tag cpf-e2e-orchestrator .
docker run --detach --name cpf-e2e-orchestrator --network cpf-e2e \
  --publish 8080:8080 \
  --add-host host.docker.internal:host-gateway \
  --env SPRING_DATASOURCE_URL=jdbc:postgresql://cpf-e2e-postgres:5432/e2edb \
  --env SPRING_DATASOURCE_USERNAME=e2e \
  --env SPRING_DATASOURCE_PASSWORD=e2e \
  --env ORG_SIM_URL \
  --env ORG_A_STORE_URL \
  --env ORG_A_TRUSTED_PARTY_URL \
  --env TRUSTED_PARTY_CERTIFICATES="$(cat "$NRO_SERVICE_DIR/certs/service/nro.pem")" \
  cpf-e2e-orchestrator
```

The database schema is created by Flyway when the orchestrator starts. All settings are listed in [Configuration](#configuration).

## Deploy with Helm

Every push to `main` publishes the image and the Helm chart to `cerit.io/commonprovenanceframework`. The chart reads the database credentials from an existing secret, `e2e-orchestrator-db` by default, and every other setting from `config`.

```bash
kubectl --namespace cpf create secret generic e2e-orchestrator-db \
  --from-literal=username=<db-user> \
  --from-literal=password=<db-password>

helm upgrade --install cpf-e2e-orchestrator \
  oci://cerit.io/commonprovenanceframework/cpf-e2e-orchestrator \
  --namespace cpf \
  --set config.SPRING_DATASOURCE_URL=jdbc:postgresql://postgres:5432/e2edb \
  --set config.ORG_SIM_URL=http://org-sim-service:8090 \
  --set-file config.TRUSTED_PARTY_CERTIFICATES=./nro.pem
```

In the CPF environments the orchestrator is deployed by [CPF-Gitops](https://github.com/Common-Provenance-Framework/CPF-Gitops). After every release a Job waits until all services run the released charts, then starts a suite run with a deployment record.

## API Usage Manual

This section starts a suite run and reads its report:

1. Start a suite run.
2. Poll its status until it finishes.
3. Read the report.

A suite run executes every scenario the orchestrator has loaded. Runs execute one at a time.

#### Prepare your environment
```bash
export E2E_HOST=localhost
export E2E_PORT=8080
```

### 1) Start a suite run

```bash
curl --request POST "http://$E2E_HOST:$E2E_PORT/api/v1/suite/start" | jq
```

The orchestrator answers `202 Accepted` with the queued run:

```json
{
  "runId": "3f1c2b9e-5d6a-4c1e-9a7b-2e8f0d4c6b1a",
  "state": "PENDING",
  "triggeredAt": "2026-12-07T10:15:30.123Z"
}
```

A queued run starts within `SUITE_POLL_INTERVAL` (5 seconds by default). Starting again while a run is still queued returns that run instead of queuing another one.

#### Start a run for a deployment

A pipeline can send a deployment record as the request body. The record is stored with the run and served back with its status. Its `revision` identifies the deployment:

```bash
curl --request POST "http://$E2E_HOST:$E2E_PORT/api/v1/suite/start" \
  --header "Content-Type: application/json" \
  --data '{"revision": "sha256:0123abcd"}' | jq
```

- A revision that already has a run returns that run.
- A new revision supersedes the queued run and stops the running one, both end as `SUPERSEDED`, and a new run is queued.

### 2) Poll the run status

```bash
export RUN_ID="<runId from step 1>"
curl "http://$E2E_HOST:$E2E_PORT/api/v1/suite/status/$RUN_ID" | jq
```

An unknown run id answers `404 Not Found`. The `state` of a run is one of:

| State | Meaning |
|---|---|
| `PENDING` | Queued, waiting for the previous run to finish |
| `RUNNING` | Scenarios are being ingested and checked |
| `PASSED` | Finished, no scenario failed and at least one passed |
| `FAILED` | Finished, a scenario failed, no scenario was loaded, or the run could not complete |
| `SKIPPED` | Finished, every scenario was skipped |
| `ABORTED` | The orchestrator restarted during the run, a new run was queued in its place |
| `SUPERSEDED` | A newer deployment replaced the run |

`report` stays `null` until the run finishes.

### 3) Read the report

By default the report leaves out passed assertions. Ask for the full report with `fullReport=true`:

```bash
curl "http://$E2E_HOST:$E2E_PORT/api/v1/suite/status/$RUN_ID?fullReport=true" | jq
```

The report holds the suite `verdict` and one entry per scenario under `scenarios`:
- `scenarioId`, `name` and `verdict` of the scenario
- `components`: every finalized component with its bundle, connectors and stored versions
- `assertions`: every evaluated expectation with its `status` (`PASSED`, `FAILED` or `SKIPPED`), `expected`, `actual` and `reason`
- `skipped`: described objects that were not recorded
- `failure`: the operation that stopped the scenario, if any (`LOAD`, `REGISTER_CONTROLLER`, `FINALIZE_COMPONENT` or `ADD_DESCRIBED_OBJECT`). Assertions of a stopped scenario are skipped.

List the failed assertions of every scenario:

```bash
curl --silent "http://$E2E_HOST:$E2E_PORT/api/v1/suite/status/$RUN_ID" | jq '
  .report.scenarios[]
  | {scenarioId, verdict, failure, failed: [.assertions[]? | select(.status == "FAILED") | {name, actual, reason}]}'
```

## Scenarios

Every scenario is a folder holding a `scenario.yaml`. The folder name is the scenario id. The folders under [`scenarios/`](scenarios) are packaged into the image:

| Scenario | What it runs |
|---|---|
| `poc-single-org` | One organization finalizes one chain-head component, which the Store must serve |
| `file-credentials` | Two organizations, one with an issued certificate and one with a certificate read from files, the second links to the first, every origin must be non-repudiable |
| `digital-pathology-paper` | The digital pathology chain of a hospital, a pathology laboratory and an AI research group, checked with both assertion profiles |

To run your own scenarios instead, mount their folder and point `SCENARIOS_ROOT` at it:

```bash
docker run ... \
  --volume "$PWD/my-scenarios:/scenarios:ro" \
  --env SCENARIOS_ROOT=file:/scenarios/ \
  cpf-e2e-orchestrator
```

### Write a scenario

```yaml
metadata:
  name: two-org-link
  description: >-
    One organization starts a chain and a second organization links to it.
  labels:
    suite: example

provenanceControllers:
  - id: first-org
  - id: second-org

actors:
  - id: first-actor
    controller: first-org
    credentials:
      mode: issued
  - id: second-actor
    controller: second-org
    credentials:
      mode: supplied
      certificate: pki/client.pem
      key: pki/client.key
      chain:
        - pki/intermediate.pem

ingestion:
  mode: generator
  components:
    - id: head
      controller: first-org
      signedBy: first-actor
      finalization:
        origin: chainHead
        bundleName: headBundle
      describedObjects:
        - mode: generated
          type: Patient
          count: 1

    - id: next
      controller: second-org
      signedBy: second-actor
      finalization:
        origin: link
        precursors:
          - head
        bundleName: nextBundle

assertionProfiles:
  - strict-chain
  - nro-required

expectations:
  - type: storage.componentAvailable
    name: head-available
    description: The Store serves the chain head.
    arguments:
      component: head
```

| Field | Meaning |
|---|---|
| `metadata` | `name` shown in the report, optional `description` and `labels` |
| `provenanceControllers` | The controllers of the scenario. Each one gets its own organization. To share an organization, give every controller an `organization` label, controllers with the same label share it |
| `actors` | Optional, at most one signing identity per controller. `issued` lets org-sim-service issue the client certificate. `supplied` reads the client certificate, its private key and its intermediates, issuer first, from files relative to the scenario folder. A controller without an actor gets an issued certificate |
| `ingestion.mode` | `generator`, org-sim-service generates the content of every component |
| `ingestion.components` | The components to finalize. Every precursor is finalized before the components that link to it |
| `finalization.origin` | `chainHead` starts a chain and has no precursors. `link` continues the chain from its `precursors` |
| `finalization.bundleName` | The name of the bundle to finalize |
| `finalization.forwardConnectors` | Optional number of forward connectors to create, at least the number of components that link to it. Defaults to that number, or 1 |
| `describedObjects` | Optional objects recorded in the domain-specific part of the component. `generated` creates `count` objects of `type`. `file` is accepted but not recorded, it is listed under `skipped` in the report |
| `assertionProfiles` | Named sets of expectations generated for the whole chain, see below |
| `expectations` | Single checks, each with a `type`, a unique `name`, an optional `description` and its `arguments` |

A scenario that cannot be read or breaks a rule is not run. It is reported as `FAILED` with a `LOAD` failure that names the problem. The rules include unique identifiers, references to declared controllers, actors and components, matching `origin` and `precursors`, an acyclic chain, and no more organizations than the orchestrator knows.

### Assertion profiles

| Profile | Checks |
|---|---|
| `strict-chain` | The stored chain is exactly the declared chain. Every `chain.*` and `storage.*` check below, for every component, version and link |
| `nro-required` | The origin of every component cannot be denied. Every `nro.*` check below, for every component |

### Expectation types

Every type takes the argument `component`, the id of a declared component. `chain.backwardConnector`, `chain.forwardLink` and `chain.forwardLinkServiceResolves` also take `precursor`. `storage.servedAsSubmitted` also takes `version`, counted from 1.

| Type | Checks that |
|---|---|
| `storage.componentAvailable` | The Store serves the component as a single bundle with the identifier it was submitted with |
| `storage.servedAsSubmitted` | The Store serves the version as it was submitted, byte for byte or as the same statements |
| `chain.mainActivity` | The component has exactly one main activity with its mandatory attributes |
| `chain.chainHead` | A chain-head component has no backward connector |
| `chain.backwardConnector` | The component has a backward connector to the precursor, with its hash and the precursor's bundle and meta-component |
| `chain.forwardConnector` | The component has exactly the requested forward connectors |
| `chain.connectorAttributes` | Every backward and specialized forward connector has its mandatory attributes |
| `chain.forwardLink` | The latest version of the precursor links forward to the component |
| `chain.forwardLinkServiceResolves` | The service named by that forward link serves the component |
| `chain.metaComponent` | The meta-component records the component as a version |
| `chain.metaComponentValid` | The meta-component is a single bundle with the requested identifier and a valid PROV graph |
| `chain.describedObjects` | Every described object carries the external identifier it was recorded with |
| `nro.evidenceAuthenticity` | The evidence verifies with the certificate it carries, which is a declared trusted party certificate |
| `nro.evidenceCertificateValidAtIssue` | The evidence certificate was valid when the evidence was issued |
| `nro.evidenceIssuer` | The evidence names the trusted party of the deployment and carries its URI |
| `nro.evidenceSubject` | The evidence names the identifier the component was submitted under |
| `nro.evidenceTimestampOrder` | The evidence was not issued before the component was finalized, within `EVIDENCE_CLOCK_TOLERANCE` |
| `nro.signingCertificateRegistered` | The trusted party holds the certificate of the controller and binds the component to it |
| `nro.trustedPartyComponentCopy` | The trusted party keeps a copy of the component matching the digest in the evidence |
| `nro.retainedSignatureVerifies` | The signature of that copy still verifies |
| `nro.trustedPartyEvidenceRetention` | The trusted party keeps every evidence issued for the component and its views, within `EVIDENCE_RETENTION_WINDOW` |
| `nro.versionEvidence` | Every version of the component is served with evidence matching that version |
| `nro.viewEvidence` | The traversal information and the domain-specific part each come with their own evidence |

## Build and test

Requires JDK 25. The unit tests need no running services.

```bash
./mvnw clean verify
```
