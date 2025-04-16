package com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices;

import ca.uhn.fhir.context.FhirContext;
import com.fasterxml.jackson.databind.JsonNode;
import com.phsa.phsalrasmartfhirpatientsummaryapi.configuration.EmrFhirProperties;
import com.phsa.phsalrasmartfhirpatientsummaryapi.exceptions.InvalidEmrResourceRequestException;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.PatientDemographicData;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.PractitionerData;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.ValueSetData;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices.context.PHSAContextLaunchCode;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices.phsa.ImmunizationPhsaDataService;
import lombok.extern.slf4j.Slf4j;
import org.hl7.fhir.r4.model.Patient;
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

@Service
@Slf4j
public class PatientEmrDataService extends AbstractEmrDataService implements EmrDataService {

    private PHSAContextLaunchCode phsaContextLaunchCode;
    private FhirContext fhirContext;

    public PatientEmrDataService(EmrFhirProperties emrFhirProperties, RestTemplate restTemplate,
                                 PHSAContextLaunchCode phsaContextLaunchCode,
                                 FhirContext fhirContext) {
        super(emrFhirProperties, restTemplate);
        this.phsaContextLaunchCode = phsaContextLaunchCode;
        this.fhirContext = fhirContext;
    }

    @Override
    public void processData(PatientSummaryResponse patientSummaryResponse, String authorizationHeader) {
        String fullUrl = emrFhirProperties.getServerBaseUrl()
                + emrFhirProperties.getPatientEndpoint() + "/" + patientSummaryResponse.getPatientId();

        String authorizationToken = authorizationHeader.startsWith("Bearer ")
                ? authorizationHeader.substring(7)
                : authorizationHeader;

        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", authorizationHeader);
        HttpEntity<String> entity = new HttpEntity<>(headers);

        PatientDemographicData patientDemographicData = new PatientDemographicData();
        patientDemographicData.setPatientId(patientSummaryResponse.getPatientId());

        try {
            ResponseEntity<String> response = restTemplate.exchange(fullUrl, HttpMethod.GET, entity, String.class);
            String responseBody = response.getBody();

            // Convert the JSON into a FHIR Patient resource using HAPI FHIR parser
            Patient patient = fhirContext.newJsonParser().parseResource(Patient.class, responseBody);

            // Call the context service to retrieve the launch code
            patientSummaryResponse.setContextLaunchCode(phsaContextLaunchCode.retrieveContextLaunchCode(patient, authorizationToken));

            JsonNode rootNode = objectMapper.readTree(responseBody);

            // Map patient demographic data
            mapResponseToPatientData(responseBody, patientDemographicData);

            // Look for any contained Practitioner resource and map it as practitioner data
            if (rootNode.has("contained")) {
                JsonNode containedArray = rootNode.get("contained");
                if (containedArray.isArray()) {
                    for (JsonNode containedNode : containedArray) {
                        if ("Practitioner".equals(containedNode.path("resourceType").asText())) {
                            PractitionerData practitionerData = mapContainedPractitionerData(containedNode);
                            patientSummaryResponse.setPractitionerData(practitionerData);
                            patientSummaryResponse.setPractitionerId(practitionerData.getPractitionerId());
                            break;
                        }
                    }
                }
            }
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
            log.error("Unexpected error occurred while processing patient data", e);
            throw new InvalidEmrResourceRequestException("Unexpected error while processing patient data", e);
        }


        patientSummaryResponse.setPatientFullName(
                patientDemographicData.getFirstName() + " " + patientDemographicData.getLastName()
        );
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

            return patientDemographicData;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private void mapNames(JsonNode rootNode, PatientDemographicData patientDemographicData) {
        JsonNode nameArray = rootNode.path("name");
        for (JsonNode nameNode : nameArray) {
            String use = nameNode.path("use").asText();
            if ("official".equals(use)) {
                patientDemographicData.setLastName(nameNode.path("family").asText());
                if (nameNode.has("given") && nameNode.get("given").isArray() && nameNode.get("given").size() > 0) {
                    patientDemographicData.setFirstName(nameNode.get("given").get(0).asText());
                }
            }
            if ("usual".equals(use)) {
                if (nameNode.has("given") && nameNode.get("given").isArray() && nameNode.get("given").size() > 0) {
                    patientDemographicData.setNameUsed(nameNode.get("given").get(0).asText());
                }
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
            String practitionerId = reference.replace("Practitioner/", "").replace("#", "");
            JsonNode extensionArray = practitionerNode.path("extension");
            for (JsonNode extensionNode : extensionArray) {
                String url = extensionNode.path("url").asText();
                if ("https://apps.health/Patient/isFamilyDoctor".equals(url)
                        && extensionNode.path("valueBoolean").asBoolean()) {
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
            String defaultPractitionerReference = firstPractitionerNode.path("reference").asText()
                    .replace("Practitioner/", "").replace("#", "");
            patientDemographicData.setDefaultDoctorReference(defaultPractitionerReference);
        }
    }

    private void mapHealthNumber(JsonNode rootNode, PatientDemographicData patientDemographicData) {
        JsonNode identifierArray = rootNode.path("identifier");
        for (JsonNode identifierNode : identifierArray) {
            JsonNode typeNode = identifierNode.path("type");
            JsonNode codingArray = typeNode.path("coding");
            for (JsonNode codingNode : codingArray) {
                String system = codingNode.path("system").asText();
                String code = codingNode.path("code").asText();
                if ("http://terminology.hl7.org/CodeSystem/v2-0203".equals(system) && "JHN".equals(code)) {
                    String healthNumber = identifierNode.path("value").asText();

                    // Set the health number directly
                    patientDemographicData.setHealthNumber(ImmunizationPhsaDataService.extractNumericId(healthNumber));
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
        patientDemographicData.setGender((gender == null || gender.isEmpty()) ? null : gender);
    }

    private void mapAddress(JsonNode rootNode, PatientDemographicData patientDemographicData) {
        JsonNode addressArray = rootNode.path("address");
        if (addressArray.isArray() && !addressArray.isEmpty() && !addressArray.get(0).isNull()) {
            JsonNode addressNode = addressArray.get(0);
            String line = (addressNode.path("line").isArray() && !addressNode.path("line").isEmpty())
                    ? addressNode.path("line").get(0).asText("") : "";
            String city = addressNode.path("city").asText("");
            String state = addressNode.path("state").asText("");
            String postalCode = addressNode.path("postalCode").asText("");
            String country = addressNode.path("country").asText("");
            patientDemographicData.setAddressLine(line);
            patientDemographicData.setCity(city);
            patientDemographicData.setState(state);
            patientDemographicData.setPostalCode(postalCode);
            patientDemographicData.setCountry(country);
        }
    }

    private void mapLanguageAndInterpreter(JsonNode rootNode, PatientDemographicData patientDemographicData) {
        JsonNode communicationArray = rootNode.path("communication");
        if (communicationArray.isArray() && !communicationArray.isEmpty()) {
            JsonNode communicationNode = communicationArray.get(0);
            if (!communicationNode.isNull()) {
                patientDemographicData.setPreferredLanguage(communicationNode.path("language").path("text").asText(""));
            }
        }
    }

    private void mapTelecom(JsonNode rootNode, PatientDemographicData patientDemographicData) {
        JsonNode telecomArray = rootNode.path("telecom");
        if (telecomArray.isArray()) {
            for (JsonNode telecomNode : telecomArray) {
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

    private void mapFamilyContact(JsonNode rootNode, PatientDemographicData patientDemographicData) {
        JsonNode contactArray = rootNode.path("contact");
        if (contactArray.isArray() && !contactArray.isEmpty()) {
            JsonNode contactNode = contactArray.get(0);
            if (contactNode != null) {
                patientDemographicData.setFamilyContact(contactNode.path("name").path("text").asText(""));
                if (contactNode.path("relationship").isArray() && !contactNode.path("relationship").isEmpty()) {
                    JsonNode codingNode = contactNode.path("relationship").get(0).path("coding").get(0);
                    String display = codingNode.path("display").asText("");
                    patientDemographicData.setRelationship(display);
                }
                JsonNode telecomArray = contactNode.path("telecom");
                if (telecomArray.isArray()) {
                    for (JsonNode telecomNode : telecomArray) {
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

    private void mapManagingOrganization(JsonNode rootNode, PatientSummaryResponse patientSummaryResponse) {
        JsonNode managingOrganizationNode = rootNode.path("managingOrganization");
        if (!managingOrganizationNode.isMissingNode()) {
            String reference = managingOrganizationNode.path("reference").asText();
            if (reference.startsWith("Organization/") || reference.startsWith("#")) {
                String organizationId = reference.replace("Organization/", "").replace("#", "");
                patientSummaryResponse.setManagingOrganizationId(organizationId);
            }
        }
    }

    /**
     * Maps a contained Practitioner resource to a PractitionerData object.
     */
    private PractitionerData mapContainedPractitionerData(JsonNode practitionerNode) {
        PractitionerData practitionerData = new PractitionerData();
        practitionerData.setPractitionerId(practitionerNode.path("id").asText());

        // Map official name
        JsonNode nameArray = practitionerNode.path("name");
        if (nameArray.isArray()) {
            for (JsonNode nameNode : nameArray) {
                if ("official".equals(nameNode.path("use").asText())) {
                    practitionerData.setLastName(nameNode.path("family").asText());
                    if (nameNode.has("given") && nameNode.get("given").isArray() && nameNode.get("given").size() > 0) {
                        practitionerData.setFirstName(nameNode.get("given").get(0).asText());
                    }
                }
            }
        }

        // Map qualification from extension (e.g. provider-type)
        JsonNode extensions = practitionerNode.path("extension");
        if (extensions.isArray()) {
            for (JsonNode ext : extensions) {
                String url = ext.path("url").asText();
                if ("https://apps.health/Pratitioner/provider-type".equals(url)) {
                    JsonNode valueCC = ext.path("valueCodeableConcept");
                    if (valueCC != null && !valueCC.isMissingNode()) {
                        JsonNode codingArray = valueCC.path("coding");
                        if (codingArray.isArray() && codingArray.size() > 0) {
                            JsonNode codingNode = codingArray.get(0);
                            ValueSetData qualification = new ValueSetData();
                            qualification.setSystem(codingNode.path("system").asText());
                            qualification.setCode(codingNode.path("code").asText());
                            qualification.setDisplay(codingNode.path("display").asText());
                            practitionerData.setQualification(qualification);
                        }
                    }
                }
            }
        }

        // Map telecom details
        JsonNode telecomArray = practitionerNode.path("telecom");
        if (telecomArray.isArray()) {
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

        // Map address if available
        JsonNode addressArray = practitionerNode.path("address");
        if (addressArray.isArray() && !addressArray.isEmpty() && !addressArray.get(0).isNull()) {
            JsonNode addressNode = addressArray.get(0);
            String line = (addressNode.path("line").isArray() && !addressNode.path("line").isEmpty())
                    ? addressNode.path("line").get(0).asText("") : "";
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

        return practitionerData;
    }
}
