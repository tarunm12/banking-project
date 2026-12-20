# Banking prototype • PostgreSQL and Angular

Run from the root of banking-project. Use only synthetic data. The original H2 setup remains the default for mvn spring-boot:run. The postgres profile uses a separate empty database and lets Hibernate update the demo schema. It does not import H2 rows or implement production migrations.

## Prerequisites

Use Linux or macOS with Java 21, Maven 3.9+, Node 22.12+, npm, Python 3.10+ with venv, Git and Docker running. Free ports 4200 and 8080. In a Codespace check docker info first. The runner installs dependencies, builds the API with tests and clones tarunm12/frontend-mobile main once into .prototype-local. Set FRONTEND_DIR to the absolute path of an existing frontend checkout to use that version. npm ci refreshes its node_modules. The selected commit is printed at launch.

## Automated test

Run bash prototype/run.sh test. It creates a disposable PostgreSQL 16 container, starts the packaged API and Angular, and uses headless Chromium. It registers a synthetic user, creates Checking, deposits $100.25 and withdraws $20.10. It checks for $80.15 and two entries, restarts the API, signs in with a fresh browser and checks the balance and transaction amounts again. Look for PASS and .prototype-local/before.png and after.png. On failure inspect failure.png if present and api.log and angular.log. The test stops its container on normal exit. If Chromium lacks Linux libraries, run .prototype-local/env/bin/python -m playwright install --with-deps chromium on a supported development machine.

The optional manual GitHub Actions workflow is available once merged to the default branch. Choose Actions > PostgreSQL browser test > Run workflow. It uses a fresh frontend checkout, read-only repository permissions and uploads only synthetic screenshots. Review both projects before running. No secrets are required.

## Interactive demo

Run bash prototype/run.sh demo. Open http://127.0.0.1:4200 locally or use the private forwarded port 4200 in Codespaces. Keep the API and database private. Register once with a unique demo-only password. Create Checking, deposit $100, create Savings, and transfer $25 from Checking to Savings using A2A. Expect $75 and $25 with $100 total. Try withdrawing $26 from Savings. Expect a rejection and unchanged balances. Stop with Ctrl+C, run demo again and sign in with the same user. Confirm both balances and activity persist.

The demo reuses a local Docker volume named in .prototype-local/demo.json. This file also holds a generated local database password. Keep the folder private, untracked and intact. Never commit it or the installer ZIP. The data lasts only while the Docker volume and its matching configuration survive. Deleting a Codespace can remove both. ACH and P2P are simulations.
