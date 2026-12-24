# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/), and this project adheres
to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [20.1.0] - 2026-12-24

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 44.1.0 → 44.2.0 (minor)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-instance**: 16.0.0 → 16.1.0 (minor)
- **ch.admin.bit.jeap.jme:jme-spring-boot-integration-test**: 12.4.0 → 12.5.0 (minor)
- **ch.admin.bit.jeap:jeap-oauth-mock-server**: 14.0.0 → 14.1.0 (minor)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-test**: 16.0.0 → 16.1.0 (minor)

## [20.0.0] - 2026-12-22

### Dependencies
- **ch.admin.bit.jeap:jeap-reaction-observer-service-instance**: 15.1.0 → 16.0.0 (major)
- **ch.admin.bit.jeap.jme:jme-spring-boot-integration-test**: 12.3.0 → 12.4.0 (minor)
- **ch.admin.bit.jeap:jeap-oauth-mock-server**: 13.4.0 → 14.0.0 (major)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-test**: 15.1.0 → 16.0.0 (major)

## [19.3.0] - 2026-12-22

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 44.0.0 → 44.1.0 (minor)
- **ch.admin.bit.jeap.jme:jme-spring-boot-integration-test**: 12.1.1 → 12.3.0 (minor)
- **ch.admin.bit.jeap:jeap-oauth-mock-server**: 13.3.0 → 13.4.0 (minor)

## [19.2.0] - 2026-12-21

### Changed
- Use jEAP Reaction Observer Library 12.0.0: the price service `jme-ros-no-messaging` has the library and reports its
  reactions over HTTP, with the client `jme-ros-no-messaging` of the OAuth mock server.
- `DemoSystemIT` verifies the reaction the price service reports over HTTP instead of simulating its report, and the
  system the services report for.
- `ReactionObserverWithoutKafkaIT` verifies the reaction the price service reports to the instance without Kafka
  instead of sending a report by hand.
- The price service reports for the system `jme`, set explicitly, and its open security filter chain matches its API
  only, so that Actuator stays secured whatever the order of the chains.

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 43.4.0 → 44.0.0 (major)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-instance**: 15.0.0-feature-JEAP-7833-http-ingestion-SNAPSHOT →
  15.1.0, the released Reaction Observer Service instead of a feature snapshot

## [19.1.0] - 2026-12-19

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 43.3.0 → 43.4.0 (minor)
- **ch.admin.bit.jeap:jeap-oauth-mock-server**: 13.1.0 → 13.3.0 (minor)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-test**: 15.0.0 → 15.1.0 (minor)

## [19.0.0] - 2026-12-18

### Changed
- Use jEAP Reaction Observer Service 15.0.0: the HTTP input of reaction reports
  (`PUT /ingestion-api/reaction-reports/{reportId}`), the operation without Kafka and a default connection pool of 30.

### Added
- The client `jme-ros-no-messaging` of the OAuth mock server with the role `jme_@reactions_#report`.
- `ReactionReportIT` and `ReactionObserverWithoutKafkaIT`: the HTTP input and the service without Kafka.
- `DemoSystemIT` simulates the price service reporting its reaction over HTTP, until the Reaction Observer Library
  can (JEAP-7835).
- README: reporting reactions over HTTP and running without Kafka.

## [18.1.0] - 2026-12-18

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 43.1.0 → 43.3.0 (minor)
- **ch.admin.bit.jeap.jme:jme-spring-boot-integration-test**: 12.1.0 → 12.1.1 (patch)

## [18.0.0] - 2026-12-17

### Changed
- The partner service creates the table `deferred_message_header`, which the transactional outbox (jeap-messaging-outbox 19.0.0) requires.

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 42.8.1 → 43.1.0 (major)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-instance**: 13.9.0 → 14.1.0 (major)
- **ch.admin.bit.jeap.jme:jme-spring-boot-integration-test**: 12.0.0 → 12.1.0 (minor)
- **ch.admin.bit.jeap:jeap-oauth-mock-server**: 12.4.0 → 13.1.0 (major)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-test**: 13.9.0 → 14.1.0 (major)

## [17.1.1] - 2026-12-16

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 42.8.0 → 42.8.1 (patch)

