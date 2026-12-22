#!/usr/bin/env bash

echo "Setting up Northstar Banking development environment..."

export SDKMAN_DIR="${SDKMAN_DIR:-/usr/local/sdkman}"
export NVM_DIR="${NVM_DIR:-/usr/local/share/nvm}"

source "$SDKMAN_DIR/bin/sdkman-init.sh" || exit 1
source "$NVM_DIR/nvm.sh" || exit 1

JAVA_VERSION="21.0.13.1+2-tem"
NODE_VERSION="24.24.0"
NPM_VERSION="11.19.1"

echo "Configuring Java..."

if [ ! -d "$SDKMAN_DIR/candidates/java/$JAVA_VERSION" ]; then
    sdk install java "$JAVA_VERSION" </dev/null || exit 1
fi

sdk default java "$JAVA_VERSION" || exit 1
sdk use java "$JAVA_VERSION" || exit 1

echo "Configuring Node.js..."

nvm install "$NODE_VERSION" || exit 1
nvm alias default "$NODE_VERSION" || exit 1
nvm use "$NODE_VERSION" || exit 1

echo "Configuring npm..."

if [ "$(npm -v)" != "$NPM_VERSION" ]; then
    npm install -g "npm@$NPM_VERSION" || exit 1
fi

echo "Verifying development tools..."

java -version || exit 1
javac -version || exit 1
mvn -version || exit 1
node -v || exit 1
npm -v || exit 1
python3 --version || exit 1
docker --version || exit 1


echo "Installing Playwright browser dependencies..."

python3 -m venv .prototype-local/env || exit 1

.prototype-local/env/bin/python -m pip install playwright==1.55.0 || exit 1

.prototype-local/env/bin/python -m playwright install --with-deps chromium || exit 1

echo "Playwright setup completed."

echo "Northstar development environment setup completed."
