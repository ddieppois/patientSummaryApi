package com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices;

import ca.uhn.fhir.context.FhirContext;
import ca.uhn.fhir.rest.client.api.IGenericClient;
import ca.uhn.fhir.rest.client.api.ServerValidationModeEnum;
import ca.uhn.fhir.rest.client.interceptor.BearerTokenAuthInterceptor;
import ca.uhn.fhir.rest.client.interceptor.LoggingInterceptor;
import com.phsa.phsalrasmartfhirpatientsummaryapi.configuration.EmrFhirProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hl7.fhir.r4.model.*;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmrResourcesRequestService {

    private final EmrFhirProperties emrFhirProperties;
    private final FhirContext fhirContext;

    private IGenericClient getFhirClient(String authorizationHeader) {
        IGenericClient client = fhirContext.newRestfulGenericClient(emrFhirProperties.getServerBaseUrl());
        fhirContext.getRestfulClientFactory().setServerValidationMode(ServerValidationModeEnum.NEVER);
        String token = authorizationHeader.replace("Bearer ", "");
        client.registerInterceptor(new BearerTokenAuthInterceptor(token));
        return client;
    }

    public Patient getPatientResource(String patientId, String authorizationHeader) {
        try {
            return getFhirClient(authorizationHeader)
                    .read()
                    .resource(Patient.class)
                    .withId(patientId)
                    .execute();
        } catch (ca.uhn.fhir.rest.server.exceptions.BaseServerResponseException e) {
            log.error("FHIR server returned error: {} - {}", e.getStatusCode(), e.getResponseBody());
            throw e;
        } catch (Exception e) {
            log.error("Unexpected error occurred: {}", e.getMessage());
            throw e;
        }
    }


    public Practitioner getPractitionerResource(String practitionerId, String authorizationHeader) {
        return getFhirClient(authorizationHeader)
                .read()
                .resource(Practitioner.class)
                .withId(practitionerId)
                .execute();
    }

    public Condition getConditionResource(String conditionId, String authorizationHeader) {
        return getFhirClient(authorizationHeader)
                .read()
                .resource(Condition.class)
                .withId(conditionId)
                .execute();
    }

    public Procedure getProcedureResource(String procedureId, String authorizationHeader) {
        return getFhirClient(authorizationHeader)
                .read()
                .resource(Procedure.class)
                .withId(procedureId)
                .execute();
    }

    public MedicationStatement getMedicationStatementResource(String medicationStatementId, String authorizationHeader) {
        return getFhirClient(authorizationHeader)
                .read()
                .resource(MedicationStatement.class)
                .withId(medicationStatementId)
                .execute();
    }

    public AllergyIntolerance getAllergyIntoleranceResource(String allergyIntoleranceId, String authorizationHeader) {
        return getFhirClient(authorizationHeader)
                .read()
                .resource(AllergyIntolerance.class)
                .withId(allergyIntoleranceId)
                .execute();
    }
}