## [17.1.0] - 2026-12-15

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 42.7.0 → 42.8.0 (minor)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-instance**: 13.8.0 → 13.9.0 (minor)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-test**: 13.8.0 → 13.9.0 (minor)

## [17.0.0] - 2026-12-14

### Dependencies
- **ch.admin.bit.jeap.jme:jme-spring-boot-integration-test**: 11.1.0 → 12.0.0 (major)
- **ch.admin.bit.jeap:jeap-oauth-mock-server**: 12.3.0 → 12.4.0 (minor)

## [16.1.0] - 2026-12-13

### Dependencies
- **ch.admin.bit.jeap.jme:jme-spring-boot-integration-test**: 11.0.0 → 11.1.0 (minor)

## [16.0.0] - 2026-12-12

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 42.6.1 → 42.7.0 (minor)
- **ch.admin.bit.jeap.jme:jme-spring-boot-integration-test**: 10.5.0 → 11.0.0 (major)

## [15.5.1] - 2026-12-11

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 42.6.0 → 42.6.1 (patch)

## [15.5.0] - 2026-12-10

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 42.5.0 → 42.6.0 (minor)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-instance**: 13.7.0 → 13.8.0 (minor)
- **ch.admin.bit.jeap.jme:jme-spring-boot-integration-test**: 10.4.0 → 10.5.0 (minor)
- **ch.admin.bit.jeap:jeap-oauth-mock-server**: 12.2.0 → 12.3.0 (minor)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-test**: 13.7.0 → 13.8.0 (minor)

## [15.4.0] - 2026-12-09

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 42.3.1 → 42.5.0 (minor)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-instance**: 13.6.0 → 13.7.0 (minor)
- **ch.admin.bit.jeap.jme:jme-spring-boot-integration-test**: 10.3.0 → 10.4.0 (minor)
- **ch.admin.bit.jeap:jeap-oauth-mock-server**: 12.1.0 → 12.2.0 (minor)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-test**: 13.6.0 → 13.7.0 (minor)

## [15.3.0] - 2026-12-09

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 42.2.0 → 42.3.1 (minor)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-instance**: 13.1.0 → 13.6.0 (minor)
- **ch.admin.bit.jeap.jme:jme-spring-boot-integration-test**: 10.0.0 → 10.3.0 (minor)
- **ch.admin.bit.jeap:jeap-oauth-mock-server**: 12.0.0 → 12.1.0 (minor)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-test**: 13.1.0 → 13.6.0 (minor)

## [15.2.0] - 2026-12-05

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 42.0.0 → 42.2.0 (minor)

## [15.1.1] - 2026-12-04

### Dependencies
- **ch.admin.bit.jeap:jeap-reaction-observer-service-test**: 13.1.0 feature snapshot → 13.1.0 (the release)

## [15.1.0] - 2026-12-04

### Added

- The service includes the MCP server of the Reaction Observer Service, open to every caller, for the stage `local`.
  The README describes how to connect an agent, and the integration tests ask it about the demo system with each of
  its tools.

### Dependencies
- **ch.admin.bit.jeap:jeap-reaction-observer-service-instance**: 13.0.0 → 13.1.0 (minor)
- **ch.admin.bit.jeap:jeap-reaction-observer-mcp**: added
- **ch.admin.bit.jeap:jeap-reaction-observer-service-test**: 13.0.0 → 13.1.0 (minor)
- **org.springframework.ai:spring-ai-mcp**: added as test dependency, for the MCP client of the integration tests

## [15.0.0] - 2026-12-04

### Dependencies
- **ch.admin.bit.jeap.jme:jme-spring-boot-integration-test**: 8.14.0 → 10.0.0 (major)

## [14.0.0] - 2026-12-04

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 41.46.0 → 42.0.0 (major)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-instance**: 12.30.0 → 13.0.0 (major)
- **ch.admin.bit.jeap:jeap-oauth-mock-server**: 11.24.0 → 12.0.0 (major)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-test**: 12.30.0 → 13.0.0 (major)
- **io.rest-assured:json-path-gpath**: added as test dependency, REST Assured 7 no longer brings a JSON path engine with `rest-assured`

## [13.46.0] - 2026-12-03

