package com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.decoders;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.PatientDemographicData;
import lombok.extern.slf4j.Slf4j;
import org.hl7.fhir.r4.model.*;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@Slf4j
public class PatientBundleDecoder implements BundleDecoder {

    @Override
    public PatientSummaryResponse decodeBundle(Bundle bundle, PatientSummaryResponse patientSummaryResponse) {
        if (bundle == null || patientSummaryResponse == null) {
            log.error("Bundle or PatientSummaryResponse is null, cannot proceed with decoding.");
            return patientSummaryResponse;
        }

        // Extract patient information
        Optional<Patient> patientOpt = bundle.getEntry().stream()
                .filter(entry -> entry.getResource() instanceof Patient)
                .map(entry -> (Patient) entry.getResource())
                .findFirst();

        if (patientOpt.isEmpty()) {
            log.warn("No Patient resource found in the Bundle.");
            return patientSummaryResponse;
        }

        Patient patient = patientOpt.get();
        PatientDemographicData demographicData = new PatientDemographicData();

        // Extract Patient ID
        String patientId = patient.getIdElement().getIdPart();
        patientSummaryResponse.setPatientId(patientId);
        demographicData.setPatientId(patientId);

        // Extract Names
        if (!patient.getName().isEmpty()) {
            HumanName officialName = patient.getName().stream()
                    .filter(name -> name.getUse() == HumanName.NameUse.OFFICIAL)
                    .findFirst()
                    .orElse(patient.getNameFirstRep());

            demographicData.setFirstName(officialName.getGivenAsSingleString());
            demographicData.setLastName(officialName.getFamily());
            patientSummaryResponse.setPatientFullName(officialName.getGivenAsSingleString() + " " + officialName.getFamily());

            // Extract nickname if available
            patient.getName().stream()
                    .filter(name -> name.getUse() == HumanName.NameUse.NICKNAME)
                    .findFirst()
                    .ifPresent(nickname -> demographicData.setNameUsed(nickname.getGivenAsSingleString()));
        }

        // Extract Birthdate
        if (patient.getBirthDate() != null) {
            LocalDate dob = patient.getBirthDate().toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
            demographicData.setDob(dob);
        }

        // Extract Gender
        if (patient.hasGender()) {
            demographicData.setGender(patient.getGender().toCode());
        }

        // Extract Telecom Information (Phones & Email)
        for (ContactPoint telecom : patient.getTelecom()) {
            if (telecom.getSystem() == ContactPoint.ContactPointSystem.PHONE) {
                if (telecom.getUse() == ContactPoint.ContactPointUse.MOBILE) {
                    demographicData.setCellPhone(telecom.getValue());
                } else if (telecom.getUse() == ContactPoint.ContactPointUse.HOME) {
                    demographicData.setHomePhone(telecom.getValue());
                }
            } else if (telecom.getSystem() == ContactPoint.ContactPointSystem.EMAIL) {
                demographicData.setEmail(telecom.getValue());
            }
        }

        // Extract Address
        if (!patient.getAddress().isEmpty()) {
            patient.getAddress().stream().findFirst().ifPresent(address -> {
                demographicData.setAddressLine(
                        address.getLine().stream().map(StringType::getValue).collect(Collectors.joining(", "))
                );
                demographicData.setCity(address.getCity());
                demographicData.setState(address.getState());
                demographicData.setPostalCode(address.getPostalCode());
                demographicData.setCountry(address.getCountry());
            });
        }

        // Extract Health Number (Identifier)
        if (!patient.getIdentifier().isEmpty()) {
            patient.getIdentifier().stream()
                    .filter(identifier -> "https://fhir.infoway-inforoute.ca/NamingSystem/ca-bc-patient-healthcare-id".equals(identifier.getSystem()))
                    .findFirst()
                    .ifPresent(identifier -> demographicData.setHealthNumber(identifier.getValue()));
        }

        // Extract Emergency Contact
        if (!patient.getContact().isEmpty()) {
            patient.getContact().stream().findFirst().ifPresent(contact -> {
                if (contact.hasName()) {
                    HumanName contactName = contact.getName();
                    demographicData.setFamilyContact(contactName.getGivenAsSingleString() + " " + contactName.getFamily());
                }
                if (!contact.getTelecom().isEmpty()) {
                    contact.getTelecom().stream()
                            .filter(tel -> tel.getSystem() == ContactPoint.ContactPointSystem.PHONE)
                            .findFirst()
                            .ifPresent(tel -> demographicData.setFamilyPhone(tel.getValue()));
                }
            });
        }

        // Extract Practitioner ID
        Optional<Composition> compositionOpt = bundle.getEntry().stream()
                .filter(entry -> entry.getResource() instanceof Composition)
                .map(entry -> (Composition) entry.getResource())
                .findFirst();

        if (compositionOpt.isPresent()) {
            Composition composition = compositionOpt.get();

            // Extract Practitioner ID
            if (!composition.getAuthor().isEmpty()) {
                composition.getAuthor().stream().findFirst().ifPresent(author -> {
                    String practitionerReference = author.getReference();
                    patientSummaryResponse.setPractitionerId(extractIdFromReference(practitionerReference));
                });
            }

            // Extract Organization ID
            if (composition.hasCustodian()) {
                String orgReference = composition.getCustodian().getReference();
                patientSummaryResponse.setManagingOrganizationId(extractIdFromReference(orgReference));
            }
        }

        // Assign demographic data to PatientSummaryResponse
        patientSummaryResponse.setPatientDemographicData(demographicData);
        log.info("Decoded patient demographic data from Bundle for Patient ID: {}", patientId);

        return patientSummaryResponse;
    }

    /**
     * Extracts the ID from a FHIR reference string.
     * Example: "https://apps-health.kai-oscar.com/kaiemr/api/fhir/r4/clinic/Practitioner/3" -> "3"
     */
    private String extractIdFromReference(String reference) {
        if (reference == null || reference.isEmpty()) {
            return null;
        }
        String[] parts = reference.split("/");
        return parts.length > 0 ? parts[parts.length - 1] : null;
    }
}
