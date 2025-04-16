package com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices;

import com.fasterxml.jackson.databind.JsonNode;
import com.phsa.phsalrasmartfhirpatientsummaryapi.configuration.EmrFhirProperties;
import com.phsa.phsalrasmartfhirpatientsummaryapi.exceptions.InvalidEmrResourceRequestException;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.PractitionerData;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.ValueSetData;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

@Service
@Slf4j
public class PractitionerEmrDataService extends AbstractEmrDataService implements EmrDataService {

    public PractitionerEmrDataService(EmrFhirProperties emrFhirProperties, RestTemplate restTemplate) {
        super(emrFhirProperties, restTemplate);
    }

    @Override
    public void processData(PatientSummaryResponse patientSummaryResponse, String authorizationHeader) {
        if (!StringUtils.isEmpty(patientSummaryResponse.getPractitionerId())) {
            String fullUrl = emrFhirProperties.getServerBaseUrl()
                    + emrFhirProperties.getPractitionerEndpoint() + "/" + patientSummaryResponse.getPractitionerId();

            HttpHeaders headers = new HttpHeaders();
            headers.set("Authorization", authorizationHeader);
            HttpEntity<String> entity = new HttpEntity<>(headers);

            PractitionerData practitionerData = new PractitionerData();
            practitionerData.setPractitionerId(patientSummaryResponse.getPractitionerId());

            try {
                ResponseEntity<String> response = restTemplate.exchange(fullUrl, HttpMethod.GET, entity, String.class);
                practitionerData = mapResponseToPractitionerData(response.getBody(), practitionerData);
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
                log.error("Unexpected error occurred while processing practitioner data", e);
                throw new InvalidEmrResourceRequestException("Unexpected error while processing practitioner data", e);
            }

            patientSummaryResponse.setPractitionerData(practitionerData);
        } else {
            log.error("No practitioner reference found for patient: {}", patientSummaryResponse.getPatientId());
        }
    }

    private PractitionerData mapResponseToPractitionerData(String response, PractitionerData practitionerData) {
        try {
            JsonNode rootNode = objectMapper.readTree(response);

            mapName(rootNode, practitionerData);
            mapQualification(rootNode, practitionerData);
            mapContactDetails(rootNode, practitionerData);
            mapAddress(rootNode, practitionerData);

            return practitionerData;
        } catch (Exception e) {
            throw new InvalidEmrResourceRequestException("Failed to map practitioner data from EMR response", e);
        }
    }

    private void mapName(JsonNode rootNode, PractitionerData practitionerData) {
        JsonNode nameArray = rootNode.path("name");
        for (JsonNode nameNode : nameArray) {
            String use = nameNode.path("use").asText();

            if ("official".equals(use)) {
                practitionerData.setLastName(nameNode.path("family").asText());
                practitionerData.setFirstName(nameNode.path("given").get(0).asText());
            }
        }
    }

    private void mapQualification(JsonNode rootNode, PractitionerData practitionerData) {
        JsonNode qualificationArray = rootNode.path("qualification");
        if (qualificationArray.isArray() && !qualificationArray.isEmpty()) {
            JsonNode qualificationNode = qualificationArray.get(0).path("code").path("coding").get(0);
            ValueSetData qualification = new ValueSetData();
            qualification.setSystem(qualificationNode.path("system").asText());
            qualification.setCode(qualificationNode.path("code").asText());
            qualification.setDisplay(qualificationNode.path("display").asText());
            practitionerData.setQualification(qualification);
        }
    }

    private void mapContactDetails(JsonNode rootNode, PractitionerData practitionerData) {
        JsonNode telecomArray = rootNode.path("telecom");
        for (JsonNode telecomNode : telecomArray) {
            String system = telecomNode.path("system").asText();
            String value = telecomNode.path("value").asText();
            String use = telecomNode.path("use").asText();

            if ("phone".equals(system) && "work".equals(use)) {
                practitionerData.setPhone(value);
            } else if ("phone".equals(system) && "home".equals(use)) {
                practitionerData.setAlternatePhone(value);
            } else if ("fax".equals(system)) {
                practitionerData.setFax(value);
            }
        }
    }

    private void mapAddress(JsonNode rootNode, PractitionerData practitionerData) {
        JsonNode addressArray = rootNode.path("address");

        if (addressArray.isArray() && !addressArray.isEmpty()) {
            JsonNode addressNode = addressArray.get(0);

            String line = addressNode.path("line").isArray() && !addressNode.path("line").isEmpty()
                    ? addressNode.path("line").get(0).asText("")
                    : "";
            String city = addressNode.path("city").asText("");
            String state = addressNode.path("state").asText("");
            String postalCode = addressNode.path("postalCode").asText("");
            String country = addressNode.path("country").asText("");

            practitionerData.setAddressLine(line);
            practitionerData.setCity(city);
            practitionerData.setState(state);
            practitionerData.setPostalCode(postalCode);
            practitionerData.setCountry(country);
        }
    }
}