### Changed

- The integration tests show the lineage of the reactions in the API v2: the reaction model version, the status and
  the last day a reaction was observed on. The demo system observes by reaction model version 2 only, so its
  reactions are active and have no predecessor.

## [13.45.0] - 2026-12-03

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 41.45.1 → 41.46.0 (minor)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-instance**: 12.28.0 → 12.30.0 (minor)
- **ch.admin.bit.jeap:jeap-oauth-mock-server**: 11.22.0 → 11.24.0 (minor)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-test**: 12.28.0 → 12.30.0 (minor)

## [13.44.1] - 2026-12-02

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 41.45.0 → 41.45.1 (patch)

## [13.44.0] - 2026-12-01

### Changed

- `DemoSystemIT` shows that the order service identifies its reactions again after its identification period,
  which the test shortens to 15 seconds. See the README for details.

### Dependencies
    - **ch.admin.bit.jeap:jeap-reaction-observer**: 11.39.0 → 11.41.0: the services identify their reactions again
      periodically and count only identified reactions. The jEAP parent manages this version, the temporary override
      is removed

## [13.43.0] - 2026-12-01

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 41.44.0 → 41.45.0 (minor)

## [13.42.0] - 2026-11-27

### Dependencies
- **ch.admin.bit.jeap:jeap-reaction-observer-service-instance**: 12.27.0 → 12.28.0 (minor)
- **ch.admin.bit.jeap:jeap-oauth-mock-server**: 11.21.0 → 11.22.0 (minor)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-test**: 12.27.0 → 12.28.0 (minor)

## [13.41.0] - 2026-11-26

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 41.42.0 → 41.44.0 (minor)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-instance**: 12.26.0 → 12.27.0 (minor)
- **ch.admin.bit.jeap:jeap-oauth-mock-server**: 11.20.0 → 11.21.0 (minor)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-test**: 12.26.0 → 12.27.0 (minor)

## [13.40.0] - 2026-11-25

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 41.41.0 → 41.42.0 (minor)

## [13.39.0] - 2026-11-24

### Changed

- The demo system observes incoming REST requests as triggers: the Reaction Observer Service shows the whole chain
  of an order, from the start endpoint of the order service across the credit reservation to the event of the
  partner service. See the README for details.

## [13.38.0] - 2026-11-24

### Dependencies
- **ch.admin.bit.jeap:jeap-reaction-observer-service-instance**: 12.25.0 → 12.26.0 (minor)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-test**: 12.25.0 → 12.26.0 (minor)

## [13.37.0] - 2026-11-23

### Changed

- The demo system observes by reaction model version 2: the Reaction Observer Service shows the REST calls of the
  order service as HTTP operations. See the README for details.

### Dependencies
- **ch.admin.bit.jeap:jeap-reaction-observer-service-instance**: 12.24.0 → 12.25.0 (minor)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-test**: 12.24.0 → 12.25.0 (minor)
- **ch.admin.bit.jeap.jme:jme-spring-boot-integration-test**: 8.12.0 → 8.14.0 (minor)
- **ch.admin.bit.jeap:jeap-oauth-mock-server**: 11.19.0 → 11.20.0 (minor)

## [13.36.0] - 2026-11-23

### Dependencies
- **ch.admin.bit.jeap.jme:jme-spring-boot-integration-test**: 8.11.0 → 8.12.0 (minor)

## [13.35.0] - 2026-11-20

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 41.38.0 → 41.41.0 (minor)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-instance**: 12.23.0 → 12.24.0 (minor)
- **ch.admin.bit.jeap.jme:jme-spring-boot-integration-test**: 8.10.0 → 8.11.0 (minor)
- **ch.admin.bit.jeap:jeap-oauth-mock-server**: 11.18.0 → 11.19.0 (minor)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-test**: 12.23.0 → 12.24.0 (minor)

## [13.34.0] - 2026-11-18

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 41.37.0 → 41.38.0 (minor)

## [13.33.0] - 2026-11-17

### Added

- The example shows the API v2 of the Reaction Observer Service (`/api/v2/graphs/**`), which has every kind of
  interface of a reaction, e.g. the HTTP operations it calls. The end-to-end tests verify the API v2 next to the
  API v1.

