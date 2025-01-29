package com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.decoders;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.PractitionerData;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.ValueSetData;
import lombok.extern.slf4j.Slf4j;
import org.hl7.fhir.r4.model.*;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.stream.Collectors;

@Service
@Slf4j
public class PractitionerBundleDecoder implements BundleDecoder {

    /**
     * Decodes the Practitioner data from a FHIR Bundle and updates the PatientSummaryResponse.
     *
     * @param bundle                 The FHIR Bundle containing Practitioner resources.
     * @param patientSummaryResponse The response object to populate with Practitioner data.
     * @return Updated PatientSummaryResponse with extracted Practitioner information.
     */
    @Override
    public PatientSummaryResponse decodeBundle(Bundle bundle, PatientSummaryResponse patientSummaryResponse) {
        if (bundle == null || patientSummaryResponse == null) {
            log.error("Bundle or PatientSummaryResponse is null. Cannot process practitioner data.");
            return patientSummaryResponse;
        }

        // Find the Practitioner resource in the bundle
        Optional<Practitioner> practitionerOpt = bundle.getEntry().stream()
                .filter(entry -> entry.getResource() instanceof Practitioner)
                .map(entry -> (Practitioner) entry.getResource())
                .findFirst();

        if (practitionerOpt.isEmpty()) {
            log.warn("No Practitioner resource found in the bundle.");
            return patientSummaryResponse;
        }

        Practitioner practitioner = practitionerOpt.get();
        PractitionerData practitionerData = new PractitionerData();

        // Extract Practitioner ID
        String practitionerId = practitioner.getIdElement().getIdPart();
        practitionerData.setPractitionerId(practitionerId);
        patientSummaryResponse.setPractitionerId(practitionerId);

        // Extract Name
        if (!practitioner.getName().isEmpty()) {
            HumanName officialName = practitioner.getName().stream()
                    .filter(name -> name.getUse() == HumanName.NameUse.OFFICIAL)
                    .findFirst()
                    .orElse(practitioner.getNameFirstRep());

            practitionerData.setFirstName(officialName.getGivenAsSingleString());
            practitionerData.setLastName(officialName.getFamily());
        }

        // Extract MSP Identifier
        practitioner.getIdentifier().stream()
                .filter(identifier -> identifier.getSystem().equals("http://www.example.org/practitioners"))
                .findFirst()
                .ifPresent(identifier -> practitionerData.setMsp(identifier.getValue()));

        // Extract Qualification
        if (!practitioner.getQualification().isEmpty()) {
            Practitioner.PractitionerQualificationComponent qualificationComponent = practitioner.getQualificationFirstRep();
            if (qualificationComponent.hasCode()) {
                Coding qualificationCoding = qualificationComponent.getCode().getCodingFirstRep();
                ValueSetData qualification = new ValueSetData();
                qualification.setSystem(qualificationCoding.getSystem());
                qualification.setCode(qualificationCoding.getCode());
                qualification.setDisplay(qualificationCoding.getDisplay());
                practitionerData.setQualification(qualification);
            }
        }

        // Extract Telecom Information (Phones & Fax)
        for (ContactPoint telecom : practitioner.getTelecom()) {
            if (telecom.getSystem() == ContactPoint.ContactPointSystem.PHONE) {
                if (telecom.getUse() == ContactPoint.ContactPointUse.WORK) {
                    practitionerData.setPhone(telecom.getValue());
                } else if (telecom.getUse() == ContactPoint.ContactPointUse.MOBILE) {
                    practitionerData.setAlternatePhone(telecom.getValue());
                }
            } else if (telecom.getSystem() == ContactPoint.ContactPointSystem.FAX) {
                practitionerData.setFax(telecom.getValue());
            }
        }

        // Extract Address
        if (!practitioner.getAddress().isEmpty()) {
            practitioner.getAddress().stream().findFirst().ifPresent(address -> {
                practitionerData.setAddressLine(
                        address.getLine().stream()
                                .map(StringType::getValue) // Convert StringType to String
                                .collect(Collectors.joining(", ")) // Join with a comma
                );
                practitionerData.setCity(address.getCity());
                practitionerData.setState(address.getState());
                practitionerData.setPostalCode(address.getPostalCode());
                practitionerData.setCountry(address.getCountry());
            });
        }

        // Set the extracted practitioner data in the PatientSummaryResponse
        patientSummaryResponse.setPractitionerData(practitionerData);
        log.info("Successfully extracted Practitioner data for Practitioner ID: {}", practitionerId);

        return patientSummaryResponse;
    }
}
