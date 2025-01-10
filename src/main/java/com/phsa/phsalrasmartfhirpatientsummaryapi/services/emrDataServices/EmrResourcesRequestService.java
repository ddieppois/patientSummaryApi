package com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices;

import ca.uhn.fhir.context.FhirContext;
import ca.uhn.fhir.rest.client.api.IGenericClient;
import ca.uhn.fhir.rest.client.api.ServerValidationModeEnum;
import ca.uhn.fhir.rest.client.interceptor.BearerTokenAuthInterceptor;
import ca.uhn.fhir.rest.client.interceptor.LoggingInterceptor;
import ca.uhn.fhir.rest.server.exceptions.BaseServerResponseException;
import com.phsa.phsalrasmartfhirpatientsummaryapi.configuration.EmrFhirProperties;
import com.phsa.phsalrasmartfhirpatientsummaryapi.exceptions.InvalidEmrResourceRequestException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hl7.fhir.r4.model.*;
import org.springframework.stereotype.Service;

import javax.annotation.Nullable;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmrResourcesRequestService {

    private final EmrFhirProperties emrFhirProperties;
    private final FhirContext fhirContext;

    private IGenericClient getFhirClient(@Nullable String authorizationHeader) {
        IGenericClient client = fhirContext.newRestfulGenericClient(emrFhirProperties.getServerBaseUrl());
        fhirContext.getRestfulClientFactory().setServerValidationMode(ServerValidationModeEnum.NEVER);
        client.registerInterceptor(new LoggingInterceptor(true));
        if (authorizationHeader != null) {
            String token = authorizationHeader.replace("Bearer ", "");
            client.registerInterceptor(new BearerTokenAuthInterceptor(token));
        }
        return client;
    }

    private <T> T executeWithExceptionHandling(ResourceRequest<T> request, String resourceId, String resourceType) {
        try {
            return request.execute();
        } catch (BaseServerResponseException ex) {
            log.error("Failed to fetch {} resource with ID {}: {}", resourceType, resourceId, ex.getMessage());
            throw new InvalidEmrResourceRequestException(
                    String.format("Failed to fetch %s resource with ID %s due to server error: %s", resourceType, resourceId, ex.getMessage()), ex);
        } catch (Exception ex) {
            log.error("An unexpected error occurred while fetching {} resource with ID {}: {}", resourceType, resourceId, ex.getMessage());
            throw new InvalidEmrResourceRequestException(
                    String.format("An unexpected error occurred while fetching %s resource with ID %s", resourceType, resourceId), ex);
        }
    }

    public Patient getPatientResource(String patientId, String authorizationHeader) {
        return executeWithExceptionHandling(
                () -> getFhirClient(authorizationHeader)
                        .read()
                        .resource(Patient.class)
                        .withId(patientId)
                        .execute(),
                patientId,
                "Patient"
        );
    }

    public Practitioner getPractitionerResource(String practitionerId, String authorizationHeader) {
        return executeWithExceptionHandling(
                () -> getFhirClient(authorizationHeader)
                        .read()
                        .resource(Practitioner.class)
                        .withId(practitionerId)
                        .execute(),
                practitionerId,
                "Practitioner"
        );
    }

    public Condition getConditionResource(String conditionId, String authorizationHeader) {
        return executeWithExceptionHandling(
                () -> getFhirClient(authorizationHeader)
                        .read()
                        .resource(Condition.class)
                        .withId(conditionId)
                        .execute(),
                conditionId,
                "Condition"
        );
    }

    public List<Condition> getConditionsForPatient(String patientId, String authorizationHeader) {
        return executeWithExceptionHandling(
                () -> getFhirClient(authorizationHeader)
                        .search()
                        .forResource(Condition.class)
                        .where(Condition.SUBJECT.hasId("Patient/" + patientId))
                        .returnBundle(Bundle.class)
                        .execute()
                        .getEntry().stream()
                        .map(entry -> (Condition) entry.getResource())
                        .collect(Collectors.toList()),
                patientId,
                "Condition"
        );
    }

    public Procedure getProcedureResource(String procedureId, String authorizationHeader) {
        return executeWithExceptionHandling(
                () -> getFhirClient(authorizationHeader)
                        .read()
                        .resource(Procedure.class)
                        .withId(procedureId)
                        .execute(),
                procedureId,
                "Procedure"
        );
    }

    public List<Procedure> getProceduresForPatient(String patientId, String authorizationHeader) {
        return executeWithExceptionHandling(
                () -> getFhirClient(authorizationHeader)
                        .search()
                        .forResource(Procedure.class)
                        .where(Procedure.SUBJECT.hasId("Patient/" + patientId))
                        .returnBundle(Bundle.class)
                        .execute()
                        .getEntry().stream()
                        .map(entry -> (Procedure) entry.getResource())
                        .collect(Collectors.toList()),
                patientId,
                "Procedure"
        );
    }

    public MedicationStatement getMedicationStatementResource(String medicationStatementId, String authorizationHeader) {
        return executeWithExceptionHandling(
                () -> getFhirClient(authorizationHeader)
                        .read()
                        .resource(MedicationStatement.class)
                        .withId(medicationStatementId)
                        .execute(),
                medicationStatementId,
                "MedicationStatement"
        );
    }

    public Immunization getImmunizationResource(String immunizationId, String authorizationHeader) {
        return executeWithExceptionHandling(
                () -> getFhirClient(authorizationHeader)
                        .read()
                        .resource(Immunization.class)
                        .withId(immunizationId)
                        .execute(),
                immunizationId,
                "Immunization"
        );
    }

    public List<MedicationStatement> getMedicationStatementsForPatient(String patientId, String authorizationHeader) {
        return executeWithExceptionHandling(
                () -> getFhirClient(authorizationHeader)
                        .search()
                        .forResource(MedicationStatement.class)
                        .where(MedicationStatement.SUBJECT.hasId("Patient/" + patientId))
                        .returnBundle(Bundle.class)
                        .execute()
                        .getEntry().stream()
                        .map(entry -> (MedicationStatement) entry.getResource())
                        .collect(Collectors.toList()),
                patientId,
                "MedicationStatement"
        );
    }

    public AllergyIntolerance getAllergyIntoleranceResource(String allergyIntoleranceId, String authorizationHeader) {
        return executeWithExceptionHandling(
                () -> getFhirClient(authorizationHeader)
                        .read()
                        .resource(AllergyIntolerance.class)
                        .withId(allergyIntoleranceId)
                        .execute(),
                allergyIntoleranceId,
                "AllergyIntolerance"
        );
    }

    public List<AllergyIntolerance> getAllergyIntolerancesForPatient(String patientId, String authorizationHeader) {
        return executeWithExceptionHandling(
                () -> getFhirClient(authorizationHeader)
                        .search()
                        .forResource(AllergyIntolerance.class)
                        .where(AllergyIntolerance.PATIENT.hasId("Patient/" + patientId))
                        .returnBundle(Bundle.class)
                        .execute()
                        .getEntry().stream()
                        .map(entry -> (AllergyIntolerance) entry.getResource())
                        .collect(Collectors.toList()),
                patientId,
                "AllergyIntolerance"
        );
    }

    public List<Immunization> getImmunizationsForPatient(String patientId, String authorizationHeader) {
        return executeWithExceptionHandling(
                () -> getFhirClient(authorizationHeader)
                        .search()
                        .forResource(Immunization.class)
                        .where(Immunization.PATIENT.hasId("Patient/" + patientId))
                        .returnBundle(Bundle.class)
                        .execute()
                        .getEntry().stream()
                        .map(entry -> (Immunization) entry.getResource())
                        .collect(Collectors.toList()),
                patientId,
                "Immunization"
        );
    }

    public List<Observation> getObservationsForPatient(String patientId, String authorizationHeader) {
        return executeWithExceptionHandling(
                () -> getFhirClient(authorizationHeader)
                        .search()
                        .forResource(Observation.class)
                        .where(Observation.PATIENT.hasId("Patient/" + patientId))
                        .returnBundle(Bundle.class)
                        .execute()
                        .getEntry().stream()
                        .map(entry -> (Observation) entry.getResource())
                        .collect(Collectors.toList()),
                patientId,
                "Observation"
        );
    }

    @FunctionalInterface
    private interface ResourceRequest<T> {
        T execute();
    }
}