### Dependencies
- **ch.admin.bit.jeap:jeap-reaction-observer-service-instance**: 12.22.0 → 12.23.0 (minor)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-test**: 12.22.0 → 12.23.0 (minor)

## [13.32.0] - 2026-11-16

### Dependencies
- **ch.admin.bit.jeap:jeap-reaction-observer-service-instance**: 12.21.0 → 12.22.0 (minor)
- **ch.admin.bit.jeap:jeap-oauth-mock-server**: 11.17.0 → 11.18.0 (minor)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-test**: 12.21.0 → 12.22.0 (minor)

## [13.31.0] - 2026-11-15

### Dependencies
- **ch.admin.bit.jeap.jme:jme-spring-boot-integration-test**: 8.9.0 → 8.10.0 (minor)

## [13.30.0] - 2026-11-14

### Dependencies
- **ch.admin.bit.jeap.jme:jme-spring-boot-integration-test**: 8.8.0 → 8.9.0 (minor)

## [13.29.0] - 2026-11-13

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 41.36.0 → 41.37.0 (minor)

## [13.28.0] - 2026-11-12

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 41.35.0 → 41.36.0 (minor)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-instance**: 12.20.0 → 12.21.0 (minor)
- **ch.admin.bit.jeap:jeap-oauth-mock-server**: 11.16.0 → 11.17.0 (minor)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-test**: 12.20.0 → 12.21.0 (minor)

## [13.27.0] - 2026-11-10

### Added

- The Swagger UI of the demo services lists their REST APIs.
- The REST endpoints of the demo services log their calls on DEBUG in local runs.
- IntelliJ run configurations for the demo services and `jme-reaction-observer-auth-scs`.

### Dependencies
- **ch.admin.bit.jeap:jeap-reaction-observer-service-instance**: 12.19.0 → 12.20.0 (minor)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-test**: 12.18.0 → 12.20.0 (minor)

## [13.26.0] - 2026-11-10

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 41.34.0 → 41.35.0 (minor)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-instance**: 12.17.2 → 12.19.0 (minor)

## [13.25.0] - 2026-11-10

### Dependencies
- **ch.admin.bit.jeap:jeap-reaction-observer-service-instance**: 12.17.2 → 12.18.0 (minor)
- **ch.admin.bit.jeap:jeap-oauth-mock-server**: 11.15.2 → 11.16.0 (minor)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-test**: 12.17.2 → 12.18.0 (minor)

## [13.24.0] - 2026-11-09

- The example is now published to Maven Central, except for the executable `jme-reaction-observer-service`.

## [13.23.0] - 2026-11-08

### Dependencies
- **ch.admin.bit.jeap.jme:jme-spring-boot-integration-test**: 8.7.2 → 8.8.0 (minor)

## [13.22.1] - 2026-11-06

- The Changes section in the README.md has been moved to the end of the file.

## [13.22.0] - 2026-11-06

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 41.33.0 → 41.34.0 (minor)

## [13.21.0] - 2026-11-05

### Added

- Demo system of five services whose reactions the Reaction Observer Service observes: `jme-ros-order-service`
  (consumer with the Reaction Observer Library), `jme-ros-partner-service` (provider with the Reaction Observer library and the
  transactional outbox), `jme-ros-header-only`, `jme-ros-no-messaging` and `jme-ros-external` (without the
  Reaction Observer library). The services publish the new `JmeRos*` message types of the JME message type registry.
- End-to-end test `DemoSystemIT` verifying what the Reaction Observer Service sees of the chains of the demo system.

### Changed

- The Reaction Observer Service of the example rebuilds its graph every 10 seconds, so that tests and demos see the
  current graph without a restart.

## [13.20.0] - 2026-11-05

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 41.31.0 → 41.33.0 (minor)

## [13.19.0] - 2026-11-04

### Changed

- Enable strict audience validation (`strict-audience-validation: "on"`) with explicit resource IDs `https://resources.jme.admin.ch/jme/<name>` for `jme-reaction-observer-service`.
- The OAuth mock server issues the matching token audiences and checks the audience on token introspection.

