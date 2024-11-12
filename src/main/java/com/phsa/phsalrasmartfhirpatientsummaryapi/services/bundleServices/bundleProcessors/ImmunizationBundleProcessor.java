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

@Service
@Slf4j
public class ImmunizationBundleProcessor extends AbstractBundleProcessor implements BundleProcessors {

    @Value("${phsa.fhir.server.base.url}")
    private String serverBaseUrl;

    @Value("${phsa.fhir.endpoint.immunization}")
    private String immunizationEndpoint;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    public ImmunizationBundleProcessor(EmrResourcesRequestService emrResourcesRequestService) {
        super(emrResourcesRequestService);
        this.restTemplate = new RestTemplate();
        this.objectMapper = new ObjectMapper();
    }

    @Override
    public List<Bundle.BundleEntryComponent> processBundleResource(PatientSummaryResponse patientSummaryResponse, String authorizationHeader) {
        List<ImmunizationData> formImmunizationData = patientSummaryResponse.getImmunizationData();
        Set<String> formImmunizationIds = formImmunizationData.stream()
                .map(ImmunizationData::getImmunizationId)
                .filter(id -> id != null && !id.isEmpty())
                .collect(Collectors.toSet());

        List<Bundle.BundleEntryComponent> immunizationEntries = new ArrayList<>();

        // Retrieve immunizations from the remote server
        List<JsonNode> serverImmunizations = retrieveImmunizationData(patientSummaryResponse.getPatientDemographicData().getHealthNumber(),
                authorizationHeader);
        if (serverImmunizations != null) {
            for (JsonNode immunizationNode : serverImmunizations) {
                String immunizationId = immunizationNode.get("id").asText();

                if (formImmunizationIds.contains(immunizationId)) {
                    // Add existing immunization from server data
                    Immunization immunization = parseServerImmunization(immunizationNode);
                    immunizationEntries.add(new Bundle.BundleEntryComponent().setResource(immunization));
                }
            }
        }

        // Add new immunizations from the form that do not have an ID
        for (ImmunizationData newImmunizationData : formImmunizationData) {
            if (newImmunizationData.getImmunizationId() == null || newImmunizationData.getImmunizationId().isEmpty()) {
                Immunization immunization = createNewImmunizationResource(newImmunizationData, patientSummaryResponse.getPatientId());
                immunizationEntries.add(new Bundle.BundleEntryComponent().setResource(immunization));
            }
        }

        return immunizationEntries;
    }

    private List<JsonNode> retrieveImmunizationData(String patientPhn, String authorizationHeader) {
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

        // Example: Parse vaccineCode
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
        immunization.setPatient(new Reference("Patient/" + immunizationNode.path("patient").path("reference").asText()));

        return immunization;
    }

    private Immunization createNewImmunizationResource(ImmunizationData immunizationData, String patientId) {
        Immunization immunization = new Immunization();
        immunization.setStatus(Immunization.ImmunizationStatus.COMPLETED);

        // Set vaccine code
        immunization.getVaccineCode().setText(immunizationData.getAgent());

        // Set patient reference
        immunization.setPatient(new Reference("Patient/" + patientId));

        // Set occurrence date
        immunization.setOccurrence(new org.hl7.fhir.r4.model.DateTimeType(
                java.util.Date.from(immunizationData.getDateAdministered().atStartOfDay(ZoneId.systemDefault()).toInstant())
        ));

        return immunization;
    }

    private org.hl7.fhir.r4.model.DateTimeType parseOccurrenceDate(String occurrenceDate) {
        return new org.hl7.fhir.r4.model.DateTimeType(occurrenceDate);
    }
}
