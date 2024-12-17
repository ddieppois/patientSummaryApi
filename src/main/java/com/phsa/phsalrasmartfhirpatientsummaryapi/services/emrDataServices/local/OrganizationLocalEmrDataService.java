package com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices.local;

import com.fasterxml.jackson.databind.JsonNode;
import com.phsa.phsalrasmartfhirpatientsummaryapi.configuration.EmrFhirProperties;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.OrganizationData;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices.AbstractEmrDataService;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices.EmrDataService;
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

@Service
@Slf4j
public class OrganizationLocalEmrDataService extends AbstractEmrDataService implements EmrDataService {

    public OrganizationLocalEmrDataService(EmrFhirProperties emrFhirProperties, RestTemplate restTemplate) {
        super(emrFhirProperties, restTemplate);
    }

    @Override
    public void processData(PatientSummaryResponse patientSummaryResponse, String authorizationHeader) {
        String organizationId = patientSummaryResponse.getManagingOrganizationId();
        if (organizationId == null || organizationId.isEmpty()) {
            log.warn("No managing organization ID found for patient");
            return;
        }

        String fullUrl = emrFhirProperties.getServerBaseUrl()
                + emrFhirProperties.getOrganizationEndpoint() + "/" + organizationId;
        log.info("Requesting organization data from URL: {}", fullUrl);

        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", authorizationHeader);
        HttpEntity<String> entity = new HttpEntity<>(headers);

        try {
            ResponseEntity<String> response = restTemplate.exchange(fullUrl, HttpMethod.GET, entity, String.class);
            OrganizationData organizationData = mapResponseToOrganizationData(response.getBody(), organizationId);
            patientSummaryResponse.setOrganizationData(organizationData);

        } catch (HttpClientErrorException | HttpServerErrorException e) {
            log.error("HTTP error occurred: {} - {}", e.getStatusCode(), e.getResponseBodyAsString());
        } catch (RestClientException e) {
            log.error("Error occurred while making REST call: {}", e.getMessage());
        } catch (Exception e) {
            log.error("An unexpected error occurred: {}", e.getMessage());
        }
    }

    private OrganizationData mapResponseToOrganizationData(String response, String organizationId) {
        OrganizationData organizationData = new OrganizationData();

        try {
            // Map Organization ID
            organizationData.setOrganizationId(organizationId);

            JsonNode rootNode = objectMapper.readTree(response);

            // Map Organization Name
            organizationData.setName(rootNode.path("name").asText());

            // Map Type of Organization
            JsonNode typeNode = rootNode.path("type");
            if (typeNode.isArray() && !typeNode.isEmpty()) {
                JsonNode codingNode = typeNode.get(0).path("coding");
                if (codingNode.isArray() && !codingNode.isEmpty()) {
                    organizationData.setTypeOfOrganization(codingNode.get(0).path("display").asText());
                } else {
                    organizationData.setTypeOfOrganization(typeNode.get(0).path("text").asText());
                }
            }

            // Map Telecom: Phone and Email
            JsonNode telecomArray = rootNode.path("telecom");
            if (telecomArray.isArray()) {
                for (JsonNode telecomNode : telecomArray) {
                    String system = telecomNode.path("system").asText();
                    String value = telecomNode.path("value").asText();

                    if ("phone".equals(system)) {
                        organizationData.setPhone(value);
                    } else if ("email".equals(system)) {
                        organizationData.setEmail(value);
                    }
                }
            }

            // Map Address
            JsonNode addressArray = rootNode.path("address");
            if (addressArray.isArray() && !addressArray.isEmpty()) {
                JsonNode addressNode = addressArray.get(0);

                organizationData.setAddressLine(getAddressLine(addressNode));
                organizationData.setCity(addressNode.path("city").asText());
                organizationData.setState(addressNode.path("state").asText());
                organizationData.setPostalCode(addressNode.path("postalCode").asText());
                organizationData.setCountry(addressNode.path("country").asText());
            }

        } catch (Exception e) {
            log.error("Failed to map response to OrganizationData: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to map response to OrganizationData", e);
        }

        return organizationData;
    }

    private String getAddressLine(JsonNode addressNode) {
        StringBuilder addressLineBuilder = new StringBuilder();
        JsonNode lineArray = addressNode.path("line");

        if (lineArray.isArray()) {
            for (JsonNode line : lineArray) {
                if (!line.asText().isEmpty()) {
                    if (addressLineBuilder.length() > 0) {
                        addressLineBuilder.append(", ");
                    }
                    addressLineBuilder.append(line.asText());
                }
            }
        }
        return addressLineBuilder.toString();
    }
}