## [13.18.0] - 2026-11-04

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 41.30.0 → 41.31.0 (minor)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-instance**: 12.17.1 → 12.17.2 (patch)
- **ch.admin.bit.jeap:jeap-oauth-mock-server**: 11.15.1 → 11.15.2 (patch)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-test**: 12.17.1 → 12.17.2 (patch)

## [13.17.0] - 2026-11-03

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 41.29.1 → 41.30.0 (minor)

## [13.16.2] - 2026-11-02

### Dependencies
- **ch.admin.bit.jeap:jeap-reaction-observer-service-instance**: 12.17.0 → 12.17.1 (patch)
- **ch.admin.bit.jeap.jme:jme-spring-boot-integration-test**: 8.7.1 → 8.7.2 (patch)
- **ch.admin.bit.jeap:jeap-oauth-mock-server**: 11.15.0 → 11.15.1 (patch)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-test**: 12.17.0 → 12.17.1 (patch)

## [13.16.1] - 2026-10-30

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 41.29.0 → 41.29.1 (patch)
- **ch.admin.bit.jeap.jme:jme-spring-boot-integration-test**: 8.7.0 → 8.7.1 (patch)

## [13.16.0] - 2026-10-29

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 41.27.0 → 41.29.0 (minor)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-instance**: 12.16.0 → 12.17.0 (minor)
- **ch.admin.bit.jeap.jme:jme-spring-boot-integration-test**: 8.6.0 → 8.7.0 (minor)
- **ch.admin.bit.jeap:jeap-oauth-mock-server**: 11.14.0 → 11.15.0 (minor)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-test**: 12.16.0 → 12.17.0 (minor)

## [13.15.0] - 2026-10-28

### Changed
- The REST API is called with OAuth2 bearer tokens of the new OAuth mock server module
  `jme-reaction-observer-auth-scs`, because jeap-reaction-observer-service 12.14.0 removed HTTP Basic
  authentication. The HTTP Basic users are removed from the configuration.

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 41.24.0 → 41.27.0 (minor)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-instance**: 12.13.0 → 12.16.0 (minor)
- **ch.admin.bit.jeap.jme:jme-spring-boot-integration-test**: 8.5.0 → 8.6.0 (minor)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-test**: 12.13.0 → 12.16.0 (minor)

## [13.14.0] - 2026-10-27

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 41.23.0 → 41.24.0 (minor)

## [13.13.0] - 2026-10-22

### Dependencies
- **ch.admin.bit.jeap:jeap-reaction-observer-service-instance**: 12.12.0 → 12.13.0 (minor)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-test**: 12.12.0 → 12.13.0 (minor)

## [13.12.0] - 2026-10-21

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 41.22.0 → 41.23.0 (minor)
- **ch.admin.bit.jeap.jme:jme-spring-boot-integration-test**: 8.4.0 → 8.5.0 (minor)

## [13.11.0] - 2026-10-19

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 41.21.0 → 41.22.0 (minor)
- **ch.admin.bit.jeap.jme:jme-spring-boot-integration-test**: 8.3.1 → 8.4.0 (minor)

## [13.10.0] - 2026-10-18

### Dependencies
- **ch.admin.bit.jeap:jeap-reaction-observer-service-instance**: 12.11.0 → 12.12.0 (minor)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-test**: 12.11.0 → 12.12.0 (minor)

## [13.9.0] - 2026-10-15

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 41.20.0 → 41.21.0 (minor)

## [13.8.0] - 2026-10-14

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 41.19.0 → 41.20.0 (minor)
- **ch.admin.bit.jeap.jme:jme-spring-boot-integration-test**: 8.3.0 → 8.3.1 (patch)

## [13.7.0] - 2026-10-12

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 41.17.1 → 41.19.0 (minor)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-instance**: 12.9.0 → 12.11.0 (minor)
- **ch.admin.bit.jeap.jme:jme-spring-boot-integration-test**: 8.2.0 → 8.3.0 (minor)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-test**: 12.9.0 → 12.11.0 (minor)

## [13.6.0] - 2026-10-07

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 41.17.0 → 41.17.1 (patch)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-instance**: 12.8.0 → 12.9.0 (minor)
- **ch.admin.bit.jeap.jme:jme-spring-boot-integration-test**: 8.1.3 → 8.2.0 (minor)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-test**: 12.8.0 → 12.9.0 (minor)

