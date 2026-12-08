# Illuminactivity

This is a desktop application that helps users understand their computer usage habits for applications they care about.
Users can set applications they care about as "tracked" applications and assign them categories to analyze trends for
groups of applications as well. Currently, the application is targeting a release on Windows desktops.

## Tech Stack

### Overview
- Frontend, backend, and persistence layer will all run locally on the user's computer in this "local-first" project!

### Backend
- The backend uses Java 25 and Spring Boot
- Spring Data JPA repositories are used as the abstraction to retrieve and save data to the persistence layer
  - Note that `/backend/src/main/resources/schema.sql` is used as the authoritative source for the database schema. Do not
  implement any solutions that dynamically create new SQL tables without seeking explicit approval from the developer
- Oshi library is used to retrieve process information from the OS
- JNA library is used to resolve the process running in the foreground

### Backend Testing
- JUnit 5 and Mockito are used for unit tests
- @DataJpaTest is used to test repository methods and for lightweight integration testing between a repository and the
service class that consumes the repository

### Persistence
- H2 is used as the database
  - In production, this project uses H2 through a file connection so data survives restarts
  - For testing, this project uses the default in-memory embedded H2 connection
- `/backend/src/main/resources/schema.sql` is used to set up all entity and relationship tables if they do not already exist
in the database

### Frontend
- The project has not reached this stage yet. Don't worry about it!

## Project and Code Guidelines
- Follow OOP design best practices
- Add javadoc headers to any new interface methods introduced
- Keep javadoc headers updated upon any changes to the method signature or behaviour
- Don't use magic numbers (hard-coded numbers) in any code. Store values in descriptively named variables
- Reduce coupling by relying on interface / abstractions rather than concrete implementations
  - As a concrete example, my project has `/backend/src/main/java/com/codingonapotato/illuminactivity/application/ApplicationService.java` which is a public interface
  which other services or rest controllers consume while the underlying implementation relies on `/backend/src/main/java/com/codingonapotato/illuminactivity/application/ApplicationServiceImpl.java`. This is an example of good decoupled design. 
- Passing unit tests are required for any solution unless the developer explicitly says to skip them for a task
- Follow RESTful API design principles

## Test Guidelines
- Prefer black box test cases based on specs and expected behaviour over white box tests for unit tests
- Within a test file, there should be nested test classes where each groups test cases for a particular method being tested  

## Project Structure
- `backend/` : Java 25 and Spring Boot backend
  - `src/main/java/com/codingonapotato/illuminactivity/` : Backend application code
    - `application/` : Application entities, repositories, and services
    - `category/` : Category entities, repositories, and services
    - `process/` : OS process integration
    - `tracker/` : Application tracking services
    - `usage/` : Usage entities, repositories, and services
  - `src/main/resources/` : Backend configuration and database setup
    - `application.properties`: Spring configuration for production
    - `schema.sql` : Authoritative database schema
  - `src/test/java/com/codingonapotato/illuminactivity/` : Backend tests, organized by feature package
  - `.mvn/` : Maven Wrapper configuration
- `frontend/` : Frontend. Ignore this for now.