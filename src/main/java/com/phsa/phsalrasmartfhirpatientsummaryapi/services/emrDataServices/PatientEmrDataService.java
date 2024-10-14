package com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices;

import com.fasterxml.jackson.databind.JsonNode;
import com.phsa.phsalrasmartfhirpatientsummaryapi.configuration.EmrFhirProperties;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.PatientDemographicData;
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

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

@Service
@Slf4j
public class PatientEmrDataService extends AbstractEmrDataService implements EmrDataService {

    public PatientEmrDataService(EmrFhirProperties emrFhirProperties, RestTemplate restTemplate) {
        super(emrFhirProperties, restTemplate);
    }

    public void processData(PatientSummaryResponse patientSummaryResponse, String authorizationHeader) {
        String fullUrl = emrFhirProperties.getServerBaseUrl() + emrFhirProperties.getPatientEndpoint() + "/" + patientSummaryResponse.getPatientId();
        log.info("Requesting patient data from URL: {}", fullUrl);

        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", authorizationHeader);
        HttpEntity<String> entity = new HttpEntity<>(headers);

        PatientDemographicData patientDemographicData = new PatientDemographicData();
        patientDemographicData.setPatientId(patientSummaryResponse.getPatientId());

        try {
            ResponseEntity<String> response = restTemplate.exchange(fullUrl, HttpMethod.GET, entity, String.class);
            patientDemographicData = mapResponseToPatientData(response.getBody(), patientDemographicData);
        } catch (HttpClientErrorException | HttpServerErrorException e) {
            log.error("HTTP error occurred: {} - {}", e.getStatusCode(), e.getResponseBodyAsString());
        } catch (RestClientException e) {
            log.error("Error occurred while making REST call: {}", e.getMessage());
        } catch (Exception e) {
            log.error("An unexpected error occurred: {}", e.getMessage());
        }

        if (StringUtils.isNoneEmpty(patientDemographicData.getFamilyDoctorReference())) {
            patientSummaryResponse.setPractitionerId(patientDemographicData.getFamilyDoctorReference());
        } else if (StringUtils.isNoneEmpty(patientDemographicData.getDefaultDoctorReference())) {
            patientSummaryResponse.setPractitionerId(patientDemographicData.getDefaultDoctorReference());
        }

        patientSummaryResponse.setPatientFullName(patientDemographicData.getFirstName() + " " + patientDemographicData.getLastName());
        patientSummaryResponse.setPatientDemographicData(patientDemographicData);
    }

    private PatientDemographicData mapResponseToPatientData(String response, PatientDemographicData patientDemographicData) {
        try {
            JsonNode rootNode = objectMapper.readTree(response);

            mapNames(rootNode, patientDemographicData);
            mapPractitionerReferences(rootNode, patientDemographicData);
            mapHealthNumber(rootNode, patientDemographicData);
            mapDob(rootNode, patientDemographicData);
            mapGender(rootNode, patientDemographicData);
            mapAddress(rootNode, patientDemographicData);
            mapLanguageAndInterpreter(rootNode, patientDemographicData);
            mapTelecom(rootNode, patientDemographicData);
            mapFamilyContact(rootNode, patientDemographicData);
            mapNotes(rootNode, patientDemographicData);

            return patientDemographicData;

        } catch (Exception e) {
            throw new RuntimeException("Failed to map response to PatientData", e);
        }
    }

    private void mapNames(JsonNode rootNode, PatientDemographicData patientDemographicData) {
        JsonNode nameArray = rootNode.path("name");
        for (JsonNode nameNode : nameArray) {
            String use = nameNode.path("use").asText();

            if ("official".equals(use)) {
                patientDemographicData.setLastName(nameNode.path("family").asText());
                patientDemographicData.setFirstName(nameNode.path("given").get(0).asText());
            }

            if ("usual".equals(use)) {
                patientDemographicData.setNameUsed(nameNode.path("given").get(0).asText());
            }
        }

        if (patientDemographicData.getNameUsed() == null) {
            patientDemographicData.setNameUsed(patientDemographicData.getFirstName());
        }
    }