## [13.5.0] - 2026-10-05

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 41.14.0 → 41.17.0 (minor)

## [13.4.0] - 2026-10-02

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 41.11.0 → 41.14.0 (minor)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-instance**: 12.6.0 → 12.8.0 (minor)
- **ch.admin.bit.jeap.jme:jme-spring-boot-integration-test**: 8.1.0 → 8.1.3 (patch)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-test**: 12.6.0 → 12.8.0 (minor)

## [13.3.0] - 2026-09-28

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 41.10.0 → 41.11.0 (minor)

## [13.2.0] - 2026-09-27

### Dependencies
- **ch.admin.bit.jeap:jeap-reaction-observer-service-instance**: 12.5.0 → 12.6.0 (minor)
- **ch.admin.bit.jeap.jme:jme-spring-boot-integration-test**: 8.0.0 → 8.1.0 (minor)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-test**: 12.5.0 → 12.6.0 (minor)

## [13.1.0] - 2026-09-24

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 41.9.0 → 41.10.0 (minor)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-instance**: 12.4.0 → 12.5.0 (minor)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-test**: 12.4.0 → 12.5.0 (minor)

## [13.0.0] - 2026-09-23

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 41.8.0 → 41.9.0 (minor)
- **ch.admin.bit.jeap.jme:jme-spring-boot-integration-test**: 7.0.0 → 8.0.0 (major)

## [12.1.0] - 2026-09-22

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 41.7.0 → 41.8.0 (minor)

## [12.0.0] - 2026-09-20

### Dependencies
- **ch.admin.bit.jeap.jme:jme-spring-boot-integration-test**: 6.7.0 → 7.0.0 (major)

## [11.3.0] - 2026-09-17

### Dependencies
- **ch.admin.bit.jeap.jme:jme-spring-boot-integration-test**: 6.6.1 → 6.7.0 (minor)

## [11.2.0] - 2026-09-17

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 41.5.1 → 41.7.0 (minor)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-instance**: 12.3.0 → 12.4.0 (minor)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-test**: 12.3.0 → 12.4.0 (minor)

## [11.1.0] - 2026-09-16

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 41.3.0 → 41.5.1 (minor)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-instance**: 12.2.0 → 12.3.0 (minor)
- **ch.admin.bit.jeap.jme:jme-spring-boot-integration-test**: 6.6.0 → 6.6.1 (patch)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-test**: 12.2.0 → 12.3.0 (minor)

## [11.0.0] - 2026-09-15

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 41.2.0 → 41.3.0 (minor)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-instance**: 11.1.1 → 12.2.0 (major)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-test**: 11.1.1 → 12.2.0 (major)

## [10.3.0] - 2026-09-14

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 41.1.0 → 41.2.0 (minor)

## [10.2.0] - 2026-09-13

### Dependencies
- **ch.admin.bit.jeap.jme:jme-spring-boot-integration-test**: 6.5.0 → 6.6.0 (minor)

## [10.1.0] - 2026-09-12

### Dependencies
- **ch.admin.bit.jeap.jme:jme-spring-boot-integration-test**: 6.4.1 → 6.5.0 (minor)

## [10.0.0] - 2026-09-11

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 40.13.0 → 41.1.0 (major)
- **ch.admin.bit.jeap.jme:jme-spring-boot-integration-test**: 6.4.0 → 6.4.1 (patch)

## [9.1.0] - 2026-09-10

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 40.11.0 → 40.13.0 (minor)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-instance**: 11.1.0 → 11.1.1 (patch)
- **ch.admin.bit.jeap.jme:jme-spring-boot-integration-test**: 6.3.0 → 6.4.0 (minor)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-test**: 11.1.0 → 11.1.1 (patch)

## [9.0.0] - 2026-09-09

### Changed
- The service now configures an authorization server and a system name
  (`jeap.security.oauth2.resourceserver.*`), which jeap-reaction-observer-service requires as of 11.0.0 - an
  instance without them refuses to start. The issuer points at a local jEAP OAuth mock server; the JWKS is
  only fetched once a request carries a bearer token, so the local run and the integration tests keep working
  over HTTP Basic with no mock running.

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 40.10.1 → 40.11.0 (minor)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-instance**: 10.3.0 → 11.1.0 (major)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-test**: 10.3.0 → 11.1.0 (major)

