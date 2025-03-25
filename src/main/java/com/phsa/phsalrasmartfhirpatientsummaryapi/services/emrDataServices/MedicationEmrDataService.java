package com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices;

import com.fasterxml.jackson.databind.JsonNode;
import com.phsa.phsalrasmartfhirpatientsummaryapi.configuration.EmrFhirProperties;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.MedicationData;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.MedicationStatementData;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.ValueSetData;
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

@Service
@Slf4j
public class MedicationEmrDataService extends AbstractEmrDataService implements EmrDataService {

    protected static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ISO_OFFSET_DATE_TIME;

    public MedicationEmrDataService(EmrFhirProperties emrFhirProperties, RestTemplate restTemplate) {
        super(emrFhirProperties, restTemplate);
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
            MedicationData medicationData = mapResponseToMedicationData(response.getBody());

            patientSummaryResponse.setMedicationData(medicationData);

        } catch (HttpClientErrorException | HttpServerErrorException e) {
            log.error("HTTP error occurred: {} - {}", e.getStatusCode(), e.getResponseBodyAsString());
        } catch (RestClientException e) {
            log.error("Error occurred while making REST call: {}", e.getMessage());
        } catch (Exception e) {
            log.error("An unexpected error occurred: {}", e.getMessage());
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
                            if (MEDICATION_STATEMENT_SYSTEM.equals(system)) {
                                medData.setDin(coding.path("code").asText());
                            }
                            // Optionally, set display if not already set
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
            throw new RuntimeException(e);
        }

        return medicationData;
    }


}