    private void mapPractitionerReferences(JsonNode rootNode, PatientDemographicData patientDemographicData) {
        JsonNode generalPractitionerArray = rootNode.path("generalPractitioner");
        boolean familyDoctorFound = false;

        for (JsonNode practitionerNode : generalPractitionerArray) {
            String reference = practitionerNode.path("reference").asText();
            String practitionerId = reference.replace("Practitioner/", "");

            JsonNode extensionArray = practitionerNode.path("extension");
            for (JsonNode extensionNode : extensionArray) {
                String url = extensionNode.path("url").asText();

                if ("https://apps.health/Patient/isFamilyDoctor".equals(url) && extensionNode.path("valueBoolean").asBoolean()) {
                    patientDemographicData.setFamilyDoctorReference(practitionerId);
                    familyDoctorFound = true;
                    break;
                }
            }

            if (familyDoctorFound) {
                break;
            }
        }

        if (!familyDoctorFound && !generalPractitionerArray.isEmpty()) {
            JsonNode firstPractitionerNode = generalPractitionerArray.get(0);
            String defaultPractitionerReference = firstPractitionerNode.path("reference").asText().replace("Practitioner/", "");
            patientDemographicData.setDefaultDoctorReference(defaultPractitionerReference);
        }
    }

    private void mapHealthNumber(JsonNode rootNode, PatientDemographicData patientDemographicData) {
        JsonNode identifierArray = rootNode.path("identifier");
        for (JsonNode identifierNode : identifierArray) {
            JsonNode typeNode = identifierNode.path("type");
            JsonNode codingArray = typeNode.path("coding");
            for (JsonNode codingNode : codingArray) {
                String code = codingNode.path("code").asText();
                if ("hin".equalsIgnoreCase(code)) {
                    String healthNumber = identifierNode.path("value").asText();
                    patientDemographicData.setHealthNumber(healthNumber);
                    return;
                }
            }
        }
    }

    private void mapDob(JsonNode rootNode, PatientDemographicData patientDemographicData) {
        String birthDate = rootNode.path("birthDate").asText();
        if (birthDate != null && !birthDate.isEmpty()) {
            patientDemographicData.setDob(LocalDate.parse(birthDate, DATE_FORMATTER));
        }
    }

    private void mapGender(JsonNode rootNode, PatientDemographicData patientDemographicData) {
        String gender = rootNode.path("gender").asText(null);
        if (gender == null || gender.isEmpty()) {
            patientDemographicData.setGender(null);
        } else {
            patientDemographicData.setGender(gender);
        }
    }


    private void mapAddress(JsonNode rootNode, PatientDemographicData patientDemographicData) {
        JsonNode addressArray = rootNode.path("address");

        // Check if the address array exists and has at least one entry
        if (addressArray.isArray() && !addressArray.isEmpty() && !addressArray.get(0).isNull()) {
            JsonNode addressNode = addressArray.get(0);

            // Use empty strings for missing fields
            String line = addressNode.path("line").isArray() && !addressNode.path("line").isEmpty()
                    ? addressNode.path("line").get(0).asText("")
                    : "";
            String city = addressNode.path("city").asText("");
            String state = addressNode.path("state").asText("");
            String postalCode = addressNode.path("postalCode").asText("");
            String country = addressNode.path("country").asText("");

            // Concatenate the address components
            String fullAddress = String.join(", ", line, city, state + " " + postalCode, country).replaceAll(", ,", ",").trim();

            // Only set the address if there's any meaningful content
            if (!fullAddress.isBlank()) {
                patientDemographicData.setAddress(fullAddress);
            }
        }
    }

    private void mapLanguageAndInterpreter(JsonNode rootNode, PatientDemographicData patientDemographicData) {
        JsonNode communicationArray = rootNode.path("communication");

        if (communicationArray.isArray() && !communicationArray.isEmpty()) {
            JsonNode communicationNode = communicationArray.get(0);

            // Set preferred language if it exists
            if (!communicationNode.isNull()) {
                patientDemographicData.setPreferredLanguage(communicationNode.path("language").path("text").asText(""));
            }
        }
    }


    private void mapTelecom(JsonNode rootNode, PatientDemographicData patientDemographicData) {
        JsonNode telecomArray = rootNode.path("telecom");

        if (telecomArray.isArray()) {
            for (JsonNode telecomNode : telecomArray) {
                if (telecomNode != null) {
                    String value = telecomNode.path("value").asText("");
                    String use = telecomNode.path("use").asText("");
                    String system = telecomNode.path("system").asText("");

                    if ("home".equals(use) && "phone".equals(system)) {
                        patientDemographicData.setHomePhone(value);
                    } else if ("mobile".equals(use) && "phone".equals(system)) {
                        patientDemographicData.setCellPhone(value);
                    } else if ("home".equals(use) && "email".equals(system)) {
                        patientDemographicData.setEmail(value);
                    }
                }
            }
        }
    }