## [8.3.1] - 2026-09-08

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 40.10.0 → 40.10.1 (patch)

## [8.3.0] - 2026-09-07

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 40.9.2 → 40.10.0 (minor)

## [8.2.0] - 2026-09-06

### Dependencies
- **ch.admin.bit.jeap:jeap-reaction-observer-service-instance**: 10.2.0 → 10.3.0 (minor)
- **ch.admin.bit.jeap.jme:jme-spring-boot-integration-test**: 6.2.2 → 6.3.0 (minor)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-test**: 10.2.0 → 10.3.0 (minor)

## [8.1.1] - 2026-09-04

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 40.9.0 → 40.9.2 (patch)
- **ch.admin.bit.jeap.jme:jme-spring-boot-integration-test**: 6.2.1 → 6.2.2 (patch)

## [8.1.0] - 2026-09-03

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 40.7.0 → 40.9.0 (minor)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-instance**: 10.1.0 → 10.2.0 (minor)
- **ch.admin.bit.jeap.jme:jme-spring-boot-integration-test**: 6.2.0 → 6.2.1 (patch)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-test**: 10.1.0 → 10.2.0 (minor)

## [8.0.0] - 2026-09-02

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 40.6.0 → 40.7.0 (minor)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-instance**: 9.4.0 → 10.1.0 (major)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-test**: 9.4.0 → 10.1.0 (major)

## [7.8.0] - 2026-09-01

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 40.5.1 → 40.6.0 (minor)

## [7.7.0] - 2026-08-31

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 40.5.0 → 40.5.1 (patch)
- **ch.admin.bit.jeap.jme:jme-spring-boot-integration-test**: 6.1.0 → 6.2.0 (minor)

## [7.6.0] - 2026-08-28

### Dependencies
- **ch.admin.bit.jeap:jeap-reaction-observer-service-instance**: 9.3.0 → 9.4.0 (minor)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-test**: 9.3.0 → 9.4.0 (minor)

## [7.5.0] - 2026-08-28

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 40.4.0 → 40.5.0 (minor)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-instance**: 9.2.0 → 9.3.0 (minor)
- **ch.admin.bit.jeap.jme:jme-spring-boot-integration-test**: 6.0.1 → 6.1.0 (minor)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-test**: 9.2.0 → 9.3.0 (minor)

## [7.4.0] - 2026-08-27

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 40.2.0 → 40.4.0 (minor)

## [7.3.0] - 2026-08-26

### Dependencies
- **ch.admin.bit.jeap:jeap-reaction-observer-service-instance**: 9.1.0 → 9.2.0 (minor)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-test**: 9.1.0 → 9.2.0 (minor)

## [7.2.0] - 2026-08-25

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 40.1.0 → 40.2.0 (minor)

## [7.1.0] - 2026-08-24

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 40.0.0 → 40.1.0 (minor)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-instance**: 9.0.0 → 9.1.0 (minor)
- **ch.admin.bit.jeap.jme:jme-spring-boot-integration-test**: 6.0.0 → 6.0.1 (patch)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-test**: 9.0.0 → 9.1.0 (minor)

## [7.0.0] - 2026-08-21

### Dependencies
- **ch.admin.bit.jeap:jeap-reaction-observer-service-instance**: 8.1.0 → 9.0.0 (major)
- **ch.admin.bit.jeap.jme:jme-spring-boot-integration-test**: 5.15.0 → 6.0.0 (major)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-test**: 8.1.0 → 9.0.0 (major)

## [6.0.0] - 2026-08-20

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 39.5.0 → 40.0.0 (major)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-instance**: 8.0.0 → 8.1.0 (minor)
- **ch.admin.bit.jeap.jme:jme-spring-boot-integration-test**: 5.14.0 → 5.15.0 (minor)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-test**: 8.0.0 → 8.1.0 (minor)

## [5.2.0] - 2026-08-19

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 39.3.0 → 39.5.0 (minor)
- **ch.admin.bit.jeap.jme:jme-spring-boot-integration-test**: 5.13.0 → 5.14.0 (minor)

