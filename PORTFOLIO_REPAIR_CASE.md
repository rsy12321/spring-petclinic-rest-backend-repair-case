# Spring Boot REST API Backend Repair Case

This repository contains a scoped backend repair case based on the Apache-2.0 licensed Spring PetClinic REST project.

The upstream project itself was not authored by me. The portfolio work documented here focuses on reproducing, diagnosing, repairing, and verifying two backend defects.

## 1. Scope

### Authentication

- A newly created user could not authenticate.
- A protected request made with that new user returned HTTP 401.

### Entity Relationship

- Pet creation could not correctly persist the requested Owner relation.

This is a public technical repair case. It is not presented as a customer production incident or as authorship of the complete upstream application.

## 2. Root Causes

### Authentication

- Newly submitted passwords were persisted as plaintext.
- JDBC authentication used a `DelegatingPasswordEncoder`, creating an encoding mismatch for newly persisted users.
- The schema column was too short for the encoded password value.

### Entity Relationship

- `ownerId` was marked read-only in the request contract.
- The DTO-to-entity mapping did not map `ownerId` to the Pet's Owner relation.
- Pet creation did not perform the required Owner lookup and validation before persistence.

## 3. Repairs

- Added one shared `DelegatingPasswordEncoder` bean.
- Encoded new-user passwords before persistence.
- Configured JDBC authentication to use the same encoder.
- Increased the password column capacity in the HSQLDB, MySQL, and PostgreSQL schema files.
- Restored `ownerId` as a required Pet request field.
- Added Owner lookup and validation for Pet creation.
- Mapped `ownerId` to `owner.id` with MapStruct and persisted the validated relation.
- Added focused regression tests for authentication, valid Owner persistence, and unknown Owner rejection.

## 4. Verification

### Focused regression

- `3 / 3 passed`

### Full suite

- `183 / 183 passed`
- `0 failures`
- `0 errors`
- `0 skipped`

### Maven

- `clean verify -> BUILD SUCCESS`

### Runtime

The repair was accepted against the real Spring Boot application using its HSQLDB runtime profile:

- `POST /api/users -> 201`
- authenticated protected request -> `200`
- unauthenticated protected request -> `401`
- valid Pet creation -> `200`
- persisted Owner relation query -> `200`
- invalid Owner -> `404`
- orphan rows -> `0`

## 5. Scope Boundaries

This case does not claim completion of:

- Docker runtime acceptance
- Linux deployment
- JWT authentication
- Kubernetes
- production deployment
- external MySQL or PostgreSQL runtime migration

The MySQL and PostgreSQL schema files were adjusted as part of the password-field compatibility fix, while runtime acceptance for this case used HSQLDB.

## 6. Evidence

### Repair overview

![Repair overview](docs/portfolio/backend-repair-overview.png)

### HTTP acceptance

![HTTP acceptance](docs/portfolio/backend-repair-http.png)

### Regression and build verification

![Regression and build verification](docs/portfolio/backend-repair-tests.png)

### Raw runtime evidence

![Raw runtime evidence](docs/portfolio/backend-repair-runtime.png)

## 7. Upstream

- Upstream project: [Spring PetClinic REST](https://github.com/spring-petclinic/spring-petclinic-rest)
- License: Apache License 2.0
- Baseline used for this repair case: `10653f0a8ea4621b0b1ddfcf3964184ddc0e851e`

The original upstream license and attribution are preserved in this repository.
