# Shortcuts for the everyday commands. `make` alone lists them.
#
# Variables (combine freely):
#   ID=AUTH-01            test id(s) or tags, JUnit tag expression:  make t ID="AUTH-01 | AUTH-03"
#   MARKET=uk             market: ch (default), de, at, uk
#   UI_LANG=fr            language of the market (default: its first). Not LANG: that is the OS locale.
#   BROWSER=firefox       chromium (default), firefox, webkit
#   APP=image             app under test: (empty) = .env (BASE_URL)  ·  image = pinned Docker image
#                                         local = qa-playground:local  ·  https://… = any URL
#   HEADED=true           show the browser
#   ARGS="-X"             anything else for Maven

.DEFAULT_GOAL := help
SHELL := /bin/bash

ID ?=
MARKET ?=
UI_LANG ?=
BROWSER ?=
APP ?=
HEADED ?=
ARGS ?=
BROWSERS ?= chromium firefox webkit

# macOS: use JDK 21 even when the default java is older (CI sets JAVA_HOME itself).
JDK21 := $(shell /usr/libexec/java_home -v 21 2>/dev/null)
ifneq ($(JDK21),)
  export JAVA_HOME := $(JDK21)
endif

MVN := ./mvnw -q
# test runs: no download progress, but with the test summary
MVN_TEST := ./mvnw -B -ntp

ifeq ($(APP),image)
  APP_ARGS := -Dbase.url=
else ifeq ($(APP),local)
  APP_ARGS := -Dbase.url= -Dapp.image=qa-playground:local
else ifneq ($(APP),)
  APP_ARGS := -Dbase.url=$(APP)
endif

RUN_ARGS := $(APP_ARGS) \
  $(if $(MARKET),-Dmarket=$(MARKET)) \
  $(if $(UI_LANG),-Dlang=$(UI_LANG)) \
  $(if $(BROWSER),-Dbrowser=$(BROWSER)) \
  $(if $(HEADED),-Dheaded=$(HEADED)) \
  $(ARGS)

.PHONY: help install fresh test t smoke known-issues report check format lint compile test-ids clean

help: ## Show this help
	@echo "Usage: make <target> [ID=…] [MARKET=…] [UI_LANG=…] [BROWSER=…] [APP=image|local|<url>] [HEADED=true]"
	@echo
	@awk 'BEGIN {FS = ":.*## "} /^## / {printf "\n\033[1m%s\033[0m\n", substr($$0, 4)} /^[a-z0-9-]+:.*## / {printf "  \033[36m%-10s\033[0m %s\n", $$1, $$2}' $(MAKEFILE_LIST)
	@echo
	@echo "Examples:"
	@echo "  make t ID=AUTH-01                       one test"
	@echo "  make t ID=smoke MARKET=uk BROWSER=webkit"
	@echo "  make test APP=image                     against the pinned release (Docker)"
	@echo "  make check                              everything CI checks before the tests"

## Setup
install: ## Download dependencies, compile, install browsers (BROWSERS="chromium firefox webkit")
	$(MVN) test-compile -DskipTests
	$(MVN) exec:java -Dexec.args="install $(BROWSERS)"


## Run tests
# every run starts with an empty report, so the report shows only this run
fresh:
	@rm -rf target/allure-results target/traces target/surefire-reports

test: fresh ## Run all tests (MARKET, UI_LANG, BROWSER, APP, HEADED)
	$(MVN_TEST) test $(RUN_ARGS)

t: fresh ## Run tests by id or tag: make t ID=AUTH-01
	@test -n "$(ID)" || { echo 'Give an id: make t ID=AUTH-01  (several: ID="AUTH-01 | AUTH-03")'; exit 2; }
	$(MVN_TEST) test -Dgroups="$(ID)" $(RUN_ARGS)

smoke: fresh ## @smoke: quick check
	$(MVN_TEST) test -Dgroups=smoke $(RUN_ARGS)

known-issues: fresh ## Bug report: known bugs fail for real (expected to be red)
	$(MVN_TEST) test -Dknown.issues=report $(RUN_ARGS)

report: ## Build the Allure report of the last run and open it
	npx --yes allure@3 generate target/allure-results -o target/allure-report --open

## Code quality
check: lint compile test-ids ## Everything CI checks before the tests
	$(MVN) spotless:check

format: ## Format all Java files (palantir-java-format)
	$(MVN) spotless:apply

lint: ## Checkstyle rules (config/checkstyle.xml)
	$(MVN) checkstyle:check

compile: ## Compile with Error Prone
	$(MVN) test-compile -DskipTests

test-ids: ## Every test has exactly one unique id; known issues point at real ids
	$(MVN) test -Dgroups=meta -Dsurefire.failIfNoSpecifiedTests=false

clean: ## Remove build output, reports and traces
	$(MVN) clean