## [5.1.0] - 2026-08-18

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 39.0.1 → 39.3.0 (minor)
- **ch.admin.bit.jeap.jme:jme-spring-boot-integration-test**: 5.12.0 → 5.13.0 (minor)

## [5.0.0] - 2026-08-16

### Dependencies
- **ch.admin.bit.jeap:jeap-reaction-observer-service-instance**: 7.4.0 → 8.0.0 (major)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-test**: 7.4.0 → 8.0.0 (major)

## [4.0.1] - 2026-08-14

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 39.0.0 → 39.0.1 (patch)

## [4.0.0] - 2026-08-13

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 38.3.0 → 39.0.0 (major)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-instance**: 7.3.0 → 7.4.0 (minor)
- **ch.admin.bit.jeap.jme:jme-spring-boot-integration-test**: 5.9.1 → 5.12.0 (minor)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-test**: 7.3.0 → 7.4.0 (minor)

## [3.5.0] - 2026-08-11

### Dependencies
- **ch.admin.bit.jeap:jeap-reaction-observer-service-instance**: 7.2.0 → 7.3.0 (minor)
- **ch.admin.bit.jeap.jme:jme-spring-boot-integration-test**: 5.9.0 → 5.9.1 (patch)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-test**: 7.2.0 → 7.3.0 (minor)

## [3.4.0] - 2026-08-10

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 38.1.0 → 38.3.0 (minor)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-instance**: 7.1.0 → 7.2.0 (minor)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-test**: 7.1.0 → 7.2.0 (minor)

## [3.3.0] - 2026-08-09

### Dependencies
- **ch.admin.bit.jeap.jme:jme-spring-boot-integration-test**: 5.8.1 → 5.9.0 (minor)

## [3.2.0] - 2026-08-05

### Dependencies
- Updated dependencies

## [3.1.0] - 2026-08-02

### Dependencies
- **ch.admin.bit.jeap:jeap-reaction-observer-service-instance**: 7.0.0 → 7.0.1 (patch)
- **ch.admin.bit.jeap.jme:jme-spring-boot-integration-test**: 5.7.5 → 5.8.0 (minor)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-test**: 7.0.0 → 7.0.1 (patch)

## [3.0.1] - 2026-07-30

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 38.0.0 → 38.0.1 (patch)

## [3.0.0] - 2026-07-29

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 37.7.0 → 38.0.0 (major)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-instance**: 6.3.0 → 7.0.0 (major)
- **ch.admin.bit.jeap.jme:jme-spring-boot-integration-test**: 5.7.4 → 5.7.5 (patch)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-test**: 6.3.0 → 7.0.0 (major)

## [2.3.0] - 2026-07-28

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 37.6.0 → 37.7.0 (minor)

## [2.2.0] - 2026-07-26

### Dependencies
- **ch.admin.bit.jeap:jeap-reaction-observer-service-instance**: 6.2.0 → 6.3.0 (minor)
- **ch.admin.bit.jeap.jme:jme-spring-boot-integration-test**: 5.7.3 → 5.7.4 (patch)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-test**: 6.2.0 → 6.3.0 (minor)

## [2.1.0] - 2026-07-24

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 37.5.0 → 37.6.0 (minor)

## [2.0.1] - 2026-07-23

### Dependencies
- **ch.admin.bit.jeap.jme:jme-spring-boot-integration-test**: 5.7.2 → 5.7.3 (patch)

## [2.0.0] - 2026-07-23

### Dependencies
- **ch.admin.bit.jeap:jeap-spring-boot-parent**: 36.10.0 → 37.5.0 (major)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-instance**: 5.5.0 → 6.2.0 (major)
- **ch.admin.bit.jeap.jme:jme-spring-boot-integration-test**: 5.7.0 → 5.7.2 (patch)
- **commons-io:commons-io**: 2.19.0 → 2.22.0 (minor)
- **ch.admin.bit.jeap:jeap-reaction-observer-service-test**: 5.5.0 → 6.2.0 (major)

## [1.0.0] - 2026-07-20

### Added
- Initial open source release of jme-reaction-observer-service