    private void mapFamilyContact(JsonNode rootNode, PatientDemographicData patientDemographicData) {
        JsonNode contactArray = rootNode.path("contact");

        if (contactArray.isArray() && !contactArray.isEmpty()) {
            JsonNode contactNode = contactArray.get(0);

            if (contactNode != null) {
                patientDemographicData.setFamilyContact(contactNode.path("name").path("text").asText(""));

                if (contactNode.path("relationship").isArray() && !contactNode.path("relationship").isEmpty()) {
                    patientDemographicData.setRelationship(contactNode.path("relationship").get(0).path("text").asText(""));
                }

                JsonNode telecomArray = contactNode.path("telecom");
                if (telecomArray.isArray()) {
                    for (JsonNode telecomNode : telecomArray) {
                        if (telecomNode != null) {
                            String use = telecomNode.path("use").asText("");
                            if ("home".equals(use) || "mobile".equals(use)) {
                                patientDemographicData.setFamilyPhone(telecomNode.path("value").asText(""));
                                break;
                            }
                        }
                    }
                }
            }
        }
    }

    private void mapNotes(JsonNode rootNode, PatientDemographicData patientDemographicData) {
        StringBuilder notesBuilder = new StringBuilder();

        JsonNode phoneCommentNode = getExtensionNode(rootNode, "https://apps.health/Patient/phoneComment");
        if (phoneCommentNode != null) {
            notesBuilder.append("Phone Comment: ").append(phoneCommentNode.asText()).append("\n");
        }

        JsonNode rosterStatusNode = getExtensionNode(rootNode, "https://apps.health/Patient/rosterStatus");
        if (rosterStatusNode != null) {
            notesBuilder.append("Roster Status: ").append(rosterStatusNode.asText()).append("\n");
        }

        JsonNode newsletterNode = getExtensionNode(rootNode, "https://apps.health/Patient/newsletter");
        if (newsletterNode != null) {
            notesBuilder.append("Newsletter Preference: ").append(newsletterNode.asText()).append("\n");
        }

        JsonNode dateJoinedNode = getExtensionNode(rootNode, "https://apps.health/Patient/dateJoined");
        if (dateJoinedNode != null) {
            try {
                String dateJoined = dateJoinedNode.asText();
                LocalDateTime dateTime = LocalDateTime.parse(dateJoined, DateTimeFormatter.ISO_OFFSET_DATE_TIME);
                String formattedDate = dateTime.format(DATE_FORMATTER);
                notesBuilder.append("Date Joined: ").append(formattedDate).append("\n");
            } catch (DateTimeParseException e) {
                log.warn("Failed to parse dateJoined: {}", dateJoinedNode.asText(), e);
            }
        }

        JsonNode hcTypeNode = getExtensionNode(rootNode, "https://apps.health/Patient/hcType");
        if (hcTypeNode != null) {
            notesBuilder.append("Healthcard Type: ").append(hcTypeNode.asText()).append("\n");
        }

        JsonNode countryOfOriginNode = getExtensionNode(rootNode, "https://apps.health/Patient/countryOfOrigin");
        if (countryOfOriginNode != null) {
            notesBuilder.append("Country of Origin: ").append(countryOfOriginNode.asText()).append("\n");
        }

        patientDemographicData.setNotes(notesBuilder.toString().trim());
    }

    private JsonNode getExtensionNode(JsonNode rootNode, String url) {
        JsonNode extensions = rootNode.path("extension");
        if (extensions.isArray()) {
            for (JsonNode extension : extensions) {
                if (url.equals(extension.path("url").asText())) {
                    if (!extension.path("valueString").isMissingNode()) {
                        return extension.path("valueString");
                    } else if (!extension.path("valueBoolean").isMissingNode()) {
                        return extension.path("valueBoolean");
                    } else if (!extension.path("valueDateTime").isMissingNode()) {
                        return extension.path("valueDateTime");
                    } else if (!extension.path("valueInteger").isMissingNode()) {
                        return extension.path("valueInteger");
                    }
                }
            }
        }
        return null;
    }

}
