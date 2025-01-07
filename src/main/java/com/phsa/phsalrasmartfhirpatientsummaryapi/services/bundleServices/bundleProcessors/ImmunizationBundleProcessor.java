package com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.bundleProcessors;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.ImmunizationData;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices.EmrResourcesRequestService;
import lombok.extern.slf4j.Slf4j;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Immunization;
import org.hl7.fhir.r4.model.Reference;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.BundleUtils.FULL_URL_BASE;
import static com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.BundleUtils.IMMUNIZATION_PROFILE_URL;

@Slf4j
@Service
public class ImmunizationBundleProcessor extends AbstractBundleProcessor implements BundleProcessors {

    @Value("${phsa.fhir.server.base.url}")
    private String serverBaseUrl;

    @Value("${phsa.fhir.endpoint.immunization}")
    private String immunizationEndpoint;

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    public ImmunizationBundleProcessor(EmrResourcesRequestService emrResourcesRequestService, RestTemplate restTemplate, ObjectMapper objectMapper) {
        super(emrResourcesRequestService);
        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    public List<Bundle.BundleEntryComponent> processBundleResource(PatientSummaryResponse patientSummaryResponse, String authorizationHeader) {
        if (patientSummaryResponse == null) {
            log.warn("PatientSummaryResponse is null. Returning empty list.");
            return new ArrayList<>();
        }

        if (patientSummaryResponse.getImmunizationData() == null || patientSummaryResponse.getImmunizationData().isEmpty()) {
            log.info("No immunization data provided in PatientSummaryResponse. Returning empty list.");
            return new ArrayList<>();
        }

        List<ImmunizationData> formImmunizationData = patientSummaryResponse.getImmunizationData();
        Set<String> formImmunizationIds = formImmunizationData.stream()
                .map(ImmunizationData::getImmunizationId)
                .filter(id -> id != null && !id.isEmpty())
                .collect(Collectors.toSet());

        List<Bundle.BundleEntryComponent> immunizationEntries = new ArrayList<>();

        String patientPhn = patientSummaryResponse.getPatientDemographicData() != null
                ? patientSummaryResponse.getPatientDemographicData().getHealthNumber()
                : null;

        if (patientPhn == null) {
            log.warn("Patient health number is null. Skipping server data retrieval.");
        } else {
            // Attempt to retrieve immunizations from the remote server
            List<JsonNode> serverImmunizations = retrieveImmunizationData(patientPhn, authorizationHeader);

            if (serverImmunizations != null) {
                for (JsonNode immunizationNode : serverImmunizations) {
                    try {
                        String immunizationId = immunizationNode.get("id").asText();
                        if (formImmunizationIds.contains(immunizationId)) {
                            Immunization immunization = parseServerImmunization(immunizationNode);
                            immunizationEntries.add(new Bundle.BundleEntryComponent()
                                    .setResource(immunization)
                                    .setFullUrl(FULL_URL_BASE + "Immunization/" + immunization.getId()));
                        }
                    } catch (Exception ex) {
                        log.error("Failed to parse immunization from server: {}", ex.getMessage());
                    }
                }
            }
        }

        // Add new immunizations from the form that do not have an ID
        int counter = 0;
        for (ImmunizationData newImmunizationData : formImmunizationData) {
            if (newImmunizationData.getImmunizationId() == null || newImmunizationData.getImmunizationId().isEmpty()) {
                Immunization immunization = createNewImmunizationResource(newImmunizationData, patientSummaryResponse.getPatientId(), counter++);
                immunizationEntries.add(new Bundle.BundleEntryComponent()
                        .setResource(immunization)
                        .setFullUrl(FULL_URL_BASE + "Immunization/" + immunization.getId()));
            }
        }

        return immunizationEntries;
    }

    private List<JsonNode> retrieveImmunizationData(String patientPhn, String authorizationHeader) {
        if (patientPhn == null || patientPhn.isEmpty()) {
            log.warn("Patient PHN is null or empty. Skipping server data retrieval.");
            return null;
        }

        String fullUrl = serverBaseUrl + immunizationEndpoint + "?patient=" + patientPhn;
        log.info("Requesting immunization data from URL: {}", fullUrl);

        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", authorizationHeader);
        HttpEntity<String> entity = new HttpEntity<>(headers);

        try {
            ResponseEntity<String> response = restTemplate.exchange(fullUrl, HttpMethod.GET, entity, String.class);
            JsonNode rootNode = objectMapper.readTree(response.getBody());
            return rootNode.path("entry").findValues("resource");
        } catch (RestClientException e) {
            log.error("Error occurred while making REST call: {}", e.getMessage());
        } catch (Exception e) {
            log.error("An unexpected error occurred: {}", e.getMessage());
        }
        return null;
    }

    private Immunization parseServerImmunization(JsonNode immunizationNode) {
        Immunization immunization = new Immunization();
        immunization.setId(immunizationNode.get("id").asText());

        // Parse vaccineCode
        JsonNode vaccineCode = immunizationNode.path("vaccineCode");
        if (vaccineCode.has("coding")) {
            vaccineCode.get("coding").forEach(codingNode -> {
                immunization.getVaccineCode().addCoding()
                        .setSystem(codingNode.get("system").asText())
                        .setCode(codingNode.get("code").asText())
                        .setDisplay(codingNode.get("display").asText());
            });
        }

        // Parse occurrence date
        immunization.setOccurrence(parseOccurrenceDate(immunizationNode.get("occurrenceDateTime").asText()));

        // Parse patient reference
        immunization.setPatient(new Reference(immunizationNode.path("patient").path("reference").asText()));

        return immunization;
    }

    private Immunization createNewImmunizationResource(ImmunizationData immunizationData, String patientId, int counter) {
        Immunization immunization = new Immunization();
        immunization.setId("Immunization-" + counter + "-" + patientId);
        immunization.getMeta().addProfile(IMMUNIZATION_PROFILE_URL);
        immunization.setStatus(Immunization.ImmunizationStatus.COMPLETED);

        immunization.getVaccineCode().setText(immunizationData.getAgent());
        immunization.setPatient(new Reference("Patient/" + patientId));
        immunization.setOccurrence(new org.hl7.fhir.r4.model.DateTimeType(java.util.Date.from(immunizationData.getDateAdministered().atStartOfDay(ZoneId.systemDefault()).toInstant())));

        return immunization;
    }

    private org.hl7.fhir.r4.model.DateTimeType parseOccurrenceDate(String occurrenceDate) {
        return new org.hl7.fhir.r4.model.DateTimeType(occurrenceDate);
    }
}
