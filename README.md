
# PHSA-LRA-SmartFHIR-Patient-Summary-API

## Overview
The **PHSA-LRA-SmartFHIR-Patient-Summary-API** is a Java 17 Spring Boot application that supports the frontend **PHSA-LRA-SmartFHIR-Patient-Summary** app by providing RESTful endpoints for patient summary data management. The API is built using Maven and exposes endpoints for retrieving patient data, generating PDFs, and creating FHIR bundles based on patient summary responses.

## Requirements
To run the API locally, ensure the following:
- **Java 17** is installed.
- **Maven** is installed to build and package the application.

## Setup and Installation
Follow these steps to set up and run the API locally:

1. Clone the repository:
   ```bash
   git clone https://github.com/your-repo/phsa-lra-smartfhir-patient-summary-api.git
   cd phsa-lra-smartfhir-patient-summary-api
   ```

2. Build the application using Maven:
   ```bash
   mvn clean install
   ```

3. Run the Spring Boot application:
   ```bash
   mvn spring-boot:run
   ```

4. Alternatively, package the application and run the generated jar:
   ```bash
   mvn package
   java -jar target/phsa-lra-smartfhir-patient-summary-api.jar
   ```

## API Endpoints

### Get Patient Summary Data
Retrieve patient summary data for a given `patientId`.
- **Endpoint**: `GET /api/patient/{patientId}`
- **Authorization**: Bearer token required in the `Authorization` header.
- **Response**: `PatientSummaryResponse` in JSON format.

### Generate Patient Summary PDF
Generate a PDF of the patient summary in either landscape or portrait orientation.
- **Endpoint**: `POST /api/patient/generate-pdf`
- **Request Body**: `PatientSummaryResponse` object.
- **Request Parameter**: `orientation` (LANDSCAPE or PORTRAIT).
- **Response**: PDF file in binary format.

### Generate FHIR Bundle
Generate a FHIR bundle for the provided `PatientSummaryResponse`.
- **Endpoint**: `POST /api/patient/generate-fhir-bundle`
- **Request Body**: `PatientSummaryResponse` object.
- **Authorization**: Bearer token required in the `Authorization` header.
- **Response**: FHIR Bundle in JSON format.

## Authentication
The API requires OAuth2 authentication. A valid bearer token must be included in the `Authorization` header for requests to the patient summary and FHIR bundle generation endpoints.
