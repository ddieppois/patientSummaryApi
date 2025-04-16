package com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices;

import com.fasterxml.jackson.databind.JsonNode;
import com.phsa.phsalrasmartfhirpatientsummaryapi.configuration.EmrFhirProperties;
import com.phsa.phsalrasmartfhirpatientsummaryapi.exceptions.InvalidEmrResourceRequestException;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.MedicationData;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.MedicationStatementData;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.ValueSetData;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices.context.PHSAContextTransform;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import static com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.BundleUtils.MEDICATION_STATEMENT_SYSTEM;
import static com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.BundleUtils.OSCAR_MEDICATION_STATEMENT_SYSTEM;

@Service
@Slf4j
public class MedicationEmrDataService extends AbstractEmrDataService implements EmrDataService {

    protected static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ISO_OFFSET_DATE_TIME;
    private final PHSAContextTransform contextTransform;

    public MedicationEmrDataService(EmrFhirProperties emrFhirProperties,
                                    RestTemplate restTemplate,
                                    PHSAContextTransform contextTransform) {
        super(emrFhirProperties, restTemplate);
        this.contextTransform = contextTransform;
    }

    @Override
    public void processData(PatientSummaryResponse patientSummaryResponse, String authorizationHeader) {
        String fullUrl = emrFhirProperties.getServerBaseUrl()
                + emrFhirProperties.getMedicationStatementEndpoint()
                + "?" + emrFhirProperties.getPatientParameter() + "=" + patientSummaryResponse.getPatientId();

        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", authorizationHeader);
        HttpEntity<String> entity = new HttpEntity<>(headers);

        try {
            ResponseEntity<String> response = restTemplate.exchange(fullUrl, HttpMethod.GET, entity, String.class);
            String rawEmrBundle = response.getBody();

            String transformedBundleJson = contextTransform.transformData(rawEmrBundle, authorizationHeader);

            MedicationData medicationData = mapResponseToMedicationData(transformedBundleJson);
            patientSummaryResponse.setMedicationData(medicationData);

        } catch (HttpClientErrorException | HttpServerErrorException e) {
            log.error("HTTP error occurred: {} - {}", e.getStatusCode(), e.getResponseBodyAsString());
            throw new InvalidEmrResourceRequestException("EMR server returned error", e);
        } catch (RestClientException e) {
            log.error("Error occurred while making REST call: {}", e.getMessage());
            throw new InvalidEmrResourceRequestException("REST client error", e);
        } catch (InvalidEmrResourceRequestException e) {
            log.error("Invalid EMR request: {}", e.getMessage(), e);
            throw e;
        } catch (Exception e) {
            log.error("Unexpected error occurred while processing medication data", e);
            throw new InvalidEmrResourceRequestException("Unexpected error while processing medication data", e);
        }
    }

    private MedicationData mapResponseToMedicationData(String response) {
        MedicationData medicationData = new MedicationData();
        List<MedicationStatementData> medicationStatementList = new ArrayList<>();

        try {
            JsonNode rootNode = objectMapper.readTree(response);
            JsonNode entries = rootNode.path("entry");

            if (entries.isArray()) {
                for (JsonNode entry : entries) {
                    JsonNode resource = entry.path("resource");
                    MedicationStatementData medData = new MedicationStatementData();

                    // Set basic ID and medication text
                    medData.setMedicationId(resource.path("id").asText());
                    JsonNode medConcept = resource.path("medicationCodeableConcept");
                    medData.setMedication(medConcept.path("text").asText());

                    // Extract DIN and display from coding array
                    JsonNode codingArray = medConcept.path("coding");
                    if (codingArray.isArray() && !codingArray.isEmpty()) {
                        for (JsonNode coding : codingArray) {
                            String system = coding.path("system").asText();
                            if (OSCAR_MEDICATION_STATEMENT_SYSTEM.equals(system)) {
                                medData.setDin(coding.path("code").asText());
                            }
                            if (medData.getDisplay() == null || medData.getDisplay().isEmpty()) {
                                medData.setDisplay(coding.path("display").asText());
                            }
                        }
                    }

                    // Safely extract dosage details (route, dose, unit, frequency)
                    JsonNode dosageArray = resource.path("dosage");
                    if (dosageArray.isArray() && !dosageArray.isEmpty()) {
                        JsonNode dosageFirst = dosageArray.get(0);

                        // Extract route from dosage.route.coding[0]
                        JsonNode routeCodings = dosageFirst.path("route").path("coding");
                        if (routeCodings.isArray() && !routeCodings.isEmpty()) {
                            medData.setRoute(routeCodings.get(0).path("display").asText());
                        }

                        // Extract dose and unit from dosage.doseAndRate[0].rateQuantity
                        JsonNode doseAndRateArray = dosageFirst.path("doseAndRate");
                        if (doseAndRateArray.isArray() && !doseAndRateArray.isEmpty()) {
                            JsonNode rateQuantity = doseAndRateArray.get(0).path("rateQuantity");
                            if (!rateQuantity.isMissingNode()) {
                                medData.setDose(rateQuantity.path("value").asDouble());
                                medData.setUnit(rateQuantity.path("unit").asText());
                            }
                        }
                    }

                    // Extract frequency from dosage[0].timing.code.coding[0]
                    JsonNode timing = resource.path("dosage").get(0).path("timing");
                    if (timing != null && !timing.isMissingNode()) {
                        JsonNode timingCodings = timing.path("code").path("coding");
                        if (timingCodings.isArray() && !timingCodings.isEmpty()) {
                            medData.setFrequency(timingCodings.get(0).path("display").asText());
                        }
                    }

                    // Map start and end dates from effectivePeriod
                    JsonNode effectivePeriod = resource.path("effectivePeriod");
                    if (effectivePeriod != null && !effectivePeriod.isMissingNode()) {
                        String startDate = effectivePeriod.path("start").asText();
                        String endDate = effectivePeriod.path("end").asText();
                        if (!startDate.isEmpty()) {
                            medData.setStartDate(LocalDate.parse(startDate, DATE_FORMATTER));
                        }
                        if (!endDate.isEmpty()) {
                            medData.setEndDate(LocalDate.parse(endDate, DATE_FORMATTER));
                        }
                    }

                    medicationStatementList.add(medData);
                }
            }

            medicationData.setMedicationStatementList(medicationStatementList);
        } catch (Exception e) {
            throw new InvalidEmrResourceRequestException("Failed to parse medication data from EMR response", e);
        }

        return medicationData;
    }
}
