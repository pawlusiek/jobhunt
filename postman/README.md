# Postman

API collection for manual testing until there is a frontend.

| File | What |
|---|---|
| `jobhunt.postman_collection.json` | all endpoints, with tests in every request |
| `jobhunt-local.postman_environment.json` | `baseUrl = http://localhost:8080` (`./mvnw spring-boot:run`) |
| `jobhunt-cluster.postman_environment.json` | `baseUrl = http://jobhunt.home` (home k3s cluster) |

**Import:** Postman -> Import -> select the three files. Pick an environment in the top-right corner.

**Run everything:** right-click the collection -> *Run collection*. Requests run top to bottom and share
collection variables (`email` is generated per run, `candidateId` is saved by *Register candidate*).

**Rule:** every new or changed endpoint updates this collection in the same PR (CLAUDE.md).
